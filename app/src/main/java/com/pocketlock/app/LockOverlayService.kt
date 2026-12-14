package com.pocketlock.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.graphics.Rect
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowInsets
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat

class LockOverlayService : Service() {

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var preferences: AppPreferences
    private var windowManager: WindowManager? = null
    private var overlayView: View? = null
    private var shadeBlockerView: View? = null
    private var unlockHalo: UnlockHaloView? = null

    private var holdDurationMs: Long = AppPreferences.DEFAULT_HOLD_SECONDS.toLong() * 1000L
    private var holdStartedAt = 0L
    private var holding = false
    private var lastHapticBucket = -1

    private val progressTicker = object : Runnable {
        override fun run() {
            if (!holding) return
            val elapsed = SystemClock.uptimeMillis() - holdStartedAt
            val fraction = (elapsed.toFloat() / holdDurationMs).coerceIn(0f, 1f)
            unlockHalo?.progress = fraction
            maybeHapticTick(fraction)
            if (elapsed >= holdDurationMs) {
                unlock()
            } else {
                handler.postDelayed(this, 16L)
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        preferences = AppPreferences(this)
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_UNLOCK -> {
                unlock()
                return START_NOT_STICKY
            }
            ACTION_RELOAD -> {
                if (overlayView != null) {
                    removeOverlay()
                    if (!showOverlay()) {
                        isRunning = false
                        notifyStateChanged()
                        stopForeground(STOP_FOREGROUND_REMOVE)
                        stopSelf()
                    }
                }
                return START_STICKY
            }
            else -> {
                if (overlayView == null) {
                    startAsForeground()
                    if (showOverlay()) {
                        isRunning = true
                        notifyStateChanged()
                    } else {
                        stopForeground(STOP_FOREGROUND_REMOVE)
                        stopSelf()
                    }
                }
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        removeOverlay()
        isRunning = false
        notifyStateChanged()
        super.onDestroy()
    }

    private fun startAsForeground() {
        createChannel()
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun createChannel() {
        val manager = getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = getString(R.string.notification_channel_desc)
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification {
        val unlockIntent = Intent(this, LockOverlayService::class.java).apply {
            action = ACTION_UNLOCK
        }
        val unlockPending = PendingIntent.getService(
            this,
            1,
            unlockIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val openApp = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_lock_notification)
            .setContentTitle(getString(R.string.notification_title))
            .setContentText(getString(R.string.notification_text))
            .setContentIntent(openApp)
            .setOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .addAction(0, getString(R.string.notification_unlock), unlockPending)
            .build()
    }

    private fun showOverlay(): Boolean {
        return try {
            holdDurationMs = preferences.holdToUnlockMs.coerceAtLeast(500L)
            val allowShade = preferences.allowNotificationShade
            val wm = getSystemService(WINDOW_SERVICE) as WindowManager
            windowManager = wm

            val screen = screenBounds(wm)
            val statusBar = statusBarHeightPx()

            val inflater = LayoutInflater.from(this)
            val view = inflater.inflate(R.layout.overlay_lock, null)
            unlockHalo = view.findViewById(R.id.unlockHalo)
            view.setOnTouchListener(unlockTouchListener)

            if (allowShade) {
                // Leave the status-bar strip free so the shade can be pulled.
                wm.addView(
                    view,
                    baseOverlayParams(
                        width = screen.width(),
                        height = screen.height() - statusBar,
                        y = statusBar
                    )
                )
            } else {
                // Cover the entire display, including the status bar region.
                wm.addView(
                    view,
                    baseOverlayParams(
                        width = screen.width(),
                        height = screen.height(),
                        y = 0
                    ).also { ignoreSystemInsets(it) }
                )
                // Extra top interceptor — status-bar swipes often bypass a normal overlay.
                val blocker = FrameLayout(this).apply {
                    setBackgroundColor(0x01000000)
                    setOnTouchListener(unlockTouchListener)
                }
                val blockerHeight = statusBar + (72f * resources.displayMetrics.density).toInt()
                wm.addView(
                    blocker,
                    baseOverlayParams(
                        width = screen.width(),
                        height = blockerHeight,
                        y = 0
                    ).also { ignoreSystemInsets(it) }
                )
                shadeBlockerView = blocker
            }

            overlayView = view
            true
        } catch (error: Exception) {
            Log.e(TAG, "Failed to show touch-lock overlay", error)
            Toast.makeText(this, R.string.overlay_failed, Toast.LENGTH_LONG).show()
            removeOverlay()
            false
        }
    }

    private val unlockTouchListener = View.OnTouchListener { _, event ->
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                beginHold(event.rawX, event.rawY)
                true
            }
            MotionEvent.ACTION_MOVE -> {
                if (holding) positionHalo(event.rawX, event.rawY)
                true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                cancelHold()
                true
            }
            else -> true
        }
    }

    private fun baseOverlayParams(width: Int, height: Int, y: Int): WindowManager.LayoutParams {
        return WindowManager.LayoutParams(
            width,
            height,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            this.x = 0
            this.y = y
            layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
    }

    private fun ignoreSystemInsets(params: WindowManager.LayoutParams) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            params.fitInsetsTypes = 0
            params.fitInsetsSides = 0
            params.isFitInsetsIgnoringVisibility = true
        }
    }

    private fun screenBounds(wm: WindowManager): Rect {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Rect(wm.maximumWindowMetrics.bounds)
        } else {
            @Suppress("DEPRECATION")
            val metrics = android.util.DisplayMetrics()
            @Suppress("DEPRECATION")
            wm.defaultDisplay.getRealMetrics(metrics)
            Rect(0, 0, metrics.widthPixels, metrics.heightPixels)
        }
    }

    private fun statusBarHeightPx(): Int {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val insets = windowManager
                ?.maximumWindowMetrics
                ?.windowInsets
                ?.getInsetsIgnoringVisibility(WindowInsets.Type.statusBars())
            if (insets != null && insets.top > 0) return insets.top
        }
        val resId = resources.getIdentifier("status_bar_height", "dimen", "android")
        return if (resId > 0) {
            resources.getDimensionPixelSize(resId)
        } else {
            (24f * resources.displayMetrics.density).toInt()
        }
    }

    private fun beginHold(rawX: Float, rawY: Float) {
        holding = true
        holdDurationMs = preferences.holdToUnlockMs.coerceAtLeast(500L)
        holdStartedAt = SystemClock.uptimeMillis()
        lastHapticBucket = -1
        unlockHalo?.progress = 0f
        unlockHalo?.visibility = View.VISIBLE
        positionHalo(rawX, rawY)
        vibrateClick()
        handler.removeCallbacks(progressTicker)
        handler.post(progressTicker)
    }

    private fun positionHalo(rawX: Float, rawY: Float) {
        val halo = unlockHalo ?: return
        val overlay = overlayView ?: return
        val location = IntArray(2)
        overlay.getLocationOnScreen(location)
        val localX = rawX - location[0]
        val localY = rawY - location[1]
        val size = halo.layoutParams.width.takeIf { it > 0 }?.toFloat()
            ?: (168f * resources.displayMetrics.density)
        val lift = 56f * resources.displayMetrics.density
        halo.translationX = localX - size / 2f
        halo.translationY = localY - size / 2f - lift
    }

    private fun cancelHold() {
        holding = false
        handler.removeCallbacks(progressTicker)
        unlockHalo?.progress = 0f
        unlockHalo?.visibility = View.INVISIBLE
        lastHapticBucket = -1
    }

    private fun unlock() {
        cancelHold()
        vibrateUnlock()
        removeOverlay()
        isRunning = false
        notifyStateChanged()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun notifyStateChanged() {
        sendBroadcast(Intent(ACTION_STATE_CHANGED).setPackage(packageName))
        LockTileService.requestUpdate(this)
    }

    private fun removeOverlay() {
        handler.removeCallbacks(progressTicker)
        overlayView?.let { view ->
            try {
                windowManager?.removeView(view)
            } catch (_: IllegalArgumentException) {
                // Already detached.
            }
        }
        shadeBlockerView?.let { view ->
            try {
                windowManager?.removeView(view)
            } catch (_: IllegalArgumentException) {
                // Already detached.
            }
        }
        overlayView = null
        shadeBlockerView = null
        unlockHalo = null
    }

    private fun maybeHapticTick(fraction: Float) {
        val bucket = (fraction * 4f).toInt().coerceIn(0, 3)
        if (bucket != lastHapticBucket && bucket > 0) {
            lastHapticBucket = bucket
            vibrateClick()
        }
    }

    private fun vibrator(): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            getSystemService(VibratorManager::class.java).defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Vibrator::class.java)
        }
    }

    private fun vibrateClick() {
        vibrator()?.vibrate(
            VibrationEffect.createOneShot(18, VibrationEffect.DEFAULT_AMPLITUDE)
        )
    }

    private fun vibrateUnlock() {
        vibrator()?.vibrate(
            VibrationEffect.createOneShot(40, VibrationEffect.DEFAULT_AMPLITUDE)
        )
    }

    companion object {
        private const val TAG = "TouchLock"
        const val ACTION_UNLOCK = "com.pocketlock.app.action.UNLOCK"
        const val ACTION_RELOAD = "com.pocketlock.app.action.RELOAD"
        const val ACTION_STATE_CHANGED = "com.pocketlock.app.action.STATE_CHANGED"
        private const val CHANNEL_ID = "touch_lock"
        private const val NOTIFICATION_ID = 42

        @Volatile
        var isRunning: Boolean = false
            private set

        fun start(context: Context) {
            val intent = Intent(context, LockOverlayService::class.java)
            context.startForegroundService(intent)
        }

        fun unlock(context: Context) {
            val intent = Intent(context, LockOverlayService::class.java).apply {
                action = ACTION_UNLOCK
            }
            context.startService(intent)
        }

        fun reload(context: Context) {
            if (!isRunning) return
            val intent = Intent(context, LockOverlayService::class.java).apply {
                action = ACTION_RELOAD
            }
            context.startService(intent)
        }
    }
}

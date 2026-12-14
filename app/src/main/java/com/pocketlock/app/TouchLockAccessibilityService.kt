package com.pocketlock.app

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent

/**
 * Dismisses the notification shade while Touch Lock is active and the user
 * has disabled shade access. This is the supported way to block the shade;
 * overlay windows alone cannot reliably do it on modern Android.
 */
class TouchLockAccessibilityService : AccessibilityService() {

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var preferences: AppPreferences

    private val dismissLoop = object : Runnable {
        override fun run() {
            if (!shouldBlockShade()) {
                return
            }
            dismissNotificationShade()
            handler.postDelayed(this, DISMISS_INTERVAL_MS)
        }
    }

    override fun onCreate() {
        super.onCreate()
        preferences = AppPreferences(this)
        instance = this
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        syncBlockingState()
        sendBroadcast(Intent(ACTION_A11Y_CHANGED).setPackage(packageName))
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (!shouldBlockShade()) return
        // React immediately when System UI changes (shade opening).
        if (event?.packageName == "com.android.systemui") {
            dismissNotificationShade()
        }
    }

    override fun onInterrupt() {
        // No-op.
    }

    override fun onDestroy() {
        stopDismissLoop()
        if (instance === this) instance = null
        sendBroadcast(Intent(ACTION_A11Y_CHANGED).setPackage(packageName))
        super.onDestroy()
    }

    fun syncBlockingState() {
        if (shouldBlockShade()) {
            startDismissLoop()
        } else {
            stopDismissLoop()
        }
    }

    private fun shouldBlockShade(): Boolean {
        return LockOverlayService.isRunning && !preferences.allowNotificationShade
    }

    private fun startDismissLoop() {
        handler.removeCallbacks(dismissLoop)
        handler.post(dismissLoop)
    }

    private fun stopDismissLoop() {
        handler.removeCallbacks(dismissLoop)
    }

    private fun dismissNotificationShade() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            performGlobalAction(GLOBAL_ACTION_DISMISS_NOTIFICATION_SHADE)
            return
        }
        // Pre-Android 12: best-effort collapse via hidden StatusBarManager.
        try {
            val statusBar = getSystemService("statusbar") ?: return
            val managerClass = Class.forName("android.app.StatusBarManager")
            val collapse = managerClass.getMethod("collapsePanels")
            collapse.invoke(statusBar)
        } catch (_: Exception) {
            // Some devices reject this without system privileges.
        }
    }

    companion object {
        const val ACTION_A11Y_CHANGED = "com.pocketlock.app.action.A11Y_CHANGED"
        private const val DISMISS_INTERVAL_MS = 280L

        @Volatile
        var instance: TouchLockAccessibilityService? = null
            private set

        fun sync(@Suppress("UNUSED_PARAMETER") context: android.content.Context) {
            instance?.syncBlockingState()
        }
    }
}

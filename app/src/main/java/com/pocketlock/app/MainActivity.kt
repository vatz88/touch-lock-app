package com.pocketlock.app

import android.Manifest
import android.app.StatusBarManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.pocketlock.app.databinding.ActivityMainBinding
import java.util.concurrent.Executor

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var preferences: AppPreferences

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { /* optional */ }

    private val overlaySettingsLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            refreshEnableButton()
            if (canDrawOverlays()) {
                Toast.makeText(this, R.string.permission_granted, Toast.LENGTH_SHORT).show()
            }
        }

    private val stateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            refreshEnableButton()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        preferences = AppPreferences(this)

        binding.holdSlider.valueFrom = AppPreferences.MIN_HOLD_SECONDS
        binding.holdSlider.valueTo = AppPreferences.MAX_HOLD_SECONDS
        binding.holdSlider.stepSize = 0.5f
        binding.holdSlider.value = preferences.holdToUnlockSeconds
        updateHoldLabel(preferences.holdToUnlockSeconds)
        binding.holdSlider.addOnChangeListener { _, value, fromUser ->
            updateHoldLabel(value)
            if (fromUser) preferences.holdToUnlockSeconds = value
        }

        binding.shadeSwitch.isChecked = preferences.allowNotificationShade
        binding.shadeSwitch.setOnCheckedChangeListener { _, checked ->
            preferences.allowNotificationShade = checked
            LockOverlayService.reload(this)
        }

        binding.addTileButton.setOnClickListener { requestQuickSettingsTile() }
        binding.privacyButton.setOnClickListener { openPrivacyPolicy() }
        binding.enableButton.setOnClickListener { onEnablePressed() }

        maybeRequestNotificationPermission()
        refreshEnableButton()
    }

    override fun onStart() {
        super.onStart()
        val filter = IntentFilter(LockOverlayService.ACTION_STATE_CHANGED)
        ContextCompat.registerReceiver(
            this,
            stateReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        refreshEnableButton()
    }

    override fun onStop() {
        unregisterReceiver(stateReceiver)
        super.onStop()
    }

    private fun updateHoldLabel(seconds: Float) {
        binding.holdValue.text = if (seconds == seconds.toInt().toFloat()) {
            getString(R.string.hold_seconds_int, seconds.toInt())
        } else {
            getString(R.string.hold_seconds_float, seconds)
        }
    }

    private fun onEnablePressed() {
        if (!canDrawOverlays()) {
            promptOverlayDisclosure()
            return
        }
        if (LockOverlayService.isRunning) {
            LockOverlayService.unlock(this)
        } else {
            LockOverlayService.start(this)
            binding.root.postDelayed({ moveTaskToBack(true) }, 250L)
        }
        refreshEnableButton()
    }

    private fun promptOverlayDisclosure() {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.overlay_disclosure_title)
            .setMessage(R.string.overlay_disclosure_body)
            .setPositiveButton(R.string.overlay_disclosure_continue) { _, _ ->
                openOverlaySettings()
            }
            .setNegativeButton(R.string.overlay_disclosure_cancel, null)
            .show()
    }

    private fun requestQuickSettingsTile() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            Toast.makeText(this, R.string.tile_add_unavailable, Toast.LENGTH_LONG).show()
            return
        }

        val statusBarManager = getSystemService(StatusBarManager::class.java) ?: run {
            Toast.makeText(this, R.string.tile_add_unavailable, Toast.LENGTH_LONG).show()
            return
        }

        val executor = Executor { command -> mainExecutor.execute(command) }
        statusBarManager.requestAddTileService(
            ComponentName(this, LockTileService::class.java),
            getString(R.string.tile_label),
            Icon.createWithResource(this, R.drawable.ic_tile_lock),
            executor
        ) { result ->
            runOnUiThread {
                when (result) {
                    StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED,
                    StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED -> {
                        Toast.makeText(this, R.string.tile_added, Toast.LENGTH_SHORT).show()
                    }
                    else -> {
                        Toast.makeText(this, R.string.tile_add_unavailable, Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    }

    private fun openOverlaySettings() {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:$packageName")
        )
        overlaySettingsLauncher.launch(intent)
    }

    private fun openPrivacyPolicy() {
        startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(getString(R.string.privacy_policy_url)))
        )
    }

    private fun maybeRequestNotificationPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val granted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun refreshEnableButton() {
        val locked = LockOverlayService.isRunning
        binding.enableButton.text = if (locked) {
            getString(R.string.disable)
        } else {
            getString(R.string.enable)
        }
        binding.enableButton.alpha = if (canDrawOverlays() || locked) 1f else 0.7f
    }

    private fun canDrawOverlays(): Boolean = Settings.canDrawOverlays(this)
}

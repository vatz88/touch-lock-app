package com.pocketlock.app

import android.app.StatusBarManager
import android.content.ComponentName
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.pocketlock.app.databinding.ActivitySettingsBinding
import java.util.concurrent.Executor

class SettingsActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySettingsBinding
    private lateinit var preferences: AppPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)
        preferences = AppPreferences(this)

        binding.backButton.setOnClickListener { finish() }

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
        }

        binding.addTileButton.setOnClickListener { requestQuickSettingsTile() }
    }

    private fun updateHoldLabel(seconds: Float) {
        val label = if (seconds == seconds.toInt().toFloat()) {
            getString(R.string.hold_seconds_int, seconds.toInt())
        } else {
            getString(R.string.hold_seconds_float, seconds)
        }
        binding.holdValue.text = label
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
}

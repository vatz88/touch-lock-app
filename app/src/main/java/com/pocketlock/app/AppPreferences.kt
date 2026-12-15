package com.pocketlock.app

import android.content.Context

class AppPreferences(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /** Seconds to hold before touch unlocks. Default 3. */
    var holdToUnlockSeconds: Float
        get() = prefs.getFloat(KEY_HOLD_SECONDS, DEFAULT_HOLD_SECONDS)
        set(value) = prefs.edit().putFloat(KEY_HOLD_SECONDS, value.coerceIn(MIN_HOLD_SECONDS, MAX_HOLD_SECONDS)).apply()

    val holdToUnlockMs: Long
        get() = (holdToUnlockSeconds * 1000f).toLong()

    /**
     * When true, the overlay leaves a status-bar gap so the shade can be pulled.
     * Default true. Android does not allow third-party apps to fully block the shade.
     */
    var allowNotificationShade: Boolean
        get() = prefs.getBoolean(KEY_ALLOW_SHADE, true)
        set(value) = prefs.edit().putBoolean(KEY_ALLOW_SHADE, value).apply()

    companion object {
        private const val PREFS_NAME = "touch_lock_prefs"
        private const val KEY_HOLD_SECONDS = "hold_to_unlock_seconds"
        private const val KEY_ALLOW_SHADE = "allow_notification_shade"

        const val DEFAULT_HOLD_SECONDS = 3f
        const val MIN_HOLD_SECONDS = 1f
        const val MAX_HOLD_SECONDS = 5f
    }
}

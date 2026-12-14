package com.pocketlock.app

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.text.TextUtils
import android.view.accessibility.AccessibilityManager

object AccessibilityHelper {

    fun serviceComponent(context: Context): ComponentName {
        return ComponentName(context, TouchLockAccessibilityService::class.java)
    }

    fun isServiceEnabled(context: Context): Boolean {
        val expected = serviceComponent(context).flattenToString()
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        val splitter = TextUtils.SimpleStringSplitter(':')
        splitter.setString(enabled)
        while (splitter.hasNext()) {
            if (splitter.next().equals(expected, ignoreCase = true)) return true
        }

        // Fallback via AccessibilityManager (some OEMs lag on the Secure setting).
        val am = context.getSystemService(AccessibilityManager::class.java) ?: return false
        val enabledServices = am.getEnabledAccessibilityServiceList(
            AccessibilityServiceInfo.FEEDBACK_ALL_MASK
        )
        return enabledServices.any {
            it.resolveInfo.serviceInfo.let { info ->
                info.packageName == context.packageName &&
                    info.name == TouchLockAccessibilityService::class.java.name
            }
        }
    }

    fun openServiceSettingsIntent(): Intent {
        // Prefer the details screen when the platform exposes it (API 31+).
        // Use a string action so older compile stubs still build.
        return Intent("android.settings.ACCESSIBILITY_DETAILS_SETTINGS").apply {
            putExtra(
                Intent.EXTRA_COMPONENT_NAME,
                ComponentName(
                    "com.pocketlock.app",
                    TouchLockAccessibilityService::class.java.name
                )
            )
        }
    }

    fun openAccessibilitySettings(context: Context) {
        try {
            context.startActivity(
                openServiceSettingsIntent().addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (_: Exception) {
            context.startActivity(
                Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }
}

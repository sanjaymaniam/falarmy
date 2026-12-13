package com.foss.clock.service

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.core.content.ContextCompat

/**
 * Dynamically enables [PowerMenuGuardService] only while an alarm is ringing when
 * [Manifest.permission.WRITE_SECURE_SETTINGS] has been granted via ADB, keeping the
 * accessibility service disabled during normal phone use so payment/banking apps
 * (such as Google Pay) are not blocked.
 */
object PowerMenuGuardController {

    fun hasWriteSecureSettings(context: Context): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.WRITE_SECURE_SETTINGS
        ) == PackageManager.PERMISSION_GRANTED

    fun enableForRinging(context: Context): Boolean =
        setAccessibilityServiceEnabled(context, enable = true)

    fun disableAfterRinging(context: Context): Boolean =
        setAccessibilityServiceEnabled(context, enable = false)

    private fun setAccessibilityServiceEnabled(context: Context, enable: Boolean): Boolean {
        if (!hasWriteSecureSettings(context)) return false

        val component = ComponentName(context, PowerMenuGuardService::class.java)
        val current = runCatching {
            Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            )
        }.getOrNull()

        val updated = updateEnabledServicesList(
            currentServices = current,
            targetComponent = component.flattenToString(),
            targetShortComponent = component.flattenToShortString(),
            enable = enable
        )

        return runCatching {
            Settings.Secure.putString(
                context.contentResolver,
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
                updated
            )
            if (enable) {
                Settings.Secure.putInt(
                    context.contentResolver,
                    Settings.Secure.ACCESSIBILITY_ENABLED,
                    1
                )
            }
            true
        }.getOrDefault(false)
    }

    internal fun updateEnabledServicesList(
        currentServices: String?,
        targetComponent: String,
        targetShortComponent: String,
        enable: Boolean
    ): String {
        val entries = currentServices
            .orEmpty()
            .split(':')
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        val filtered = entries.filterNot { entry ->
            entry.equals(targetComponent, ignoreCase = true) ||
                entry.equals(targetShortComponent, ignoreCase = true)
        }

        val finalEntries = if (enable) {
            filtered + targetComponent
        } else {
            filtered
        }

        return finalEntries.joinToString(":")
    }
}

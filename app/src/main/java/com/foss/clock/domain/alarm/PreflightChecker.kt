package com.foss.clock.domain.alarm

import android.Manifest
import android.accessibilityservice.AccessibilityServiceInfo
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import androidx.core.content.ContextCompat
import com.foss.clock.service.PowerMenuGuardController
import com.foss.clock.service.PowerMenuGuardService

data class PreflightStatus(
    val canUseFullScreenIntent: Boolean,
    val hasPostNotifications: Boolean,
    val canScheduleExactAlarms: Boolean,
    val isIgnoringBatteryOptimizations: Boolean,
    val isPowerMenuGuardEnabled: Boolean,
    val hasWriteSecureSettings: Boolean = false
) {
    val isPowerMenuGuardReady: Boolean
        get() = isPowerMenuGuardEnabled || hasWriteSecureSettings

    val coreAlarmPermissionsGranted: Boolean
        get() = canUseFullScreenIntent &&
            hasPostNotifications &&
            canScheduleExactAlarms &&
            isIgnoringBatteryOptimizations

    val allCriticalGranted: Boolean
        get() = coreAlarmPermissionsGranted && isPowerMenuGuardReady
}

/**
 * Checks Android 15/16+ sideloading permissions required for reliable lock-screen alarms.
 */
object PreflightChecker {

    fun check(context: Context): PreflightStatus {
        val notificationManager = context.getSystemService(NotificationManager::class.java)
        val alarmManager = context.getSystemService(AlarmManager::class.java)
        val powerManager = context.getSystemService(PowerManager::class.java)

        val fullScreenGranted = notificationManager.canUseFullScreenIntent()
        val notificationsGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
        val exactAlarmsGranted = alarmManager.canScheduleExactAlarms()
        val batteryUnrestricted = powerManager.isIgnoringBatteryOptimizations(context.packageName)
        val powerGuardEnabled = isAccessibilityServiceEnabled(context)
        val writeSecureSettings = PowerMenuGuardController.hasWriteSecureSettings(context)

        return PreflightStatus(
            canUseFullScreenIntent = fullScreenGranted,
            hasPostNotifications = notificationsGranted,
            canScheduleExactAlarms = exactAlarmsGranted,
            isIgnoringBatteryOptimizations = batteryUnrestricted,
            isPowerMenuGuardEnabled = powerGuardEnabled,
            hasWriteSecureSettings = writeSecureSettings
        )
    }

    private fun isAccessibilityServiceEnabled(context: Context): Boolean {
        val expectedComponent = ComponentName(context, PowerMenuGuardService::class.java)
        val accessibilityManager = context.getSystemService(AccessibilityManager::class.java)
        val enabledByManager = accessibilityManager
            ?.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
            ?.any { info ->
                val serviceInfo = info.resolveInfo?.serviceInfo
                serviceInfo != null &&
                    serviceInfo.packageName == expectedComponent.packageName &&
                    serviceInfo.name == expectedComponent.className
            } == true
        if (enabledByManager) return true

        val enabledServices = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        return enabledServices.split(':').any { entry ->
            val trimmed = entry.trim()
            val parsed = ComponentName.unflattenFromString(trimmed)
            parsed == expectedComponent ||
                trimmed.equals(expectedComponent.flattenToString(), ignoreCase = true) ||
                trimmed.equals(expectedComponent.flattenToShortString(), ignoreCase = true)
        }
    }

    fun fullScreenIntentSettingsIntent(context: Context): Intent =
        Intent(
            Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT,
            Uri.parse("package:${context.packageName}")
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    fun exactAlarmSettingsIntent(context: Context): Intent =
        Intent(
            Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
            Uri.parse("package:${context.packageName}")
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    fun batteryOptimizationSettingsIntent(): Intent =
        Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    fun accessibilitySettingsIntent(): Intent =
        Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    fun appDetailsSettingsIntent(context: Context): Intent =
        Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:${context.packageName}")
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
}

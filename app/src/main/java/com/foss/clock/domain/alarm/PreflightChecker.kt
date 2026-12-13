package com.foss.clock.domain.alarm

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import androidx.core.content.ContextCompat

data class PreflightStatus(
    val canUseFullScreenIntent: Boolean,
    val hasPostNotifications: Boolean,
    val canScheduleExactAlarms: Boolean,
    val isIgnoringBatteryOptimizations: Boolean
) {
    val allCriticalGranted: Boolean
        get() = canUseFullScreenIntent &&
            hasPostNotifications &&
            canScheduleExactAlarms &&
            isIgnoringBatteryOptimizations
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

        return PreflightStatus(
            canUseFullScreenIntent = fullScreenGranted,
            hasPostNotifications = notificationsGranted,
            canScheduleExactAlarms = exactAlarmsGranted,
            isIgnoringBatteryOptimizations = batteryUnrestricted
        )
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
}

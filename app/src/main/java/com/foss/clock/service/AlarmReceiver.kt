package com.foss.clock.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.PowerManager
import com.foss.clock.R
import com.foss.clock.app.ClockApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Receives exact alarm intents and Wake-Up Check events from AlarmManager,
 * acquires a short WakeLock, and delegates to [AlarmForegroundService].
 */
class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val alarmId = intent.getLongExtra(EXTRA_ALARM_ID, -1L)
        if (alarmId == -1L) return

        when (action) {
            ACTION_FIRE_ALARM -> {
                val isSnooze = intent.getBooleanExtra(EXTRA_IS_SNOOZE, false)
                val snoozeCount = intent.getIntExtra(EXTRA_SNOOZE_COUNT, 0)
                acquireShortWakeLock(context)
                val serviceIntent = Intent(context, AlarmForegroundService::class.java).apply {
                    this.action = AlarmForegroundService.ACTION_START_ALARM
                    putExtra(EXTRA_ALARM_ID, alarmId)
                    putExtra(EXTRA_IS_SNOOZE, isSnooze)
                    putExtra(EXTRA_SNOOZE_COUNT, snoozeCount)
                }
                context.startForegroundService(serviceIntent)
            }

            ACTION_WAKE_UP_CHECK -> {
                acquireShortWakeLock(context)
                showWakeUpCheckNotification(context, alarmId)
                val container = (context.applicationContext as ClockApplication).container
                container.alarmScheduler.scheduleWakeUpCheckTimeout(
                    alarmId = alarmId,
                    triggerAtMillis = System.currentTimeMillis() + WAKE_UP_TIMEOUT_MS
                )
            }

            ACTION_CONFIRM_AWAKE -> {
                val container = (context.applicationContext as ClockApplication).container
                container.alarmScheduler.cancelWakeUpCheckTimeout(alarmId)
                val nm = context.getSystemService(NotificationManager::class.java)
                nm.cancel(WAKE_UP_NOTIFICATION_OFFSET + alarmId.toInt())
            }

            ACTION_WAKE_UP_CHECK_TIMEOUT -> {
                acquireShortWakeLock(context)
                val nm = context.getSystemService(NotificationManager::class.java)
                nm.cancel(WAKE_UP_NOTIFICATION_OFFSET + alarmId.toInt())

                val pendingResult = goAsync()
                val container = (context.applicationContext as ClockApplication).container
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    try {
                        container.userPreferences.setActiveAlarmState(alarmId, missionIndex = 0)
                        val serviceIntent = Intent(context, AlarmForegroundService::class.java).apply {
                            this.action = AlarmForegroundService.ACTION_START_ALARM
                            putExtra(EXTRA_ALARM_ID, alarmId)
                            putExtra(EXTRA_IS_SNOOZE, true) // Don't disable one-time alarm again
                            putExtra(EXTRA_SNOOZE_COUNT, 0)
                        }
                        context.startForegroundService(serviceIntent)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }

    private fun acquireShortWakeLock(context: Context) {
        val powerManager = context.getSystemService(PowerManager::class.java)
        val wakeLock = powerManager.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "Falarmy:AlarmReceiver"
        )
        wakeLock.acquire(WAKE_LOCK_TIMEOUT_MS)
    }

    private fun showWakeUpCheckNotification(context: Context, alarmId: Long) {
        val nm = context.getSystemService(NotificationManager::class.java)
        // Remove the legacy silent channel so existing installs don't show duplicates
        if (nm.getNotificationChannel(LEGACY_WAKE_UP_CHANNEL_ID) != null) {
            nm.deleteNotificationChannel(LEGACY_WAKE_UP_CHANNEL_ID)
        }
        if (nm.getNotificationChannel(WAKE_UP_CHANNEL_ID) == null) {
            val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            val audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val channel = NotificationChannel(
                WAKE_UP_CHANNEL_ID,
                "Wake-Up Check",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Post-dismissal confirmation to ensure you are awake"
                enableVibration(true)
                setSound(soundUri, audioAttributes)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            nm.createNotificationChannel(channel)
        }

        val confirmIntent = Intent(context, AlarmReceiver::class.java).apply {
            this.action = ACTION_CONFIRM_AWAKE
            putExtra(EXTRA_ALARM_ID, alarmId)
        }
        val confirmPendingIntent = PendingIntent.getBroadcast(
            context,
            WAKE_UP_NOTIFICATION_OFFSET + alarmId.toInt(),
            confirmIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = Notification.Builder(context, WAKE_UP_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_alarm)
            .setContentTitle("Are you awake?")
            .setContentText("Tap within 60 seconds or the alarm will ring again.")
            .setCategory(Notification.CATEGORY_ALARM)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(confirmPendingIntent)
            .addAction(
                Notification.Action.Builder(
                    null,
                    "I'm Awake",
                    confirmPendingIntent
                ).build()
            )
            .build()

        nm.notify(WAKE_UP_NOTIFICATION_OFFSET + alarmId.toInt(), notification)
    }

    companion object {
        const val ACTION_FIRE_ALARM = "com.foss.clock.ACTION_FIRE_ALARM"
        const val ACTION_WAKE_UP_CHECK = "com.foss.clock.ACTION_WAKE_UP_CHECK"
        const val ACTION_CONFIRM_AWAKE = "com.foss.clock.ACTION_CONFIRM_AWAKE"
        const val ACTION_WAKE_UP_CHECK_TIMEOUT = "com.foss.clock.ACTION_WAKE_UP_CHECK_TIMEOUT"

        const val EXTRA_ALARM_ID = "extra_alarm_id"
        const val EXTRA_IS_SNOOZE = "extra_is_snooze"
        const val EXTRA_SNOOZE_COUNT = "extra_snooze_count"

        private const val WAKE_LOCK_TIMEOUT_MS = 15_000L
        private const val WAKE_UP_TIMEOUT_MS = 60_000L
        private const val LEGACY_WAKE_UP_CHANNEL_ID = "wake_up_check"
        private const val WAKE_UP_CHANNEL_ID = "wake_up_check_v2"
        private const val WAKE_UP_NOTIFICATION_OFFSET = 50_000
    }
}

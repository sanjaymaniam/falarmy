package com.foss.clock.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager

/**
 * Receives exact alarm intents from AlarmManager, acquires a short WakeLock,
 * and immediately hands off to [AlarmForegroundService].
 */
class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != ACTION_FIRE_ALARM) return

        val alarmId = intent.getLongExtra(EXTRA_ALARM_ID, -1L)
        if (alarmId == -1L) return

        val isSnooze = intent.getBooleanExtra(EXTRA_IS_SNOOZE, false)
        val snoozeCount = intent.getIntExtra(EXTRA_SNOOZE_COUNT, 0)

        val powerManager = context.getSystemService(PowerManager::class.java)
        val wakeLock = powerManager.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "Falarmy:AlarmReceiver"
        )
        wakeLock.acquire(WAKE_LOCK_TIMEOUT_MS)

        val serviceIntent = Intent(context, AlarmForegroundService::class.java).apply {
            action = AlarmForegroundService.ACTION_START_ALARM
            putExtra(EXTRA_ALARM_ID, alarmId)
            putExtra(EXTRA_IS_SNOOZE, isSnooze)
            putExtra(EXTRA_SNOOZE_COUNT, snoozeCount)
        }
        context.startForegroundService(serviceIntent)
    }

    companion object {
        const val ACTION_FIRE_ALARM = "com.foss.clock.ACTION_FIRE_ALARM"
        const val EXTRA_ALARM_ID = "extra_alarm_id"
        const val EXTRA_IS_SNOOZE = "extra_is_snooze"
        const val EXTRA_SNOOZE_COUNT = "extra_snooze_count"
        private const val WAKE_LOCK_TIMEOUT_MS = 15_000L
    }
}

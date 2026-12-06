package com.foss.clock.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.foss.clock.app.ClockApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Direct-Boot-aware receiver that reschedules enabled alarms and restores
 * interrupted ringing alarms on LOCKED_BOOT_COMPLETED, BOOT_COMPLETED,
 * TIME_SET, and TIMEZONE_CHANGED.
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action !in HANDLED_ACTIONS) return

        val pendingResult = goAsync()
        val app = context.applicationContext as ClockApplication
        val container = app.container

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val enabledAlarms = container.database.alarmDao().getEnabledAlarms()
                container.alarmScheduler.rescheduleAll(enabledAlarms)

                // If phone was rebooted while an alarm was actively ringing, resume immediately
                val activeAlarmId = container.userPreferences.getActiveAlarmIdOnce()
                if (activeAlarmId != null) {
                    val resumeIntent = Intent(context, AlarmForegroundService::class.java).apply {
                        this.action = AlarmForegroundService.ACTION_START_ALARM
                        putExtra(AlarmReceiver.EXTRA_ALARM_ID, activeAlarmId)
                    }
                    context.startForegroundService(resumeIntent)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private val HANDLED_ACTIONS = setOf(
            Intent.ACTION_LOCKED_BOOT_COMPLETED,
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED
        )
    }
}

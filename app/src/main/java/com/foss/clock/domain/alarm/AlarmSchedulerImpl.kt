package com.foss.clock.domain.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.foss.clock.MainActivity
import com.foss.clock.data.db.AlarmEntity
import com.foss.clock.service.AlarmReceiver

class AlarmSchedulerImpl(
    private val context: Context
) : AlarmScheduler {

    private val alarmManager: AlarmManager =
        context.getSystemService(AlarmManager::class.java)

    override fun schedule(alarm: AlarmEntity, triggerAtMillis: Long) {
        if (!alarm.isEnabled) {
            cancel(alarm.id)
            return
        }

        val showIntent = PendingIntent.getActivity(
            context,
            alarm.id.toInt(),
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val triggerIntent = buildAlarmPendingIntent(
            alarmId = alarm.id,
            isSnooze = false,
            snoozeCount = 0
        )

        val info = AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent)
        alarmManager.setAlarmClock(info, triggerIntent)
    }

    override fun scheduleSnooze(alarmId: Long, triggerAtMillis: Long, snoozeCount: Int) {
        val showIntent = PendingIntent.getActivity(
            context,
            alarmId.toInt(),
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val triggerIntent = buildSnoozePendingIntent(
            alarmId = alarmId,
            snoozeCount = snoozeCount
        )

        val info = AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent)
        alarmManager.setAlarmClock(info, triggerIntent)
    }

    override fun cancelSnooze(alarmId: Long) {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_FIRE_ALARM
            putExtra(AlarmReceiver.EXTRA_ALARM_ID, alarmId)
            putExtra(AlarmReceiver.EXTRA_IS_SNOOZE, true)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            SNOOZE_REQ_OFFSET + alarmId.toInt(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            alarmManager.cancel(pi)
            pi.cancel()
        }
    }

    override fun scheduleWakeUpCheck(alarmId: Long, triggerAtMillis: Long) {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_WAKE_UP_CHECK
            putExtra(AlarmReceiver.EXTRA_ALARM_ID, alarmId)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            WAKE_UP_REQ_OFFSET + alarmId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
    }

    override fun scheduleWakeUpCheckTimeout(alarmId: Long, triggerAtMillis: Long) {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_WAKE_UP_CHECK_TIMEOUT
            putExtra(AlarmReceiver.EXTRA_ALARM_ID, alarmId)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            WAKE_UP_TIMEOUT_REQ_OFFSET + alarmId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
    }

    override fun cancelWakeUpCheckTimeout(alarmId: Long) {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_WAKE_UP_CHECK_TIMEOUT
            putExtra(AlarmReceiver.EXTRA_ALARM_ID, alarmId)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            WAKE_UP_TIMEOUT_REQ_OFFSET + alarmId.toInt(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            alarmManager.cancel(pi)
            pi.cancel()
        }
    }

    override fun rescheduleAll(alarms: List<AlarmEntity>) {
        alarms.forEach { alarm ->
            if (alarm.isEnabled) {
                schedule(alarm)
            } else {
                cancel(alarm.id)
            }
        }
    }

    override fun cancel(alarmId: Long) {
        val triggerIntent = buildAlarmPendingIntent(
            alarmId = alarmId,
            isSnooze = false,
            snoozeCount = 0
        )
        alarmManager.cancel(triggerIntent)
        triggerIntent.cancel()

        val wakeUpIntent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_WAKE_UP_CHECK
            putExtra(AlarmReceiver.EXTRA_ALARM_ID, alarmId)
        }
        val wakeUpPi = PendingIntent.getBroadcast(
            context,
            WAKE_UP_REQ_OFFSET + alarmId.toInt(),
            wakeUpIntent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (wakeUpPi != null) {
            alarmManager.cancel(wakeUpPi)
            wakeUpPi.cancel()
        }
        cancelWakeUpCheckTimeout(alarmId)
    }

    private fun buildAlarmPendingIntent(
        alarmId: Long,
        isSnooze: Boolean,
        snoozeCount: Int
    ): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_FIRE_ALARM
            putExtra(AlarmReceiver.EXTRA_ALARM_ID, alarmId)
            putExtra(AlarmReceiver.EXTRA_IS_SNOOZE, isSnooze)
            putExtra(AlarmReceiver.EXTRA_SNOOZE_COUNT, snoozeCount)
        }
        return PendingIntent.getBroadcast(
            context,
            alarmId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildSnoozePendingIntent(
        alarmId: Long,
        snoozeCount: Int
    ): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_FIRE_ALARM
            putExtra(AlarmReceiver.EXTRA_ALARM_ID, alarmId)
            putExtra(AlarmReceiver.EXTRA_IS_SNOOZE, true)
            putExtra(AlarmReceiver.EXTRA_SNOOZE_COUNT, snoozeCount)
        }
        return PendingIntent.getBroadcast(
            context,
            SNOOZE_REQ_OFFSET + alarmId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        private const val WAKE_UP_REQ_OFFSET = 100_000
        private const val WAKE_UP_TIMEOUT_REQ_OFFSET = 200_000
        private const val SNOOZE_REQ_OFFSET = 300_000
    }
}

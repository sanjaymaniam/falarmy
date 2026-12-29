package com.foss.clock.domain.alarm

import com.foss.clock.data.db.AlarmEntity

/**
 * Schedules and cancels exact alarms using AlarmManager.setAlarmClock().
 */
interface AlarmScheduler {
    fun schedule(alarm: AlarmEntity, triggerAtMillis: Long = NextAlarmCalculator.computeNextTriggerMillis(alarm))
    fun scheduleSnooze(alarmId: Long, triggerAtMillis: Long, snoozeCount: Int)
    fun cancelSnooze(alarmId: Long)
    fun scheduleWakeUpCheck(alarmId: Long, triggerAtMillis: Long)
    fun scheduleWakeUpCheckTimeout(alarmId: Long, triggerAtMillis: Long)
    fun cancelWakeUpCheckTimeout(alarmId: Long)
    fun rescheduleAll(alarms: List<AlarmEntity>)
    fun cancel(alarmId: Long)
}

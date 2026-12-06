package com.foss.clock.domain.alarm

import com.foss.clock.data.db.AlarmEntity

/**
 * Schedules and cancels exact alarms using AlarmManager.setAlarmClock() (Phase 1).
 */
interface AlarmScheduler {
    fun schedule(alarm: AlarmEntity, triggerAtMillis: Long)
    fun cancel(alarmId: Long)
}

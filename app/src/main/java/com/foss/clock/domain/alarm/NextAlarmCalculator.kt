package com.foss.clock.domain.alarm

import com.foss.clock.data.db.AlarmEntity
import java.time.DayOfWeek
import java.time.ZonedDateTime

/**
 * Pure date/time calculator for the next trigger timestamp of an [AlarmEntity].
 * Handles one-time alarms, Mon–Sun weekday bitmasks (bits 0..6), DST transitions,
 * and [AlarmEntity.skipNextOccurrence].
 */
object NextAlarmCalculator {

    fun isDayEnabled(repeatDaysBitmask: Int, dayOfWeek: DayOfWeek): Boolean {
        val bitIndex = dayOfWeek.value - 1 // MONDAY=1 -> bit 0, SUNDAY=7 -> bit 6
        return (repeatDaysBitmask and (1 shl bitIndex)) != 0
    }

    fun computeNextTriggerMillis(
        alarm: AlarmEntity,
        now: ZonedDateTime = ZonedDateTime.now()
    ): Long {
        val baseToday = now
            .withHour(alarm.hour)
            .withMinute(alarm.minute)
            .withSecond(0)
            .withNano(0)

        if (alarm.repeatDaysBitmask == 0) {
            val trigger = if (baseToday.isAfter(now)) baseToday else baseToday.plusDays(1)
            return trigger.toInstant().toEpochMilli()
        }

        var skippedFirst = false
        for (dayOffset in 0L..14L) {
            val candidate = baseToday.plusDays(dayOffset)
            if (!candidate.isAfter(now)) continue
            if (!isDayEnabled(alarm.repeatDaysBitmask, candidate.dayOfWeek)) continue

            if (alarm.skipNextOccurrence && !skippedFirst) {
                skippedFirst = true
                continue
            }
            return candidate.toInstant().toEpochMilli()
        }

        // Fallback if bitmask had no valid bits 0..6 set
        val fallback = if (baseToday.isAfter(now)) baseToday else baseToday.plusDays(1)
        return fallback.toInstant().toEpochMilli()
    }
}

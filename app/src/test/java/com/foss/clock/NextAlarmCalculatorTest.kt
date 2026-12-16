package com.foss.clock

import com.foss.clock.data.db.AlarmEntity
import com.foss.clock.domain.alarm.NextAlarmCalculator
import java.time.DayOfWeek
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NextAlarmCalculatorTest {

    private val zone = ZoneId.of("UTC")

    @Test
    fun oneTimeAlarm_laterToday_firesToday() {
        val now = ZonedDateTime.of(2026, 12, 7, 6, 30, 0, 0, zone) // Monday 06:30
        val alarm = AlarmEntity(hour = 7, minute = 0, repeatDaysBitmask = 0)

        val expected = ZonedDateTime.of(2026, 12, 7, 7, 0, 0, 0, zone).toInstant().toEpochMilli()
        assertEquals(expected, NextAlarmCalculator.computeNextTriggerMillis(alarm, now))
    }

    @Test
    fun oneTimeAlarm_pastToday_firesTomorrow() {
        val now = ZonedDateTime.of(2026, 12, 7, 7, 0, 0, 0, zone) // Monday 07:00:00
        val alarm = AlarmEntity(hour = 7, minute = 0, repeatDaysBitmask = 0)

        val expected = ZonedDateTime.of(2026, 12, 8, 7, 0, 0, 0, zone).toInstant().toEpochMilli()
        assertEquals(expected, NextAlarmCalculator.computeNextTriggerMillis(alarm, now))
    }

    @Test
    fun recurringAlarm_monAndWed_firesNextMatchingDay() {
        val now = ZonedDateTime.of(2026, 12, 7, 8, 0, 0, 0, zone) // Monday 08:00
        val monWedBitmask = (1 shl 0) or (1 shl 2) // Mon + Wed
        val alarm = AlarmEntity(hour = 7, minute = 0, repeatDaysBitmask = monWedBitmask)

        val expected = ZonedDateTime.of(2026, 12, 9, 7, 0, 0, 0, zone).toInstant().toEpochMilli()
        assertEquals(expected, NextAlarmCalculator.computeNextTriggerMillis(alarm, now))
    }

    @Test
    fun recurringAlarm_skipNextOccurrence_skipsFirstMatch() {
        val now = ZonedDateTime.of(2026, 12, 7, 6, 30, 0, 0, zone) // Monday 06:30
        val monWedBitmask = (1 shl 0) or (1 shl 2) // Mon + Wed
        val alarm = AlarmEntity(
            hour = 7,
            minute = 0,
            repeatDaysBitmask = monWedBitmask,
            skipNextOccurrence = true
        )

        // Skips Monday 07:00, picks Wednesday 07:00
        val expected = ZonedDateTime.of(2026, 12, 9, 7, 0, 0, 0, zone).toInstant().toEpochMilli()
        assertEquals(expected, NextAlarmCalculator.computeNextTriggerMillis(alarm, now))
    }

    @Test
    fun formatTimeUntil_lessThanAMinute() {
        val now = ZonedDateTime.of(2026, 12, 7, 6, 59, 30, 0, zone)
        val alarm = AlarmEntity(hour = 7, minute = 0, repeatDaysBitmask = 0)

        assertEquals("Rings in less than a minute", NextAlarmCalculator.formatTimeUntil(alarm, now))
    }

    @Test
    fun formatTimeUntil_exactOneMinute() {
        val now = ZonedDateTime.of(2026, 12, 7, 6, 59, 0, 0, zone)
        val alarm = AlarmEntity(hour = 7, minute = 0, repeatDaysBitmask = 0)

        assertEquals("Rings in 1 minute", NextAlarmCalculator.formatTimeUntil(alarm, now))
    }

    @Test
    fun formatTimeUntil_hoursAndMinutes() {
        val now = ZonedDateTime.of(2026, 12, 7, 22, 49, 31, 0, zone)
        val alarm = AlarmEntity(hour = 7, minute = 0, repeatDaysBitmask = 0)

        assertEquals("Rings in 8 hours 10 minutes", NextAlarmCalculator.formatTimeUntil(alarm, now))
    }

    @Test
    fun formatTimeUntil_exactOneHour() {
        val now = ZonedDateTime.of(2026, 12, 7, 6, 0, 0, 0, zone)
        val alarm = AlarmEntity(hour = 7, minute = 0, repeatDaysBitmask = 0)

        assertEquals("Rings in 1 hour", NextAlarmCalculator.formatTimeUntil(alarm, now))
    }

    @Test
    fun formatTimeUntil_daysHoursMinutesWithSkip() {
        val now = ZonedDateTime.of(2026, 12, 7, 6, 30, 0, 0, zone) // Monday 06:30
        val monWedBitmask = (1 shl 0) or (1 shl 2) // Mon + Wed
        val alarm = AlarmEntity(
            hour = 7,
            minute = 0,
            repeatDaysBitmask = monWedBitmask,
            skipNextOccurrence = true
        )

        // Skips Mon 07:00, next is Wed 07:00 -> 2 days 0 hours 30 minutes
        assertEquals("Rings in 2 days 30 minutes", NextAlarmCalculator.formatTimeUntil(alarm, now))
    }

    @Test
    fun isDayEnabled_mapsMondayThroughSundayBits() {
        val weekends = (1 shl 5) or (1 shl 6) // Sat + Sun
        assertFalse(NextAlarmCalculator.isDayEnabled(weekends, DayOfWeek.MONDAY))
        assertFalse(NextAlarmCalculator.isDayEnabled(weekends, DayOfWeek.FRIDAY))
        assertTrue(NextAlarmCalculator.isDayEnabled(weekends, DayOfWeek.SATURDAY))
        assertTrue(NextAlarmCalculator.isDayEnabled(weekends, DayOfWeek.SUNDAY))
    }

    @Test
    fun computeNextTriggerMillis_handlesDstTransitionsAndInvalidBitmask() {
        val ny = ZoneId.of("America/New_York")
        // Spring forward on 2026-03-08 (02:00 jumps to 03:00)
        val beforeSpringDst = ZonedDateTime.of(2026, 3, 8, 1, 30, 0, 0, ny)
        val alarm = AlarmEntity(hour = 7, minute = 0, repeatDaysBitmask = 0)
        val springExpected = ZonedDateTime.of(2026, 3, 8, 7, 0, 0, 0, ny).toInstant().toEpochMilli()
        assertEquals(springExpected, NextAlarmCalculator.computeNextTriggerMillis(alarm, beforeSpringDst))

        // Invalid bitmask (only bit 8 set) falls back to next matching time
        val invalidBitmaskAlarm = AlarmEntity(hour = 7, minute = 0, repeatDaysBitmask = 1 shl 8)
        assertEquals(springExpected, NextAlarmCalculator.computeNextTriggerMillis(invalidBitmaskAlarm, beforeSpringDst))
    }

    @Test
    fun formatDurationUntil_handlesPastTriggerAndSingularUnits() {
        assertEquals(
            "Rings in less than a minute",
            NextAlarmCalculator.formatDurationUntil(triggerAtMillis = 1_000L, nowMillis = 2_000L)
        )
        val oneDayOneHourOneMin = ((24L * 60L) + 60L + 1L) * 60_000L
        assertEquals(
            "Rings in 1 day 1 hour 1 minute",
            NextAlarmCalculator.formatDurationUntil(triggerAtMillis = oneDayOneHourOneMin, nowMillis = 0L)
        )
    }
}

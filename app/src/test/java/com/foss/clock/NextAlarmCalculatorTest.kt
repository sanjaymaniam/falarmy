package com.foss.clock

import com.foss.clock.data.db.AlarmEntity
import com.foss.clock.domain.alarm.NextAlarmCalculator
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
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
}

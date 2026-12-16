package com.foss.clock

import com.foss.clock.data.db.ActiveTimerEntity
import com.foss.clock.domain.timer.TimerEngine
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class TimerEngineTest {

    @Test
    fun formatDuration_formatsMinutesAndHours() {
        assertEquals("00:00", TimerEngine.formatDuration(0L))
        assertEquals("00:01", TimerEngine.formatDuration(1L))
        assertEquals("01:30", TimerEngine.formatDuration(90_000L))
        assertEquals("01:02:05", TimerEngine.formatDuration(3725_000L))
    }

    @Test
    fun formatFullHms_formatsZeroMinutesHoursAndClampsNegative() {
        assertEquals("00:00:00", TimerEngine.formatFullHms(-500L))
        assertEquals("00:00:00", TimerEngine.formatFullHms(0L))
        assertEquals("00:01:30", TimerEngine.formatFullHms(90_000L))
        assertEquals("01:02:05", TimerEngine.formatFullHms(3725_000L))
    }

    @Test
    fun formatOverrun_formatsNegative() {
        assertEquals("-00:14", TimerEngine.formatOverrun(14_500L))
        assertEquals("-01:00:05", TimerEngine.formatOverrun(3605_000L))
    }

    @Test
    fun computeRemainingMillis_usesElapsedRealtimeWhenRunning() {
        val timer = ActiveTimerEntity(
            id = 1L,
            totalDurationMillis = 60_000L,
            remainingMillis = 60_000L,
            endElapsedRealtime = 100_000L,
            isRunning = true
        )
        assertEquals(25_000L, TimerEngine.computeRemainingMillis(timer, 75_000L))
        assertEquals(0L, TimerEngine.computeRemainingMillis(timer, 120_000L))
    }

    @Test
    fun computeRemainingMillis_pausedOrMissingEnd_usesStoredRemaining() {
        val paused = ActiveTimerEntity(
            id = 1L,
            totalDurationMillis = 60_000L,
            remainingMillis = 42_000L,
            endElapsedRealtime = 100_000L,
            isRunning = false
        )
        assertEquals(42_000L, TimerEngine.computeRemainingMillis(paused, 200_000L))

        val missingEnd = paused.copy(isRunning = true, endElapsedRealtime = null, remainingMillis = -10L)
        assertEquals(0L, TimerEngine.computeRemainingMillis(missingEnd, 50_000L))
    }

    @Test
    fun formatCompletionClock_addsRemainingToNow() {
        val formatted = TimerEngine.formatCompletionClock(
            remainingMillis = 120_000L,
            nowEpochMillis = 0L,
            zoneId = ZoneId.of("UTC")
        )
        assertEquals("00:02", formatted)
    }
}

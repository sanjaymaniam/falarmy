package com.foss.clock

import android.app.AlarmManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.foss.clock.data.db.AlarmEntity
import com.foss.clock.domain.alarm.AlarmSchedulerImpl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlarmManager

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AlarmSchedulerImplTest {

    private lateinit var context: Context
    private lateinit var alarmManager: AlarmManager
    private lateinit var shadowAlarmManager: ShadowAlarmManager
    private lateinit var scheduler: AlarmSchedulerImpl

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        alarmManager = context.getSystemService(AlarmManager::class.java)
        shadowAlarmManager = shadowOf(alarmManager)
        scheduler = AlarmSchedulerImpl(context)
    }

    @Test
    fun scheduleAndCancel_managesAlarmClockAndWakeUpChecks() {
        val alarm = AlarmEntity(id = 7L, hour = 7, minute = 30, isEnabled = true)
        scheduler.schedule(alarm, triggerAtMillis = 1_700_000_000_000L)

        assertNotNull(alarmManager.nextAlarmClock)
        assertEquals(1, shadowAlarmManager.scheduledAlarms.size)

        scheduler.scheduleWakeUpCheck(alarmId = 7L, triggerAtMillis = 1_700_000_300_000L)
        scheduler.scheduleWakeUpCheckTimeout(alarmId = 7L, triggerAtMillis = 1_700_000_360_000L)
        assertEquals(3, shadowAlarmManager.scheduledAlarms.size)

        scheduler.cancel(alarmId = 7L)
        assertNull(alarmManager.nextAlarmClock)
        assertEquals(0, shadowAlarmManager.scheduledAlarms.size)
    }

    @Test
    fun scheduleDisabledAlarm_cancelsInsteadOfScheduling() {
        val enabled = AlarmEntity(id = 3L, hour = 6, minute = 0, isEnabled = true)
        scheduler.schedule(enabled, triggerAtMillis = 1_700_000_000_000L)
        assertEquals(1, shadowAlarmManager.scheduledAlarms.size)

        scheduler.schedule(enabled.copy(isEnabled = false), triggerAtMillis = 1_700_000_000_000L)
        assertEquals(0, shadowAlarmManager.scheduledAlarms.size)
    }

    @Test
    fun scheduleSnoozeAndRescheduleAll_scheduleExpectedAlarms() {
        scheduler.scheduleSnooze(alarmId = 5L, triggerAtMillis = 1_700_000_100_000L, snoozeCount = 2)
        assertEquals(1, shadowAlarmManager.scheduledAlarms.size)

        val alarms = listOf(
            AlarmEntity(id = 10L, hour = 7, minute = 0, isEnabled = true),
            AlarmEntity(id = 11L, hour = 8, minute = 0, isEnabled = false)
        )
        scheduler.rescheduleAll(alarms)
        // Snooze (id=5) + enabled alarm (id=10); disabled alarm (id=11) cancelled
        assertEquals(2, shadowAlarmManager.scheduledAlarms.size)
    }

    @Test
    fun cancelAndScheduleRegularAlarm_doNotCancelSnooze() {
        val alarm = AlarmEntity(id = 9L, hour = 7, minute = 0, isEnabled = true)
        scheduler.scheduleSnooze(alarmId = 9L, triggerAtMillis = 1_700_000_120_000L, snoozeCount = 1)
        assertEquals(1, shadowAlarmManager.scheduledAlarms.size)

        // Turning off/cancelling or rescheduling the regular alarm must leave snooze intact
        scheduler.cancel(alarmId = 9L)
        assertEquals(1, shadowAlarmManager.scheduledAlarms.size)

        scheduler.schedule(alarm, triggerAtMillis = 1_700_086_400_000L)
        assertEquals(2, shadowAlarmManager.scheduledAlarms.size)

        scheduler.cancelSnooze(alarmId = 9L)
        assertEquals(1, shadowAlarmManager.scheduledAlarms.size)
    }
}

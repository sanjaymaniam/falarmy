package com.foss.clock

import android.app.AlarmManager
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.foss.clock.app.ClockApplication
import com.foss.clock.data.db.AlarmEntity
import com.foss.clock.service.AlarmForegroundService
import com.foss.clock.service.AlarmReceiver
import com.foss.clock.service.BootReceiver
import android.content.BroadcastReceiver
import io.mockk.every
import io.mockk.mockk
import io.mockk.spyk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BootReceiverTest {

    @Test
    fun onReceive_ignoresUnrelatedOrNullIntent() {
        val app = ApplicationProvider.getApplicationContext<ClockApplication>()
        val receiver = BootReceiver()

        receiver.onReceive(app, null)
        receiver.onReceive(app, Intent("com.foss.clock.UNRELATED"))

        val shadowApp = shadowOf(app)
        assertNull(shadowApp.nextStartedService)
    }

    @Test
    fun onReceive_bootCompleted_reschedulesEnabledAlarmsAndResumesActiveAlarm() = runTest {
        val app = ApplicationProvider.getApplicationContext<ClockApplication>()
        val alarmId = app.container.database.alarmDao().upsert(
            AlarmEntity(hour = 7, minute = 0, isEnabled = true, label = "Morning")
        )
        app.container.userPreferences.setActiveAlarmState(alarmId = alarmId, missionIndex = 0)

        val receiver = spyk(BootReceiver())
        every { receiver.goAsync() } returns mockk<BroadcastReceiver.PendingResult>(relaxed = true)
        receiver.onReceive(app, Intent(Intent.ACTION_BOOT_COMPLETED))

        val shadowApp = shadowOf(app)
        val alarmManager = app.getSystemService(AlarmManager::class.java)
        val shadowAlarmManager = shadowOf(alarmManager)

        // BootReceiver dispatches on Dispatchers.IO via goAsync(); wait briefly for completion
        val deadline = System.currentTimeMillis() + 5_000L
        var startedService = shadowApp.nextStartedService
        while (startedService == null && System.currentTimeMillis() < deadline) {
            Thread.sleep(25)
            startedService = shadowApp.nextStartedService
        }

        assertNotNull("Expected AlarmForegroundService to be resumed", startedService)
        assertEquals(AlarmForegroundService.ACTION_START_ALARM, startedService?.action)
        assertEquals(alarmId, startedService?.getLongExtra(AlarmReceiver.EXTRA_ALARM_ID, -1L))
        assertEquals(1, shadowAlarmManager.scheduledAlarms.size)

        app.container.userPreferences.clearActiveAlarmState()
        app.container.database.close()
    }
}

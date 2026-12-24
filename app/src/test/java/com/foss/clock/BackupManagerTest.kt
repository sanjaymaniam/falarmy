package com.foss.clock

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.foss.clock.data.backup.BackupAlarm
import com.foss.clock.data.backup.BackupManager
import com.foss.clock.data.backup.BackupPrefs
import com.foss.clock.data.backup.BackupPreset
import com.foss.clock.data.backup.BackupSerializer
import com.foss.clock.data.backup.FalarmyBackup
import com.foss.clock.data.db.AlarmEntity
import com.foss.clock.data.db.ClockDatabase
import com.foss.clock.data.db.TimerPresetEntity
import com.foss.clock.data.prefs.UserPreferences
import com.foss.clock.domain.alarm.AlarmScheduler
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BackupManagerTest {

    private lateinit var database: ClockDatabase
    private lateinit var preferences: UserPreferences
    private lateinit var alarmScheduler: AlarmScheduler
    private lateinit var backupManager: BackupManager

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        database = Room.inMemoryDatabaseBuilder(context, ClockDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        preferences = UserPreferences(context)
        alarmScheduler = mockk(relaxed = true)
        backupManager = BackupManager(database, preferences, alarmScheduler)
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun exportJson_includesAlarmsPresetsAndPreferences() = runTest {
        database.alarmDao().upsert(
            AlarmEntity(
                hour = 6,
                minute = 45,
                label = "Gym",
                wakeUpCheckMinutes = 5,
                speakTimeIntervalSeconds = 30,
                coverPhotoPath = "/tmp/cover.jpg",
                customMessage = "Get up and run"
            )
        )
        database.timerDao().upsertPreset(
            TimerPresetEntity(label = "Pomodoro", durationMillis = 1_500_000L, sortOrder = 1)
        )
        preferences.setUseDynamicColor(true)

        val raw = backupManager.exportJson()
        val decoded = BackupSerializer.decode(raw)

        assertEquals(1, decoded.alarms.size)
        assertEquals("Gym", decoded.alarms.first().label)
        assertEquals(30, decoded.alarms.first().speakTimeIntervalSeconds)
        assertEquals("/tmp/cover.jpg", decoded.alarms.first().coverPhotoPath)
        assertEquals("Get up and run", decoded.alarms.first().customMessage)
        assertEquals(1, decoded.presets.size)
        assertEquals("Pomodoro", decoded.presets.first().label)
        assertTrue(decoded.prefs.useDynamicColor)
    }

    @Test
    fun importJson_clampsInvalidValuesSkipsZeroPresetsAndReschedules() = runTest {
        val backup = FalarmyBackup(
            alarms = listOf(
                BackupAlarm(
                    hour = 99,
                    minute = -5,
                    volumePercent = 2,
                    gradualRampSeconds = 999,
                    snoozeMinutes = 0,
                    maxSnoozeCount = 10,
                    speakTimeIntervalSeconds = 45,
                    label = "Clamped"
                )
            ),
            presets = listOf(
                BackupPreset(label = "Invalid", durationMillis = 0L, sortOrder = 0),
                BackupPreset(label = "Valid", durationMillis = 60_000L, sortOrder = 1)
            ),
            prefs = BackupPrefs(
                useDynamicColor = false,
                forceSpeakerForAlarms = false,
                showMiniTimer = false,
                autoStartPresets = false
            )
        )

        val count = backupManager.importJson(BackupSerializer.encode(backup))
        assertEquals(1, count)

        val storedAlarm = database.alarmDao().observeAll().first().single()
        assertEquals(23, storedAlarm.hour)
        assertEquals(0, storedAlarm.minute)
        assertEquals(10, storedAlarm.volumePercent)
        assertEquals(300, storedAlarm.gradualRampSeconds)
        assertEquals(1, storedAlarm.snoozeMinutes)
        assertEquals(5, storedAlarm.maxSnoozeCount)
        assertEquals(45, storedAlarm.speakTimeIntervalSeconds)

        val storedPresets = database.timerDao().observePresets().first()
        assertEquals(1, storedPresets.size)
        assertEquals("Valid", storedPresets.first().label)

        assertFalse(preferences.forceSpeakerForAlarms.first())

        val rescheduledSlot = slot<List<AlarmEntity>>()
        verify(exactly = 1) { alarmScheduler.rescheduleAll(capture(rescheduledSlot)) }
        assertEquals(1, rescheduledSlot.captured.size)
        assertEquals(storedAlarm.id, rescheduledSlot.captured.first().id)
    }
}

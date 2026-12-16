package com.foss.clock

import androidx.test.core.app.ApplicationProvider
import com.foss.clock.data.prefs.UserPreferences
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class UserPreferencesTest {

    private lateinit var prefs: UserPreferences

    @Before
    fun setUp() {
        prefs = UserPreferences(ApplicationProvider.getApplicationContext())
    }

    @Test
    fun activeAlarmState_setsAdvancesAndClears() = runTest {
        prefs.clearActiveAlarmState()
        assertNull(prefs.getActiveAlarmIdOnce())
        assertEquals(0, prefs.getActiveMissionIndexOnce())

        prefs.setActiveAlarmState(alarmId = 42L, missionIndex = 1)
        assertEquals(42L, prefs.getActiveAlarmIdOnce())
        assertEquals(1, prefs.getActiveMissionIndexOnce())

        prefs.setActiveMissionIndex(2)
        assertEquals(2, prefs.getActiveMissionIndexOnce())

        prefs.clearActiveAlarmState()
        assertNull(prefs.getActiveAlarmIdOnce())
        assertEquals(0, prefs.getActiveMissionIndexOnce())
    }

    @Test
    fun settingsPreferences_updateAndClampValues() = runTest {
        prefs.setAccentColorName("DYNAMIC")
        assertEquals("DYNAMIC", prefs.accentColorName.first())
        assertTrue(prefs.useDynamicColor.first())

        prefs.setAccentColorName("LILAC")
        assertEquals("LILAC", prefs.accentColorName.first())
        assertFalse(prefs.useDynamicColor.first())

        prefs.setUse24HourFormat(true)
        assertTrue(prefs.use24HourFormat.first())

        prefs.setForceSpeakerForAlarms(false)
        assertFalse(prefs.getForceSpeakerForAlarmsOnce())

        prefs.setShowMiniTimer(false)
        assertFalse(prefs.showMiniTimer.first())

        prefs.setAutoStartPresets(false)
        assertFalse(prefs.autoStartPresets.first())

        prefs.setSpeakTimeIntervalSeconds(-15)
        assertEquals(0, prefs.speakTimeIntervalSeconds.first())

        prefs.setSpeakTimeIntervalSeconds(60)
        assertEquals(60, prefs.speakTimeIntervalSeconds.first())
    }
}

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
    fun snoozedAlarmState_setsAndClears() = runTest {
        prefs.clearSnoozedAlarmState()
        assertNull(prefs.getSnoozedAlarmStateOnce())

        prefs.setSnoozedAlarmState(
            alarmId = 17L,
            snoozeUntilMillis = 1_700_000_300_000L,
            snoozeCount = 2
        )
        val saved = prefs.getSnoozedAlarmStateOnce()
        assertEquals(17L, saved?.alarmId)
        assertEquals(1_700_000_300_000L, saved?.snoozeUntilMillis)
        assertEquals(2, saved?.snoozeCount)

        prefs.clearSnoozedAlarmState()
        assertNull(prefs.getSnoozedAlarmStateOnce())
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

        assertTrue(prefs.getOverrideDndAndSilentModeOnce())
        prefs.setOverrideDndAndSilentMode(false)
        assertFalse(prefs.getOverrideDndAndSilentModeOnce())

        assertTrue(prefs.getLowerVolumeDuringMissionOnce())
        prefs.setLowerVolumeDuringMission(false)
        assertFalse(prefs.getLowerVolumeDuringMissionOnce())

        assertTrue(prefs.getMissionMuteButtonEnabledOnce())
        prefs.setMissionMuteButtonEnabled(false)
        assertFalse(prefs.getMissionMuteButtonEnabledOnce())

        prefs.setShowMiniTimer(false)
        assertFalse(prefs.showMiniTimer.first())

        prefs.setAutoStartPresets(false)
        assertFalse(prefs.autoStartPresets.first())
    }
}

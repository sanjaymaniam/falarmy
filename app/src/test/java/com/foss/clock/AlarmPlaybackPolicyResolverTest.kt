package com.foss.clock

import android.app.NotificationManager
import android.media.AudioManager
import com.foss.clock.domain.alarm.AlarmPlaybackPolicyResolver
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AlarmPlaybackPolicyResolverTest {

    @Test
    fun overrideEnabled_playsOnTopEvenInTotalSilenceAndSilentMode() {
        val policy = AlarmPlaybackPolicyResolver.resolve(
            overrideDndAndSilentMode = true,
            alarmVibrate = true,
            interruptionFilter = NotificationManager.INTERRUPTION_FILTER_NONE,
            dndAllowsAlarms = false,
            ringerMode = AudioManager.RINGER_MODE_SILENT,
            currentAlarmVolume = 0
        )

        assertTrue(policy.playAudio)
        assertTrue(policy.overrideVolume)
        assertTrue(policy.vibrate)
        assertTrue(policy.bypassDnd)
    }

    @Test
    fun overrideDisabled_totalSilenceBlocksAudioAndVibration() {
        val policy = AlarmPlaybackPolicyResolver.resolve(
            overrideDndAndSilentMode = false,
            alarmVibrate = true,
            interruptionFilter = NotificationManager.INTERRUPTION_FILTER_NONE,
            dndAllowsAlarms = true,
            ringerMode = AudioManager.RINGER_MODE_NORMAL,
            currentAlarmVolume = 5
        )

        assertFalse(policy.playAudio)
        assertFalse(policy.overrideVolume)
        assertFalse(policy.vibrate)
        assertFalse(policy.bypassDnd)
    }

    @Test
    fun overrideDisabled_priorityDndRespectsAlarmsCategory() {
        val blocked = AlarmPlaybackPolicyResolver.resolve(
            overrideDndAndSilentMode = false,
            alarmVibrate = true,
            interruptionFilter = NotificationManager.INTERRUPTION_FILTER_PRIORITY,
            dndAllowsAlarms = false,
            ringerMode = AudioManager.RINGER_MODE_NORMAL,
            currentAlarmVolume = 5
        )
        assertFalse(blocked.playAudio)
        assertFalse(blocked.vibrate)
        assertFalse(blocked.bypassDnd)

        val allowed = AlarmPlaybackPolicyResolver.resolve(
            overrideDndAndSilentMode = false,
            alarmVibrate = true,
            interruptionFilter = NotificationManager.INTERRUPTION_FILTER_PRIORITY,
            dndAllowsAlarms = true,
            ringerMode = AudioManager.RINGER_MODE_NORMAL,
            currentAlarmVolume = 5
        )
        assertTrue(allowed.playAudio)
        assertFalse(allowed.overrideVolume)
        assertTrue(allowed.vibrate)
        assertFalse(allowed.bypassDnd)
    }

    @Test
    fun overrideDisabled_silentModeSilencesAudioAndVibration() {
        val policy = AlarmPlaybackPolicyResolver.resolve(
            overrideDndAndSilentMode = false,
            alarmVibrate = true,
            interruptionFilter = NotificationManager.INTERRUPTION_FILTER_ALL,
            dndAllowsAlarms = true,
            ringerMode = AudioManager.RINGER_MODE_SILENT,
            currentAlarmVolume = 5
        )

        assertFalse(policy.playAudio)
        assertFalse(policy.overrideVolume)
        assertFalse(policy.vibrate)
        assertFalse(policy.bypassDnd)
    }

    @Test
    fun overrideDisabled_vibrateModeSuppressesAudioOnly() {
        val policy = AlarmPlaybackPolicyResolver.resolve(
            overrideDndAndSilentMode = false,
            alarmVibrate = true,
            interruptionFilter = NotificationManager.INTERRUPTION_FILTER_ALL,
            dndAllowsAlarms = true,
            ringerMode = AudioManager.RINGER_MODE_VIBRATE,
            currentAlarmVolume = 5
        )

        assertFalse(policy.playAudio)
        assertFalse(policy.overrideVolume)
        assertTrue(policy.vibrate)
        assertFalse(policy.bypassDnd)
    }

    @Test
    fun overrideDisabled_normalModeRespectsZeroAlarmVolume() {
        val muted = AlarmPlaybackPolicyResolver.resolve(
            overrideDndAndSilentMode = false,
            alarmVibrate = false,
            interruptionFilter = NotificationManager.INTERRUPTION_FILTER_ALL,
            dndAllowsAlarms = true,
            ringerMode = AudioManager.RINGER_MODE_NORMAL,
            currentAlarmVolume = 0
        )

        assertFalse(muted.playAudio)
        assertFalse(muted.overrideVolume)
        assertFalse(muted.vibrate)
        assertEquals(false, muted.bypassDnd)
    }
}

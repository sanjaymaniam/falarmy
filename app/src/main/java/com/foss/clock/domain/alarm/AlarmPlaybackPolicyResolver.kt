package com.foss.clock.domain.alarm

import android.app.NotificationManager
import android.media.AudioManager

data class AlarmPlaybackPolicy(
    val playAudio: Boolean,
    val overrideVolume: Boolean,
    val vibrate: Boolean,
    val bypassDnd: Boolean
)

/**
 * Resolves whether an alarm should play audio, override system alarm volume,
 * vibrate, and bypass DND based on the optional override preference and
 * current device DND / ringer state.
 */
object AlarmPlaybackPolicyResolver {

    fun resolve(
        overrideDndAndSilentMode: Boolean,
        alarmVibrate: Boolean,
        interruptionFilter: Int,
        dndAllowsAlarms: Boolean,
        ringerMode: Int,
        currentAlarmVolume: Int
    ): AlarmPlaybackPolicy {
        if (overrideDndAndSilentMode) {
            return AlarmPlaybackPolicy(
                playAudio = true,
                overrideVolume = true,
                vibrate = alarmVibrate,
                bypassDnd = true
            )
        }

        val isDndBlocking = interruptionFilter == NotificationManager.INTERRUPTION_FILTER_NONE ||
            (interruptionFilter == NotificationManager.INTERRUPTION_FILTER_PRIORITY && !dndAllowsAlarms)

        if (isDndBlocking) {
            return AlarmPlaybackPolicy(
                playAudio = false,
                overrideVolume = false,
                vibrate = false,
                bypassDnd = false
            )
        }

        return when (ringerMode) {
            AudioManager.RINGER_MODE_SILENT -> AlarmPlaybackPolicy(
                playAudio = false,
                overrideVolume = false,
                vibrate = false,
                bypassDnd = false
            )
            AudioManager.RINGER_MODE_VIBRATE -> AlarmPlaybackPolicy(
                playAudio = false,
                overrideVolume = false,
                vibrate = alarmVibrate,
                bypassDnd = false
            )
            else -> AlarmPlaybackPolicy(
                playAudio = currentAlarmVolume > 0,
                overrideVolume = false,
                vibrate = alarmVibrate,
                bypassDnd = false
            )
        }
    }
}

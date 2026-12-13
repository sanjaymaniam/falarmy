package com.foss.clock.domain.alarm

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

data class SoundPreviewState(
    val isPlaying: Boolean = false,
    val rampProgressPercent: Int = 0
)

/**
 * Previews an alarm's audio, STREAM_ALARM volume level, quadratic gradual ramp,
 * speaker routing, and vibration without scheduling or firing an actual alarm.
 */
class AlarmSoundPreviewPlayer(
    private val context: Context,
    private val scope: CoroutineScope
) {
    private val audioManager = context.getSystemService(AudioManager::class.java)
    private val vibrator = context.getSystemService(VibratorManager::class.java).defaultVibrator

    private var mediaPlayer: MediaPlayer? = null
    private var rampJob: Job? = null
    private var originalAlarmVolume: Int? = null

    private val _state = MutableStateFlow(SoundPreviewState())
    val state: StateFlow<SoundPreviewState> = _state.asStateFlow()

    fun start(
        ringtoneUri: String?,
        volumePercent: Int,
        gradualRampSeconds: Int,
        vibrate: Boolean,
        forceSpeaker: Boolean
    ) {
        stop()

        if (originalAlarmVolume == null) {
            originalAlarmVolume = audioManager.getStreamVolume(AudioManager.STREAM_ALARM)
        }
        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM)
        val targetVol = ((volumePercent.coerceIn(10, 100) / 100f) * maxVol)
            .roundToInt()
            .coerceIn(1, maxVol)
        audioManager.setStreamVolume(AudioManager.STREAM_ALARM, targetVol, 0)

        val uri = ringtoneUri?.let { Uri.parse(it) }
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val player = MediaPlayer().apply {
            setAudioAttributes(attrs)
            isLooping = true
            if (forceSpeaker) {
                audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
                    .firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }
                    ?.let { setPreferredDevice(it) }
            }
        }

        val started = runCatching {
            player.setDataSource(context, uri)
            player.prepare()
            val rampSeconds = gradualRampSeconds.coerceIn(0, 300)
            val initialVol = if (rampSeconds > 0) 0.02f else 1.0f
            player.setVolume(initialVol, initialVol)
            player.start()
            mediaPlayer = player

            _state.value = SoundPreviewState(
                isPlaying = true,
                rampProgressPercent = if (rampSeconds > 0) 2 else 100
            )

            if (rampSeconds > 0) {
                rampJob = scope.launch {
                    val totalMillis = rampSeconds * 1000L
                    val startMs = System.currentTimeMillis()
                    while (isActive) {
                        val elapsed = System.currentTimeMillis() - startMs
                        val progress = (elapsed.toFloat() / totalMillis.toFloat()).coerceIn(0f, 1f)
                        val vol = 0.02f + 0.98f * (progress * progress)
                        mediaPlayer?.setVolume(vol, vol)
                        _state.value = SoundPreviewState(
                            isPlaying = true,
                            rampProgressPercent = (vol * 100f).roundToInt()
                        )
                        if (progress >= 1f) break
                        delay(100L)
                    }
                }
            }
        }.isSuccess

        if (!started) {
            player.release()
            restoreVolume()
            return
        }

        if (vibrate && vibrator.hasVibrator()) {
            val effect = VibrationEffect.createWaveform(longArrayOf(0, 600, 400), 0)
            val vibAttrs = VibrationAttributes.Builder()
                .setUsage(VibrationAttributes.USAGE_ALARM)
                .build()
            vibrator.vibrate(effect, vibAttrs)
        }
    }

    fun stop() {
        rampJob?.cancel()
        rampJob = null
        mediaPlayer?.let { p ->
            runCatching { if (p.isPlaying) p.stop() }
            p.release()
        }
        mediaPlayer = null
        vibrator.cancel()
        restoreVolume()
        _state.value = SoundPreviewState()
    }

    private fun restoreVolume() {
        val saved = originalAlarmVolume ?: return
        audioManager.setStreamVolume(AudioManager.STREAM_ALARM, saved, 0)
        originalAlarmVolume = null
    }
}

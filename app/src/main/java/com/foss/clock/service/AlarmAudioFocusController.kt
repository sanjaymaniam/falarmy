package com.foss.clock.service

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager

/**
 * Manages exclusive transient audio focus for alarm and timer playback so active
 * media apps (music, podcasts, video) pause instead of playing underneath alerts.
 */
internal class AlarmAudioFocusController(context: Context) {

    private val audioManager: AudioManager? =
        context.getSystemService(AudioManager::class.java)

    private var activeRequest: AudioFocusRequest? = null

    fun requestFocus(audioAttributes: AudioAttributes): Boolean {
        abandonFocus()
        val manager = audioManager ?: return false
        val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            .setAudioAttributes(audioAttributes)
            .setAcceptsDelayedFocusGain(false)
            .setWillPauseWhenDucked(false)
            .setOnAudioFocusChangeListener { /* Keep alert audible; do not duck or stop on transient changes. */ }
            .build()

        val result = manager.requestAudioFocus(request)
        if (result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED) {
            activeRequest = request
            return true
        }
        return false
    }

    fun abandonFocus() {
        val request = activeRequest ?: return
        activeRequest = null
        runCatching { audioManager?.abandonAudioFocusRequest(request) }
    }
}

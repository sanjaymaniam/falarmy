package com.foss.clock.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.foss.clock.R
import com.foss.clock.app.ClockApplication
import com.foss.clock.data.db.AlarmEntity
import com.foss.clock.domain.alarm.AlarmPlaybackPolicy
import com.foss.clock.domain.alarm.AlarmPlaybackPolicyResolver
import com.foss.clock.domain.alarm.BundledAlarmSounds
import com.foss.clock.domain.alarm.MissionAudioController
import com.foss.clock.domain.alarm.MissionAudioState
import com.foss.clock.domain.mission.MissionConfig
import com.foss.clock.domain.mission.MissionRunner
import com.foss.clock.ui.ringing.AlarmActivity
import com.foss.clock.ui.ringing.SnoozeOverlay
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

data class SnoozedAlarmUiState(
    val alarmId: Long,
    val label: String,
    val snoozeUntilMillis: Long,
    val snoozeCount: Int,
    val maxSnoozeCount: Int
)

data class RingingState(
    val isRinging: Boolean = false,
    val alarm: AlarmEntity? = null,
    val missions: List<MissionConfig> = emptyList(),
    val activeMissionIndex: Int = 0,
    val snoozeCount: Int = 0,
    val missionAudio: MissionAudioState = MissionAudioState()
)

/**
 * Foreground service managing alarm audio (USAGE_ALARM), gradual volume ramp,
 * vibration, wake lock, full-screen intent notification, and Direct Boot state.
 */
class AlarmForegroundService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var mediaPlayer: MediaPlayer? = null
    private val audioFocusController by lazy { AlarmAudioFocusController(this) }
    private val missionAudioController = MissionAudioController()
    private var rampJob: Job? = null
    private var missionAudioTickerJob: Job? = null
    private var volumeFadeJob: Job? = null
    private var displayedVolumeMultiplier: Float = 1.0f
    private var ttsJob: Job? = null
    private var tts: TextToSpeech? = null
    private var ttsReady: Boolean = false
    private var isTtsSpeaking: Boolean = false
    private var isVibrationPausedForMute: Boolean = false
    private var shouldVibrateForCurrentAlarm: Boolean = false
    private var wakeLock: PowerManager.WakeLock? = null
    private var screenReceiverRegistered: Boolean = false
    private val snoozeOverlay by lazy { SnoozeOverlay(this) }
    private var snoozeTickerJob: Job? = null

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val alarmId = _ringingState.value.alarm?.id ?: return
            if (_ringingState.value.isRinging) {
                launchAlarmActivity(alarmId)
            }
        }
    }

    private var originalAlarmVolume: Int? = null
    private var currentPlayerVolume: Float = 1f

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START_ALARM -> {
                val alarmId = intent.getLongExtra(AlarmReceiver.EXTRA_ALARM_ID, -1L)
                val isSnooze = intent.getBooleanExtra(AlarmReceiver.EXTRA_IS_SNOOZE, false)
                val snoozeCount = intent.getIntExtra(AlarmReceiver.EXTRA_SNOOZE_COUNT, 0)
                if (alarmId != -1L) {
                    startAlarm(alarmId, isSnooze, snoozeCount)
                } else {
                    stopSelf()
                }
            }
            ACTION_DISMISS_ALARM -> dismissAlarm()
            ACTION_SNOOZE_ALARM -> snoozeAlarm()
            ACTION_RESUME_SNOOZE -> resumeSnooze()
            ACTION_ADVANCE_MISSION -> advanceMission()
            ACTION_MISSION_INTERACTION -> handleMissionInteraction()
            ACTION_TOGGLE_MISSION_MUTE -> handleToggleMissionMute()
            ACTION_BRING_TO_FRONT -> {
                val alarmId = _ringingState.value.alarm?.id
                if (alarmId != null && _ringingState.value.isRinging) {
                    serviceScope.launch {
                        delay(250L)
                        if (_ringingState.value.isRinging) {
                            launchAlarmActivity(alarmId)
                        }
                    }
                }
            }
        }
        return START_STICKY
    }

    private fun startAlarm(alarmId: Long, isSnooze: Boolean, snoozeCount: Int) {
        ensureChannel()

        val placeholderNotification = buildNotification(
            alarmLabel = getString(R.string.app_name),
            alarmId = alarmId,
            channelId = CHANNEL_ID
        )
        startForeground(
            NOTIFICATION_ID,
            placeholderNotification,
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
        )

        acquireWakeLock()

        serviceScope.launch {
            val container = (application as ClockApplication).container
            val alarmDao = container.database.alarmDao()
            val alarm = alarmDao.getById(alarmId)
            if (alarm == null) {
                stopAlarmAndSelf()
                return@launch
            }

            // Clear any previous snooze UI/state for this alarm now that it is ringing
            stopSnoozeOverlayAndTicker()
            val savedSnooze = container.userPreferences.getSnoozedAlarmStateOnce()
            if (isSnooze || savedSnooze?.alarmId == alarmId) {
                container.userPreferences.clearSnoozedAlarmState()
                _snoozeState.value = null
            }

            // Persist active alarm state in Device Protected Storage for reboot resilience
            val existingMissionIndex = container.userPreferences.getActiveMissionIndexOnce()
            container.userPreferences.setActiveAlarmState(alarmId, existingMissionIndex)

            // Update schedule for the next occurrence (or disable one-time alarm)
            if (!isSnooze) {
                if (alarm.repeatDaysBitmask == 0) {
                    alarmDao.setEnabled(alarm.id, false)
                } else {
                    if (alarm.skipNextOccurrence) {
                        alarmDao.setSkipNextOccurrence(alarm.id, false)
                    }
                    container.alarmScheduler.schedule(alarm.copy(skipNextOccurrence = false))
                }
            }

            // Refresh notification with actual alarm label and DND channel policy
            val overrideDndAndSilent = container.userPreferences.getOverrideDndAndSilentModeOnce()
            val playbackPolicy = resolvePlaybackPolicy(
                overrideDndAndSilentMode = overrideDndAndSilent,
                alarmVibrate = alarm.vibrate
            )
            val notificationChannelId = if (playbackPolicy.bypassDnd) {
                CHANNEL_ID
            } else {
                CHANNEL_ID_RESPECT_DND
            }
            val notificationManager = getSystemService(NotificationManager::class.java)
            notificationManager.notify(
                NOTIFICATION_ID,
                buildNotification(
                    alarmLabel = alarm.label.ifBlank { formatTime(alarm.hour, alarm.minute) },
                    alarmId = alarm.id,
                    channelId = notificationChannelId
                )
            )

            missionAudioController.reset()
            missionAudioController.configure(
                lowerVolumeEnabled = alarm.lowerVolumeOnTouch,
                muteButtonEnabled = false,
                focusVolumeMultiplier = alarm.lowerVolumeOnTouchPercent.coerceIn(0, 100) / 100f
            )
            displayedVolumeMultiplier = missionAudioController.state.volumeMultiplier
            isVibrationPausedForMute = false
            isTtsSpeaking = false
            shouldVibrateForCurrentAlarm = playbackPolicy.vibrate

            val missions = MissionRunner.parseMissions(alarm.missionsJson)
            if (existingMissionIndex > 0 && missions.isNotEmpty()) {
                missionAudioController.onMissionInteraction(SystemClock.elapsedRealtime())
            }
            _ringingState.value = RingingState(
                isRinging = true,
                alarm = alarm,
                missions = missions,
                activeMissionIndex = existingMissionIndex.coerceIn(0, missions.size),
                snoozeCount = snoozeCount,
                missionAudio = missionAudioController.state
            )
            PowerMenuGuardController.enableForRinging(this@AlarmForegroundService)

            val forceSpeaker = container.userPreferences.getForceSpeakerForAlarmsOnce()
            val speakIntervalSec = alarm.speakTimeIntervalSeconds
            val use24Hour = container.userPreferences.use24HourFormat.first()
            if (playbackPolicy.overrideVolume) {
                overrideSystemVolume(alarm.volumePercent)
            }
            if (playbackPolicy.playAudio) {
                startAudio(alarm, forceSpeaker)
                startMissionAudioTicker()
            }
            if (playbackPolicy.vibrate) {
                startVibration()
            }
            if (playbackPolicy.playAudio && speakIntervalSec > 0) {
                startSpokenTimeAnnouncer(speakIntervalSec, use24Hour)
            }

            registerScreenReceiver()
            launchAlarmActivity(alarm.id)
        }
    }

    private fun dismissAlarm() {
        serviceScope.launch {
            val alarm = _ringingState.value.alarm
            val container = (application as ClockApplication).container
            container.userPreferences.clearActiveAlarmState()
            if (alarm != null) {
                container.alarmScheduler.cancelSnooze(alarm.id)
                val savedSnooze = container.userPreferences.getSnoozedAlarmStateOnce()
                if (savedSnooze?.alarmId == alarm.id) {
                    container.userPreferences.clearSnoozedAlarmState()
                }
            }
            scheduleWakeUpCheckIfConfigured(alarm, container)
            stopAlarmAndSelf()
        }
    }

    private fun scheduleWakeUpCheckIfConfigured(
        alarm: AlarmEntity?,
        container: com.foss.clock.app.AppContainer
    ) {
        val checkMins = alarm?.wakeUpCheckMinutes ?: return
        container.alarmScheduler.scheduleWakeUpCheck(
            alarmId = alarm.id,
            triggerAtMillis = System.currentTimeMillis() + checkMins * 60_000L
        )
    }

    private fun snoozeAlarm() {
        serviceScope.launch {
            val state = _ringingState.value
            val alarm = state.alarm
            val container = (application as ClockApplication).container
            container.userPreferences.clearActiveAlarmState()

            if (alarm != null && state.snoozeCount < alarm.maxSnoozeCount) {
                val nextSnoozeCount = state.snoozeCount + 1
                val snoozeAtMillis = System.currentTimeMillis() + alarm.snoozeMinutes * 60_000L
                container.userPreferences.setSnoozedAlarmState(
                    alarmId = alarm.id,
                    snoozeUntilMillis = snoozeAtMillis,
                    snoozeCount = nextSnoozeCount
                )
                container.alarmScheduler.scheduleSnooze(
                    alarmId = alarm.id,
                    triggerAtMillis = snoozeAtMillis,
                    snoozeCount = nextSnoozeCount
                )

                stopRingingComponents()
                enterSnoozeMode(
                    alarm = alarm,
                    snoozeUntilMillis = snoozeAtMillis,
                    snoozeCount = nextSnoozeCount
                )
            } else {
                container.userPreferences.clearSnoozedAlarmState()
                stopAlarmAndSelf()
            }
        }
    }

    private fun resumeSnooze() {
        ensureChannel()
        startForeground(
            NOTIFICATION_ID,
            buildSnoozeNotification(
                alarmLabel = getString(R.string.app_name),
                snoozeUntilMillis = System.currentTimeMillis(),
                snoozeCount = 1,
                maxSnoozeCount = 0,
                use24Hour = false
            ),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
        )

        serviceScope.launch {
            val container = (application as ClockApplication).container
            val saved = container.userPreferences.getSnoozedAlarmStateOnce()
            if (saved == null) {
                if (!_ringingState.value.isRinging) {
                    stopAlarmAndSelf()
                }
                return@launch
            }
            val alarm = container.database.alarmDao().getById(saved.alarmId)
            if (alarm == null) {
                container.alarmScheduler.cancelSnooze(saved.alarmId)
                container.userPreferences.clearSnoozedAlarmState()
                stopAlarmAndSelf()
                return@launch
            }
            if (saved.snoozeUntilMillis <= System.currentTimeMillis()) {
                startAlarm(alarm.id, isSnooze = true, snoozeCount = saved.snoozeCount)
                return@launch
            }
            if (_ringingState.value.isRinging) {
                return@launch
            }
            enterSnoozeMode(
                alarm = alarm,
                snoozeUntilMillis = saved.snoozeUntilMillis,
                snoozeCount = saved.snoozeCount
            )
        }
    }

    private suspend fun enterSnoozeMode(
        alarm: AlarmEntity,
        snoozeUntilMillis: Long,
        snoozeCount: Int
    ) {
        ensureChannel()
        val container = (application as ClockApplication).container
        val use24Hour = container.userPreferences.use24HourFormat.first()
        val label = alarm.label.ifBlank { formatTime(alarm.hour, alarm.minute) }

        _snoozeState.value = SnoozedAlarmUiState(
            alarmId = alarm.id,
            label = label,
            snoozeUntilMillis = snoozeUntilMillis,
            snoozeCount = snoozeCount,
            maxSnoozeCount = alarm.maxSnoozeCount
        )

        val notification = buildSnoozeNotification(
            alarmLabel = label,
            snoozeUntilMillis = snoozeUntilMillis,
            snoozeCount = snoozeCount,
            maxSnoozeCount = alarm.maxSnoozeCount,
            use24Hour = use24Hour
        )
        startForeground(
            NOTIFICATION_ID,
            notification,
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
        )

        startSnoozeTicker(
            snoozeUntilMillis = snoozeUntilMillis,
            snoozeCount = snoozeCount,
            maxSnoozeCount = alarm.maxSnoozeCount
        )
    }

    private fun startSnoozeTicker(
        snoozeUntilMillis: Long,
        snoozeCount: Int,
        maxSnoozeCount: Int
    ) {
        snoozeTickerJob?.cancel()
        val initialRemaining = (snoozeUntilMillis - System.currentTimeMillis()).coerceAtLeast(0L)
        snoozeOverlay.showOrUpdate(
            remainingMillis = initialRemaining,
            snoozeCount = snoozeCount,
            maxSnoozeCount = maxSnoozeCount
        )
        snoozeTickerJob = serviceScope.launch {
            while (isActive) {
                delay(1_000L)
                val remaining = snoozeUntilMillis - System.currentTimeMillis()
                if (remaining <= 0L) {
                    snoozeOverlay.showOrUpdate(
                        remainingMillis = 0L,
                        snoozeCount = snoozeCount,
                        maxSnoozeCount = maxSnoozeCount
                    )
                    break
                }
                snoozeOverlay.showOrUpdate(
                    remainingMillis = remaining,
                    snoozeCount = snoozeCount,
                    maxSnoozeCount = maxSnoozeCount
                )
            }
        }
    }

    private fun stopSnoozeOverlayAndTicker() {
        snoozeTickerJob?.cancel()
        snoozeTickerJob = null
        snoozeOverlay.dismiss()
    }

    private fun advanceMission() {
        serviceScope.launch {
            val state = _ringingState.value
            val nextIndex = state.activeMissionIndex + 1
            val container = (application as ClockApplication).container
            if (nextIndex >= state.missions.size) {
                container.userPreferences.clearActiveAlarmState()
                state.alarm?.let { alarm ->
                    container.alarmScheduler.cancelSnooze(alarm.id)
                    val savedSnooze = container.userPreferences.getSnoozedAlarmStateOnce()
                    if (savedSnooze?.alarmId == alarm.id) {
                        container.userPreferences.clearSnoozedAlarmState()
                    }
                }
                scheduleWakeUpCheckIfConfigured(state.alarm, container)
                stopAlarmAndSelf()
            } else {
                container.userPreferences.setActiveMissionIndex(nextIndex)
                val updatedAudio = missionAudioController.onMissionInteraction(SystemClock.elapsedRealtime())
                _ringingState.value = state.copy(
                    activeMissionIndex = nextIndex,
                    missionAudio = updatedAudio
                )
                applyMissionAudioEffects(updatedAudio)
            }
        }
    }

    private fun resolvePlaybackPolicy(
        overrideDndAndSilentMode: Boolean,
        alarmVibrate: Boolean
    ): AlarmPlaybackPolicy {
        val notificationManager = getSystemService(NotificationManager::class.java)
        val audioManager = getSystemService(AudioManager::class.java)
        val interruptionFilter = notificationManager.currentInterruptionFilter
        val dndAllowsAlarms = runCatching {
            val policy = notificationManager.notificationPolicy
            (policy.priorityCategories and NotificationManager.Policy.PRIORITY_CATEGORY_ALARMS) != 0
        }.getOrDefault(false)
        val ringerMode = audioManager.ringerMode
        val currentAlarmVolume = audioManager.getStreamVolume(AudioManager.STREAM_ALARM)

        return AlarmPlaybackPolicyResolver.resolve(
            overrideDndAndSilentMode = overrideDndAndSilentMode,
            alarmVibrate = alarmVibrate,
            interruptionFilter = interruptionFilter,
            dndAllowsAlarms = dndAllowsAlarms,
            ringerMode = ringerMode,
            currentAlarmVolume = currentAlarmVolume
        )
    }

    private fun overrideSystemVolume(volumePercent: Int) {
        val audioManager = getSystemService(AudioManager::class.java)
        if (originalAlarmVolume == null) {
            originalAlarmVolume = audioManager.getStreamVolume(AudioManager.STREAM_ALARM)
        }
        val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM)
        val targetVol = ((volumePercent.coerceIn(10, 100) / 100f) * maxVol)
            .roundToInt()
            .coerceIn(1, maxVol)
        audioManager.setStreamVolume(AudioManager.STREAM_ALARM, targetVol, 0)
    }

    private fun restoreSystemVolume() {
        val saved = originalAlarmVolume ?: return
        val audioManager = getSystemService(AudioManager::class.java)
        audioManager.setStreamVolume(AudioManager.STREAM_ALARM, saved, 0)
        originalAlarmVolume = null
    }

    private fun startAudio(alarm: AlarmEntity, forceSpeaker: Boolean) {
        stopAudio()

        val uri = BundledAlarmSounds.resolvePlaybackUri(this, alarm.ringtoneUri)

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        audioFocusController.requestFocus(audioAttributes)

        val player = MediaPlayer().apply {
            setAudioAttributes(audioAttributes)
            isLooping = true
            if (forceSpeaker) {
                findBuiltInSpeaker()?.let { setPreferredDevice(it) }
            }
        }

        val started = runCatching {
            player.setDataSource(this, uri)
            player.prepare()
            val rampSeconds = alarm.gradualRampSeconds.coerceIn(0, 300)
            currentPlayerVolume = if (rampSeconds > 0) 0.02f else 1.0f
            mediaPlayer = player
            applyEffectiveVolume()
            player.start()

            if (rampSeconds > 0) {
                startVolumeRamp(rampSeconds)
            }
        }.isSuccess

        if (!started) {
            player.release()
            audioFocusController.abandonFocus()
        }
    }

    private fun startVolumeRamp(rampSeconds: Int) {
        rampJob?.cancel()
        rampJob = serviceScope.launch {
            val totalMillis = rampSeconds * 1000L
            val startTime = System.currentTimeMillis()
            while (isActive) {
                val elapsed = System.currentTimeMillis() - startTime
                val progress = (elapsed.toFloat() / totalMillis.toFloat()).coerceIn(0f, 1f)
                // Quadratic curve feels natural on linear hardware volume
                currentPlayerVolume = 0.02f + 0.98f * (progress * progress)
                applyEffectiveVolume()
                if (progress >= 1f) break
                delay(100L)
            }
        }
    }

    private fun findBuiltInSpeaker(): AudioDeviceInfo? {
        val audioManager = getSystemService(AudioManager::class.java)
        return audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            .firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }
    }

    private fun handleMissionInteraction() {
        val state = _ringingState.value
        if (!state.isRinging) return
        val updated = missionAudioController.onMissionInteraction(SystemClock.elapsedRealtime())
        _ringingState.value = state.copy(missionAudio = updated)
        applyMissionAudioEffects(updated)
    }

    private fun handleToggleMissionMute() {
        val state = _ringingState.value
        if (!state.isRinging) return
        val updated = missionAudioController.toggleMute(SystemClock.elapsedRealtime())
        _ringingState.value = state.copy(missionAudio = updated)
        applyMissionAudioEffects(updated)
    }

    private fun startMissionAudioTicker() {
        missionAudioTickerJob?.cancel()
        missionAudioTickerJob = serviceScope.launch {
            while (isActive) {
                delay(100L)
                val state = _ringingState.value
                if (!state.isRinging) break
                val previous = state.missionAudio
                val updated = missionAudioController.tick(SystemClock.elapsedRealtime())
                if (updated != previous) {
                    _ringingState.value = state.copy(missionAudio = updated)
                    applyMissionAudioEffects(updated)
                }
            }
        }
    }

    private fun applyMissionAudioEffects(missionState: MissionAudioState) {
        if (missionState.isMuted) {
            if (!isVibrationPausedForMute && shouldVibrateForCurrentAlarm) {
                stopVibration()
                isVibrationPausedForMute = true
            }
            if (isTtsSpeaking) {
                runCatching { tts?.stop() }
                isTtsSpeaking = false
            }
        } else if (isVibrationPausedForMute) {
            isVibrationPausedForMute = false
            if (shouldVibrateForCurrentAlarm && _ringingState.value.isRinging) {
                startVibration()
            }
        }
        animateVolumeMultiplierTo(missionState.volumeMultiplier)
    }

    private fun animateVolumeMultiplierTo(target: Float) {
        val clampedTarget = target.coerceIn(0f, 1f)
        val start = displayedVolumeMultiplier
        val delta = clampedTarget - start
        if (kotlin.math.abs(delta) < 0.005f) {
            displayedVolumeMultiplier = clampedTarget
            applyEffectiveVolume()
            return
        }
        volumeFadeJob?.cancel()
        // Smooth, natural fade down (~300ms) and gentle fade up (~350ms per step or tracked ramp)
        val durationMs = if (clampedTarget < start) 300L else 350L
        volumeFadeJob = serviceScope.launch {
            val startTime = SystemClock.elapsedRealtime()
            while (isActive) {
                val elapsed = SystemClock.elapsedRealtime() - startTime
                val t = (elapsed.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                // Smooth ease-out curve avoids abrupt audio jumps
                val eased = 1f - (1f - t) * (1f - t)
                displayedVolumeMultiplier = start + delta * eased
                applyEffectiveVolume()
                if (t >= 1f) break
                delay(25L)
            }
        }
    }

    private fun applyEffectiveVolume() {
        val player = mediaPlayer ?: return
        val base = currentPlayerVolume.coerceIn(0f, 1f)
        val multiplier = displayedVolumeMultiplier.coerceIn(0f, 1f)
        val effective = if (multiplier <= 0.001f) {
            0f
        } else {
            val minAudible = if (base > 0f &&
                !missionAudioController.state.isMuted &&
                missionAudioController.state.volumeMultiplier > 0f
            ) {
                0.02f.coerceAtMost(base)
            } else {
                0f
            }
            val missionAdjusted = (base * multiplier).coerceAtLeast(minAudible)
            if (isTtsSpeaking) {
                val ttsDucked = (base * 0.15f).coerceAtMost(0.15f)
                missionAdjusted.coerceAtMost(ttsDucked)
            } else {
                missionAdjusted
            }
        }
        runCatching { player.setVolume(effective, effective) }
    }

    private fun stopAudio() {
        rampJob?.cancel()
        rampJob = null
        missionAudioTickerJob?.cancel()
        missionAudioTickerJob = null
        volumeFadeJob?.cancel()
        volumeFadeJob = null
        displayedVolumeMultiplier = 1.0f
        missionAudioController.reset()
        isVibrationPausedForMute = false
        isTtsSpeaking = false
        stopSpokenTimeAnnouncer()
        mediaPlayer?.let { player ->
            runCatching {
                if (player.isPlaying) player.stop()
            }
            player.release()
        }
        mediaPlayer = null
        audioFocusController.abandonFocus()
    }

    private fun startSpokenTimeAnnouncer(intervalSeconds: Int, use24Hour: Boolean) {
        stopSpokenTimeAnnouncer()
        ttsReady = false
        val speechAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()

        val engine = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.getDefault()
                tts?.setAudioAttributes(speechAttrs)
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        isTtsSpeaking = true
                        applyEffectiveVolume()
                    }

                    override fun onDone(utteranceId: String?) {
                        isTtsSpeaking = false
                        applyEffectiveVolume()
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        isTtsSpeaking = false
                        applyEffectiveVolume()
                    }
                })
                ttsReady = true
            }
        }
        tts = engine

        ttsJob = serviceScope.launch {
            // Brief initial delay so TTS engine finishes binding and ringtone establishes
            delay(3_000L)
            while (isActive) {
                if (ttsReady && !missionAudioController.state.isMuted) {
                    val phrase = buildTimePhrase(LocalTime.now(), use24Hour)
                    tts?.speak(phrase, TextToSpeech.QUEUE_FLUSH, null, "falarmy_time_${System.currentTimeMillis()}")
                }
                delay(intervalSeconds * 1000L)
            }
        }
    }

    private fun stopSpokenTimeAnnouncer() {
        ttsJob?.cancel()
        ttsJob = null
        ttsReady = false
        tts?.let { engine ->
            runCatching {
                engine.stop()
                engine.shutdown()
            }
        }
        tts = null
    }

    private fun buildTimePhrase(now: LocalTime, use24Hour: Boolean): String {
        val minuteText = when {
            now.minute == 0 -> "o'clock"
            now.minute < 10 -> "oh ${now.minute}"
            else -> "${now.minute}"
        }
        return if (use24Hour) {
            "The time is ${now.hour} $minuteText"
        } else {
            val hour12 = when {
                now.hour == 0 -> 12
                now.hour > 12 -> now.hour - 12
                else -> now.hour
            }
            val period = if (now.hour < 12) "AM" else "PM"
            "The time is $hour12 $minuteText $period"
        }
    }

    private fun startVibration() {
        val vibrator = getSystemService(VibratorManager::class.java).defaultVibrator
        if (!vibrator.hasVibrator()) return
        val effect = VibrationEffect.createWaveform(longArrayOf(0, 600, 400), 0)
        val attributes = VibrationAttributes.Builder()
            .setUsage(VibrationAttributes.USAGE_ALARM)
            .build()
        vibrator.vibrate(effect, attributes)
    }

    private fun stopVibration() {
        val vibrator = getSystemService(VibratorManager::class.java).defaultVibrator
        vibrator.cancel()
    }

    private fun launchAlarmActivity(alarmId: Long) {
        val activityIntent = Intent(this, AlarmActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_NO_USER_ACTION or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(AlarmReceiver.EXTRA_ALARM_ID, alarmId)
        }
        startActivity(activityIntent)
    }

    private fun buildNotification(
        alarmLabel: String,
        alarmId: Long,
        channelId: String = CHANNEL_ID
    ): Notification {
        val activityIntent = Intent(this, AlarmActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(AlarmReceiver.EXTRA_ALARM_ID, alarmId)
        }
        val fullScreenPendingIntent = PendingIntent.getActivity(
            this,
            alarmId.toInt(),
            activityIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return Notification.Builder(this, channelId)
            .setSmallIcon(R.drawable.ic_alarm)
            .setContentTitle(getString(R.string.app_name))
            .setContentText("$alarmLabel - Tap to open")
            .setCategory(Notification.CATEGORY_ALARM)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(fullScreenPendingIntent)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .build()
    }

    private fun buildSnoozeNotification(
        alarmLabel: String,
        snoozeUntilMillis: Long,
        snoozeCount: Int,
        maxSnoozeCount: Int,
        use24Hour: Boolean
    ): Notification {
        val openAppIntent = Intent(this, com.foss.clock.MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(com.foss.clock.MainActivity.EXTRA_INITIAL_TAB, 0)
        }
        val contentPendingIntent = PendingIntent.getActivity(
            this,
            SNOOZE_NOTIFICATION_REQ_CODE,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val nextTime = Instant.ofEpochMilli(snoozeUntilMillis)
            .atZone(ZoneId.systemDefault())
            .toLocalTime()
        val formatter = DateTimeFormatter.ofPattern(if (use24Hour) "HH:mm" else "hh:mm a")
        val countSuffix = if (maxSnoozeCount > 0) " ($snoozeCount/$maxSnoozeCount)" else ""

        return Notification.Builder(this, CHANNEL_ID_SNOOZE)
            .setSmallIcon(R.drawable.ic_alarm)
            .setContentTitle("Snoozed$countSuffix - $alarmLabel")
            .setContentText("Next alarm at ${nextTime.format(formatter)}")
            .setCategory(Notification.CATEGORY_ALARM)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
            .setOngoing(true)
            .setAutoCancel(false)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setWhen(snoozeUntilMillis)
            .setShowWhen(true)
            .setContentIntent(contentPendingIntent)
            .build()
    }

    private fun ensureChannel() {
        val notificationManager = getSystemService(NotificationManager::class.java)
        if (notificationManager.getNotificationChannel(CHANNEL_ID) == null) {
            val bypassChannel = NotificationChannel(
                CHANNEL_ID,
                "Alarm Ringing",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Full-screen alarm alerts"
                setSound(null, null)
                enableVibration(false)
                setBypassDnd(true)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            notificationManager.createNotificationChannel(bypassChannel)
        }
        if (notificationManager.getNotificationChannel(CHANNEL_ID_RESPECT_DND) == null) {
            val respectDndChannel = NotificationChannel(
                CHANNEL_ID_RESPECT_DND,
                "Alarm Ringing (Respect DND)",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Full-screen alarm alerts that respect Do Not Disturb"
                setSound(null, null)
                enableVibration(false)
                setBypassDnd(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            notificationManager.createNotificationChannel(respectDndChannel)
        }
        if (notificationManager.getNotificationChannel(CHANNEL_ID_SNOOZE) == null) {
            val snoozeChannel = NotificationChannel(
                CHANNEL_ID_SNOOZE,
                "Alarm Snoozed",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Ongoing countdown while an alarm is snoozed"
                setSound(null, null)
                enableVibration(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            notificationManager.createNotificationChannel(snoozeChannel)
        }
    }

    private fun acquireWakeLock() {
        if (wakeLock?.isHeld == true) return
        val powerManager = getSystemService(PowerManager::class.java)
        wakeLock = powerManager.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "Falarmy:AlarmService"
        ).apply {
            acquire(10 * 60_000L)
        }
    }

    private fun releaseWakeLock() {
        wakeLock?.let { wl ->
            if (wl.isHeld) wl.release()
        }
        wakeLock = null
    }

    private fun registerScreenReceiver() {
        if (screenReceiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        registerReceiver(screenReceiver, filter, RECEIVER_NOT_EXPORTED)
        screenReceiverRegistered = true
    }

    private fun unregisterScreenReceiver() {
        if (!screenReceiverRegistered) return
        runCatching { unregisterReceiver(screenReceiver) }
        screenReceiverRegistered = false
    }

    private fun stopRingingComponents() {
        unregisterScreenReceiver()
        stopAudio()
        stopVibration()
        shouldVibrateForCurrentAlarm = false
        restoreSystemVolume()
        releaseWakeLock()
        _ringingState.value = RingingState()
        PowerMenuGuardController.disableAfterRinging(this)
    }

    private fun stopAlarmAndSelf() {
        stopSnoozeOverlayAndTicker()
        _snoozeState.value = null
        stopRingingComponents()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        stopSnoozeOverlayAndTicker()
        stopRingingComponents()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun formatTime(hour: Int, minute: Int): String =
        String.format("%02d:%02d", hour, minute)

    companion object {
        const val CHANNEL_ID = "alarm_ringing"
        const val CHANNEL_ID_RESPECT_DND = "alarm_ringing_dnd_aware"
        const val CHANNEL_ID_SNOOZE = "alarm_snoozed"
        const val NOTIFICATION_ID = 1001
        private const val SNOOZE_NOTIFICATION_REQ_CODE = 1002

        const val ACTION_START_ALARM = "com.foss.clock.ACTION_START_ALARM"
        const val ACTION_DISMISS_ALARM = "com.foss.clock.ACTION_DISMISS_ALARM"
        const val ACTION_SNOOZE_ALARM = "com.foss.clock.ACTION_SNOOZE_ALARM"
        const val ACTION_RESUME_SNOOZE = "com.foss.clock.ACTION_RESUME_SNOOZE"
        const val ACTION_ADVANCE_MISSION = "com.foss.clock.ACTION_ADVANCE_MISSION"
        const val ACTION_MISSION_INTERACTION = "com.foss.clock.ACTION_MISSION_INTERACTION"
        const val ACTION_TOGGLE_MISSION_MUTE = "com.foss.clock.ACTION_TOGGLE_MISSION_MUTE"
        const val ACTION_BRING_TO_FRONT = "com.foss.clock.ACTION_BRING_TO_FRONT"

        private val _ringingState = MutableStateFlow(RingingState())
        val ringingState: StateFlow<RingingState> = _ringingState.asStateFlow()

        private val _snoozeState = MutableStateFlow<SnoozedAlarmUiState?>(null)
        val snoozeState: StateFlow<SnoozedAlarmUiState?> = _snoozeState.asStateFlow()

        fun sendAction(context: Context, action: String) {
            val intent = Intent(context, AlarmForegroundService::class.java).apply {
                this.action = action
            }
            context.startService(intent)
        }
    }
}

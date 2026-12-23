package com.foss.clock.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.os.SystemClock
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.VibratorManager
import com.foss.clock.MainActivity
import com.foss.clock.R
import com.foss.clock.app.ClockApplication
import com.foss.clock.data.db.ActiveTimerEntity
import com.foss.clock.domain.timer.TimerEngine
import com.foss.clock.ui.ringing.AlarmActivity
import com.foss.clock.ui.timer.MiniTimerOverlay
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

data class TimerExpiredState(
    val isExpired: Boolean = false,
    val timerId: Long = -1L,
    val label: String = "",
    val totalDurationMillis: Long = 0L,
    val expiredAtElapsedRealtime: Long = 0L
)

/**
 * Foreground service driving active countdowns on monotonic elapsedRealtime(),
 * handling timer completion + overrun sound/vibration, and launching AlarmActivity
 * in Timer Mode.
 */
class TimerForegroundService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var tickerJob: Job? = null
    private var mediaPlayer: MediaPlayer? = null
    private val audioFocusController by lazy { AlarmAudioFocusController(this) }
    private var wakeLock: PowerManager.WakeLock? = null
    private var miniOverlayDismissedByUser: Boolean = false

    private val miniTimerOverlay by lazy {
        MiniTimerOverlay(
            context = this,
            onTogglePauseResume = { timerId, isRunning ->
                if (isRunning) pauseTimer(timerId) else resumeTimer(timerId)
            },
            onClose = {
                miniOverlayDismissedByUser = true
            }
        )
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        ensureChannels()
        startForeground(
            NOTIFICATION_ID,
            buildOngoingNotification(
                timer = null,
                remainingMillis = 0L,
                title = "Timer running",
                body = null
            ),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
        )

        when (intent?.action) {
            ACTION_START_TIMER -> {
                val durationMillis = intent.getLongExtra(EXTRA_DURATION_MILLIS, 0L)
                val label = intent.getStringExtra(EXTRA_LABEL) ?: ""
                if (durationMillis > 0L) {
                    startNewTimer(durationMillis, label)
                }
            }
            ACTION_PAUSE_TIMER -> {
                val id = intent.getLongExtra(TimerReceiver.EXTRA_TIMER_ID, -1L)
                if (id != -1L) pauseTimer(id)
            }
            ACTION_RESUME_TIMER -> {
                val id = intent.getLongExtra(TimerReceiver.EXTRA_TIMER_ID, -1L)
                if (id != -1L) resumeTimer(id)
            }
            ACTION_ADD_ONE_MINUTE -> {
                val id = intent.getLongExtra(TimerReceiver.EXTRA_TIMER_ID, -1L)
                if (id != -1L) addOneMinute(id)
            }
            ACTION_RENAME_TIMER -> {
                val id = intent.getLongExtra(TimerReceiver.EXTRA_TIMER_ID, -1L)
                val label = intent.getStringExtra(EXTRA_LABEL) ?: ""
                if (id != -1L) renameTimer(id, label)
            }
            ACTION_DELETE_TIMER -> {
                val id = intent.getLongExtra(TimerReceiver.EXTRA_TIMER_ID, -1L)
                if (id != -1L) deleteTimer(id)
            }
            ACTION_TIMER_EXPIRED -> {
                val id = intent.getLongExtra(TimerReceiver.EXTRA_TIMER_ID, -1L)
                if (id != -1L) handleTimerExpired(id)
            }
            ACTION_DISMISS_EXPIRED -> dismissExpiredTimer()
            ACTION_RESTART_EXPIRED -> restartExpiredTimer()
        }

        ensureTickerRunning()
        return START_STICKY
    }

    private fun startNewTimer(durationMillis: Long, label: String) {
        miniOverlayDismissedByUser = false
        serviceScope.launch {
            val timerDao = (application as ClockApplication).container.database.timerDao()
            val endElapsed = SystemClock.elapsedRealtime() + durationMillis
            val entity = ActiveTimerEntity(
                label = label,
                totalDurationMillis = durationMillis,
                remainingMillis = durationMillis,
                endElapsedRealtime = endElapsed,
                isRunning = true
            )
            val id = timerDao.upsertActiveTimer(entity)
            TimerEngine.scheduleExactWakeup(this@TimerForegroundService, id, endElapsed)
        }
    }

    private fun pauseTimer(timerId: Long) {
        serviceScope.launch {
            val timerDao = (application as ClockApplication).container.database.timerDao()
            val timer = timerDao.getActiveTimer(timerId) ?: return@launch
            if (!timer.isRunning) return@launch
            val remaining = TimerEngine.computeRemainingMillis(timer, SystemClock.elapsedRealtime())
            TimerEngine.cancelExactWakeup(this@TimerForegroundService, timerId)
            timerDao.upsertActiveTimer(
                timer.copy(
                    remainingMillis = remaining,
                    endElapsedRealtime = null,
                    isRunning = false
                )
            )
        }
    }

    private fun resumeTimer(timerId: Long) {
        serviceScope.launch {
            val timerDao = (application as ClockApplication).container.database.timerDao()
            val timer = timerDao.getActiveTimer(timerId) ?: return@launch
            if (timer.isRunning) return@launch
            val endElapsed = SystemClock.elapsedRealtime() + timer.remainingMillis.coerceAtLeast(1000L)
            TimerEngine.scheduleExactWakeup(this@TimerForegroundService, timerId, endElapsed)
            timerDao.upsertActiveTimer(
                timer.copy(
                    endElapsedRealtime = endElapsed,
                    isRunning = true
                )
            )
        }
    }

    private fun addOneMinute(timerId: Long) {
        serviceScope.launch {
            val timerDao = (application as ClockApplication).container.database.timerDao()
            val timer = timerDao.getActiveTimer(timerId) ?: return@launch
            val added = 60_000L
            if (timer.isRunning) {
                val nowElapsed = SystemClock.elapsedRealtime()
                val newEnd = (timer.endElapsedRealtime ?: nowElapsed) + added
                val newRem = (newEnd - nowElapsed).coerceAtLeast(0L)
                TimerEngine.scheduleExactWakeup(this@TimerForegroundService, timerId, newEnd)
                timerDao.upsertActiveTimer(
                    timer.copy(
                        totalDurationMillis = timer.totalDurationMillis + added,
                        remainingMillis = newRem,
                        endElapsedRealtime = newEnd
                    )
                )
            } else {
                timerDao.upsertActiveTimer(
                    timer.copy(
                        totalDurationMillis = timer.totalDurationMillis + added,
                        remainingMillis = timer.remainingMillis + added
                    )
                )
            }
        }
    }

    private fun renameTimer(timerId: Long, label: String) {
        serviceScope.launch {
            val timerDao = (application as ClockApplication).container.database.timerDao()
            val timer = timerDao.getActiveTimer(timerId) ?: return@launch
            timerDao.upsertActiveTimer(timer.copy(label = label))
        }
    }

    private fun deleteTimer(timerId: Long) {
        serviceScope.launch {
            TimerEngine.cancelExactWakeup(this@TimerForegroundService, timerId)
            val timerDao = (application as ClockApplication).container.database.timerDao()
            timerDao.deleteActiveTimerById(timerId)
            val remaining = timerDao.getAllActiveTimers()
            if (remaining.isEmpty() && !_expiredState.value.isExpired) {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
    }

    private fun handleTimerExpired(timerId: Long) {
        serviceScope.launch {
            val timerDao = (application as ClockApplication).container.database.timerDao()
            val timer = timerDao.getActiveTimer(timerId)
            timerDao.deleteActiveTimerById(timerId)

            _expiredState.value = TimerExpiredState(
                isExpired = true,
                timerId = timerId,
                label = timer?.label?.ifBlank { "Timer" } ?: "Timer",
                totalDurationMillis = timer?.totalDurationMillis ?: 0L,
                expiredAtElapsedRealtime = SystemClock.elapsedRealtime()
            )

            acquireWakeLock()
            startExpiredAudio()
            startExpiredVibration()

            val activityIntent = Intent(this@TimerForegroundService, AlarmActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_NO_USER_ACTION or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(EXTRA_TIMER_MODE, true)
            }
            startActivity(activityIntent)
        }
    }

    private fun dismissExpiredTimer() {
        stopExpiredAlert()
        _expiredState.value = TimerExpiredState()
        serviceScope.launch {
            val remaining = (application as ClockApplication).container.database.timerDao().getAllActiveTimers()
            if (remaining.isEmpty()) {
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
        }
    }

    private fun restartExpiredTimer() {
        val expired = _expiredState.value
        stopExpiredAlert()
        _expiredState.value = TimerExpiredState()
        if (expired.totalDurationMillis > 0L) {
            startNewTimer(expired.totalDurationMillis, expired.label)
        } else {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    private fun ensureTickerRunning() {
        if (tickerJob?.isActive == true) return
        tickerJob = serviceScope.launch {
            val container = (application as ClockApplication).container
            val timerDao = container.database.timerDao()
            val nm = getSystemService(NotificationManager::class.java)
            while (isActive) {
                val timers = timerDao.getAllActiveTimers()
                if (timers.isEmpty() && !_expiredState.value.isExpired) {
                    miniTimerOverlay.dismiss()
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                    break
                }

                val nowElapsed = SystemClock.elapsedRealtime()
                val primary = timers.firstOrNull { it.isRunning } ?: timers.firstOrNull()
                if (primary != null) {
                    val rem = TimerEngine.computeRemainingMillis(primary, nowElapsed)
                    if (primary.isRunning && rem == 0L) {
                        TimerEngine.cancelExactWakeup(this@TimerForegroundService, primary.id)
                        miniTimerOverlay.dismiss()
                        handleTimerExpired(primary.id)
                    } else {
                        val title = primary.label.ifBlank { "Timer" }
                        val text = if (primary.isRunning) {
                            TimerEngine.formatDuration(rem)
                        } else {
                            "${TimerEngine.formatDuration(rem)} (Paused)"
                        }
                        nm.notify(
                            NOTIFICATION_ID,
                            buildOngoingNotification(primary, rem, title, text)
                        )

                        val showMini = container.userPreferences.showMiniTimer.first()
                        if (showMini && !isAppInForeground && !miniOverlayDismissedByUser) {
                            miniTimerOverlay.showOrUpdate(
                                timerId = primary.id,
                                remainingMillis = rem,
                                totalDurationMillis = primary.totalDurationMillis,
                                isRunning = primary.isRunning
                            )
                        } else {
                            miniTimerOverlay.dismiss()
                        }
                    }
                } else {
                    miniTimerOverlay.dismiss()
                    val expired = _expiredState.value
                    if (expired.isExpired) {
                        val overrun = (nowElapsed - expired.expiredAtElapsedRealtime).coerceAtLeast(0L)
                        val title = expired.label.ifBlank { "Timer" }
                        val text = "Time's up  ${TimerEngine.formatOverrun(overrun)}"
                        nm.notify(
                            NOTIFICATION_ID,
                            buildOngoingNotification(
                                timer = null,
                                remainingMillis = 0L,
                                title = title,
                                body = text
                            )
                        )
                    }
                }
                delay(500L)
            }
        }
    }

    private fun startExpiredAudio() {
        stopExpiredAudio()
        val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        audioFocusController.requestFocus(attrs)

        val player = MediaPlayer().apply {
            setAudioAttributes(attrs)
            isLooping = true
            setVolume(1.0f, 1.0f)
        }
        val ok = runCatching {
            player.setDataSource(this, uri)
            player.prepare()
            player.start()
            mediaPlayer = player
        }.isSuccess
        if (!ok) {
            player.release()
            audioFocusController.abandonFocus()
        }
    }

    private fun stopExpiredAudio() {
        mediaPlayer?.let { p ->
            runCatching { if (p.isPlaying) p.stop() }
            p.release()
        }
        mediaPlayer = null
        audioFocusController.abandonFocus()
    }

    private fun startExpiredVibration() {
        val vibrator = getSystemService(VibratorManager::class.java).defaultVibrator
        if (!vibrator.hasVibrator()) return
        val effect = VibrationEffect.createWaveform(longArrayOf(0, 500, 350), 0)
        val attrs = VibrationAttributes.Builder().setUsage(VibrationAttributes.USAGE_ALARM).build()
        vibrator.vibrate(effect, attrs)
    }

    private fun stopExpiredVibration() {
        getSystemService(VibratorManager::class.java).defaultVibrator.cancel()
    }

    private fun stopExpiredAlert() {
        stopExpiredAudio()
        stopExpiredVibration()
        wakeLock?.let { if (it.isHeld) it.release() }
        wakeLock = null
    }

    private fun acquireWakeLock() {
        if (wakeLock?.isHeld == true) return
        val pm = getSystemService(PowerManager::class.java)
        wakeLock = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "Falarmy:TimerExpired").apply {
            acquire(5 * 60_000L)
        }
    }

    private fun buildOngoingNotification(
        timer: ActiveTimerEntity?,
        remainingMillis: Long,
        title: String,
        body: String?
    ): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(MainActivity.EXTRA_INITIAL_TAB, 1)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_alarm)
            .setContentTitle(title)
            .setContentText(body ?: "")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openAppIntent)

        if (timer != null) {
            val toggleAction = if (timer.isRunning) ACTION_PAUSE_TIMER else ACTION_RESUME_TIMER
            val toggleLabel = if (timer.isRunning) "Pause" else "Resume"
            val togglePi = PendingIntent.getService(
                this,
                1,
                Intent(this, TimerForegroundService::class.java).apply {
                    action = toggleAction
                    putExtra(TimerReceiver.EXTRA_TIMER_ID, timer.id)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val deletePi = PendingIntent.getService(
                this,
                2,
                Intent(this, TimerForegroundService::class.java).apply {
                    action = ACTION_DELETE_TIMER
                    putExtra(TimerReceiver.EXTRA_TIMER_ID, timer.id)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            builder.addAction(Notification.Action.Builder(null, toggleLabel, togglePi).build())
            builder.addAction(Notification.Action.Builder(null, "Delete", deletePi).build())

            // Android 16 (API 36) Live Update Notification.ProgressStyle
            if (Build.VERSION.SDK_INT >= 36 && timer.totalDurationMillis > 0L) {
                val max = timer.totalDurationMillis.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
                val elapsed = (timer.totalDurationMillis - remainingMillis).coerceIn(0L, max.toLong()).toInt()
                val progressStyle = Notification.ProgressStyle()
                    .addProgressSegment(Notification.ProgressStyle.Segment(max))
                    .setProgress(elapsed)
                    .setStyledByProgress(true)
                builder.setStyle(progressStyle)
            }
        }

        val notification = builder.build()
        if (Build.VERSION.SDK_INT >= 36 && timer != null) {
            notification.flags = notification.flags or Notification.FLAG_PROMOTED_ONGOING
        }
        return notification
    }

    private fun ensureChannels() {
        val nm = getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(CHANNEL_ID) == null) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Active Timers",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Ongoing countdown timer status"
                setSound(null, null)
                enableVibration(false)
            }
            nm.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        tickerJob?.cancel()
        miniTimerOverlay.dismiss()
        stopExpiredAlert()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_ID = "timer_ongoing"
        const val NOTIFICATION_ID = 2001

        const val ACTION_START_TIMER = "com.foss.clock.ACTION_START_TIMER"
        const val ACTION_PAUSE_TIMER = "com.foss.clock.ACTION_PAUSE_TIMER"
        const val ACTION_RESUME_TIMER = "com.foss.clock.ACTION_RESUME_TIMER"
        const val ACTION_ADD_ONE_MINUTE = "com.foss.clock.ACTION_ADD_ONE_MINUTE"
        const val ACTION_RENAME_TIMER = "com.foss.clock.ACTION_RENAME_TIMER"
        const val ACTION_DELETE_TIMER = "com.foss.clock.ACTION_DELETE_TIMER"
        const val ACTION_TIMER_EXPIRED = "com.foss.clock.ACTION_SERVICE_TIMER_EXPIRED"
        const val ACTION_DISMISS_EXPIRED = "com.foss.clock.ACTION_DISMISS_EXPIRED"
        const val ACTION_RESTART_EXPIRED = "com.foss.clock.ACTION_RESTART_EXPIRED"

        const val EXTRA_DURATION_MILLIS = "extra_duration_millis"
        const val EXTRA_LABEL = "extra_label"
        const val EXTRA_TIMER_MODE = "extra_timer_mode"

        @Volatile
        var isAppInForeground: Boolean = false

        private val _expiredState = MutableStateFlow(TimerExpiredState())
        val expiredState: StateFlow<TimerExpiredState> = _expiredState.asStateFlow()

        fun startTimer(context: Context, durationMillis: Long, label: String = "") {
            val intent = Intent(context, TimerForegroundService::class.java).apply {
                action = ACTION_START_TIMER
                putExtra(EXTRA_DURATION_MILLIS, durationMillis)
                putExtra(EXTRA_LABEL, label)
            }
            context.startForegroundService(intent)
        }

        fun sendTimerAction(context: Context, action: String, timerId: Long = -1L, label: String? = null) {
            val intent = Intent(context, TimerForegroundService::class.java).apply {
                this.action = action
                if (timerId != -1L) putExtra(TimerReceiver.EXTRA_TIMER_ID, timerId)
                if (label != null) putExtra(EXTRA_LABEL, label)
            }
            context.startService(intent)
        }
    }
}

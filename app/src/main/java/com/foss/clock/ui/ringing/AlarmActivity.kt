package com.foss.clock.ui.ringing

import android.graphics.Bitmap
import android.os.Bundle
import android.os.SystemClock
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.foss.clock.app.ClockApplication
import com.foss.clock.data.media.CustomMediaStore
import com.foss.clock.domain.alarm.MissionAudioMode
import com.foss.clock.domain.mission.MissionConfig
import com.foss.clock.domain.timer.TimerEngine
import com.foss.clock.service.AlarmForegroundService
import com.foss.clock.service.RingingState
import com.foss.clock.service.TimerExpiredState
import com.foss.clock.service.TimerForegroundService
import com.foss.clock.ui.theme.AccentPreset
import com.foss.clock.ui.theme.FalarmyTheme
import com.foss.clock.ui.theme.PixelHaptics
import com.foss.clock.ui.theme.ThemeMode
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Full-screen lock-screen activity for ringing alarms and active missions.
 * Intercepts hardware volume keys so alarms cannot be silenced accidentally.
 */
class AlarmActivity : ComponentActivity() {

    private var lastTouchInteractionSentAt: Long = 0L

    override fun dispatchTouchEvent(ev: MotionEvent?): Boolean {
        if (ev != null && (ev.actionMasked == MotionEvent.ACTION_DOWN || ev.actionMasked == MotionEvent.ACTION_MOVE)) {
            val ringing = AlarmForegroundService.ringingState.value
            if (ringing.isRinging && ringing.missionAudio.lowerVolumeEnabled) {
                notifyTouchInteraction(ringing.missionAudio.mode)
            }
        }
        return super.dispatchTouchEvent(ev)
    }

    private fun notifyTouchInteraction(currentMode: MissionAudioMode) {
        val now = SystemClock.elapsedRealtime()
        val mustSendImmediately = currentMode != MissionAudioMode.FOCUS_DUCKED
        if (mustSendImmediately || now - lastTouchInteractionSentAt >= 400L) {
            lastTouchInteractionSentAt = now
            AlarmForegroundService.sendAction(
                this,
                AlarmForegroundService.ACTION_MISSION_INTERACTION
            )
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.BLACK),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.BLACK)
        )

        val haptics = (application as ClockApplication).container.haptics

        setContent {
            val prefs = (application as ClockApplication).container.userPreferences
            val accentName by prefs.accentColorName.collectAsStateWithLifecycle(initialValue = "LILAC")
            val themeModeName by prefs.themeModeName.collectAsStateWithLifecycle(initialValue = "SYSTEM")
            val themeMode = ThemeMode.fromName(themeModeName)
            val isDark = when (themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
            }
            LaunchedEffect(isDark) {
                enableEdgeToEdge(
                    statusBarStyle = if (isDark) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        )
                    },
                    navigationBarStyle = if (isDark) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        )
                    }
                )
            }
            val use24Hour by prefs.use24HourFormat.collectAsStateWithLifecycle(initialValue = false)

            val ringingState by AlarmForegroundService.ringingState.collectAsStateWithLifecycle()
            val timerExpiredState by TimerForegroundService.expiredState.collectAsStateWithLifecycle()

            // Block system Back button/gesture while an alarm or mission is active
            BackHandler(enabled = ringingState.isRinging) {}

            var sawActive by remember { mutableStateOf(false) }
            val isAnyActive = ringingState.isRinging || timerExpiredState.isExpired
            LaunchedEffect(isAnyActive) {
                if (isAnyActive) {
                    sawActive = true
                } else if (sawActive) {
                    finish()
                }
            }

            FalarmyTheme(
                themeMode = themeMode,
                accentPreset = AccentPreset.fromName(accentName)
            ) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    if (ringingState.isRinging) {
                        var lastInteractionSentAt by remember { mutableLongStateOf(0L) }
                        AlarmRingingRoot(
                            state = ringingState,
                            use24Hour = use24Hour,
                            haptics = haptics,
                            onSnooze = {
                                haptics.buttonClick()
                                AlarmForegroundService.sendAction(
                                    this@AlarmActivity,
                                    AlarmForegroundService.ACTION_SNOOZE_ALARM
                                )
                            },
                            onDismiss = {
                                haptics.missionComplete()
                                AlarmForegroundService.sendAction(
                                    this@AlarmActivity,
                                    AlarmForegroundService.ACTION_DISMISS_ALARM
                                )
                            },
                            onInteraction = {
                                val now = SystemClock.elapsedRealtime()
                                val audio = ringingState.missionAudio
                                val mustSendImmediately = !audio.inMission ||
                                    audio.mode != MissionAudioMode.FOCUS_DUCKED
                                if (mustSendImmediately || now - lastInteractionSentAt >= 400L) {
                                    lastInteractionSentAt = now
                                    AlarmForegroundService.sendAction(
                                        this@AlarmActivity,
                                        AlarmForegroundService.ACTION_MISSION_INTERACTION
                                    )
                                }
                            },
                            onToggleMute = {
                                haptics.buttonClick()
                                AlarmForegroundService.sendAction(
                                    this@AlarmActivity,
                                    AlarmForegroundService.ACTION_TOGGLE_MISSION_MUTE
                                )
                            },
                            onMissionComplete = {
                                AlarmForegroundService.sendAction(
                                    this@AlarmActivity,
                                    AlarmForegroundService.ACTION_ADVANCE_MISSION
                                )
                            }
                        )
                    } else if (timerExpiredState.isExpired) {
                        TimerExpiredScreen(
                            state = timerExpiredState,
                            onDismiss = {
                                haptics.missionComplete()
                                TimerForegroundService.sendTimerAction(
                                    this@AlarmActivity,
                                    TimerForegroundService.ACTION_DISMISS_EXPIRED
                                )
                            },
                            onRestart = {
                                haptics.buttonClick()
                                TimerForegroundService.sendTimerAction(
                                    this@AlarmActivity,
                                    TimerForegroundService.ACTION_RESTART_EXPIRED
                                )
                            }
                        )
                    } else {
                        LaunchedEffect(Unit) {
                            delay(2_000L)
                            if (!AlarmForegroundService.ringingState.value.isRinging &&
                                !TimerForegroundService.expiredState.value.isExpired
                            ) {
                                finish()
                            }
                        }
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            TextButton(onClick = { finish() }) {
                                Text("Close", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (AlarmForegroundService.ringingState.value.isRinging) {
            AlarmForegroundService.sendAction(
                this,
                AlarmForegroundService.ACTION_BRING_TO_FRONT
            )
        }
    }

    override fun onDestroy() {
        if (AlarmForegroundService.ringingState.value.isRinging && !isChangingConfigurations) {
            AlarmForegroundService.sendAction(
                this,
                AlarmForegroundService.ACTION_BRING_TO_FRONT
            )
        }
        super.onDestroy()
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (isVolumeKey(keyCode) && AlarmForegroundService.ringingState.value.isRinging) {
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
        if (isVolumeKey(keyCode) && AlarmForegroundService.ringingState.value.isRinging) {
            return true
        }
        return super.onKeyUp(keyCode, event)
    }

    private fun isVolumeKey(keyCode: Int): Boolean =
        keyCode == KeyEvent.KEYCODE_VOLUME_DOWN ||
            keyCode == KeyEvent.KEYCODE_VOLUME_UP ||
            keyCode == KeyEvent.KEYCODE_VOLUME_MUTE
}

@Composable
private fun TimerExpiredScreen(
    state: TimerExpiredState,
    onDismiss: () -> Unit,
    onRestart: () -> Unit
) {
    var overrunMillis by remember(state.expiredAtElapsedRealtime) { mutableStateOf(0L) }
    LaunchedEffect(state.expiredAtElapsedRealtime) {
        while (true) {
            overrunMillis = (SystemClock.elapsedRealtime() - state.expiredAtElapsedRealtime)
                .coerceAtLeast(0L)
            delay(250L)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Spacer(modifier = Modifier.height(24.dp))

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = state.label.ifBlank { "Timer" },
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = TimerEngine.formatDuration(0L),
                style = TextStyle(
                    fontSize = 68.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontFeatureSettings = "tnum"
                )
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = TimerEngine.formatOverrun(overrunMillis),
                style = TextStyle(
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.primary,
                    fontFeatureSettings = "tnum"
                )
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Time's up",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Button(
                onClick = onRestart,
                modifier = Modifier
                    .weight(1f)
                    .height(60.dp),
                shape = RoundedCornerShape(30.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurface
                )
            ) {
                Text("Restart", style = MaterialTheme.typography.titleMedium)
            }

            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .weight(1f)
                    .height(60.dp),
                shape = RoundedCornerShape(30.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text(
                    text = "Dismiss",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun AlarmRingingRoot(
    state: RingingState,
    use24Hour: Boolean,
    haptics: PixelHaptics,
    onSnooze: () -> Unit,
    onDismiss: () -> Unit,
    onInteraction: () -> Unit,
    onToggleMute: () -> Unit,
    onMissionComplete: () -> Unit
) {
    val hasMissions = state.missions.isNotEmpty()
    var inMissionFlow by rememberSaveable(state.alarm?.id) {
        mutableStateOf(state.activeMissionIndex > 0)
    }
    var showEscapeHatch by rememberSaveable { mutableStateOf(false) }

    if (!hasMissions || !inMissionFlow) {
        AlarmRingingIdleView(
            state = state,
            use24Hour = use24Hour,
            hasMissions = hasMissions,
            onSnooze = onSnooze,
            onPrimaryAction = {
                if (hasMissions) {
                    haptics.buttonClick()
                    if (state.missionAudio.lowerVolumeEnabled) {
                        onInteraction()
                    }
                    inMissionFlow = true
                } else {
                    onDismiss()
                }
            }
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .padding(horizontal = 20.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (showEscapeHatch) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MissionMutePill(
                    state = state.missionAudio,
                    onToggleMute = onToggleMute
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            MissionAudioStatusBanner(state = state.missionAudio)
            Spacer(modifier = Modifier.height(8.dp))
            Box(modifier = Modifier.weight(1f)) {
                EscapeHatchScreen(
                    haptics = haptics,
                    onInteraction = onInteraction,
                    onBack = { showEscapeHatch = false },
                    onEscapeSuccess = onDismiss
                )
            }
            return
        }

        val currentIndex = state.activeMissionIndex.coerceIn(0, (state.missions.size - 1).coerceAtLeast(0))
        val currentMission = state.missions.getOrNull(currentIndex)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Mission ${currentIndex + 1} of ${state.missions.size}",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
            MissionMutePill(
                state = state.missionAudio,
                onToggleMute = onToggleMute
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        MissionAudioStatusBanner(state = state.missionAudio)

        Spacer(modifier = Modifier.height(10.dp))

        Box(modifier = Modifier.weight(1f)) {
            key(currentIndex) {
                when (currentMission) {
                    is MissionConfig.Math -> MathMissionScreen(
                        config = currentMission,
                        haptics = haptics,
                        onInteraction = onInteraction,
                        onMissionComplete = onMissionComplete
                    )
                    is MissionConfig.StepCount -> StepMissionScreen(
                        config = currentMission,
                        haptics = haptics,
                        onInteraction = onInteraction,
                        onMissionComplete = onMissionComplete
                    )
                    is MissionConfig.Nfc -> NfcMissionScreen(
                        config = currentMission,
                        haptics = haptics,
                        onInteraction = onInteraction,
                        onMissionComplete = onMissionComplete
                    )
                    null -> Unit
                }
            }
        }

        TextButton(onClick = { showEscapeHatch = true }) {
            Text(
                text = "Can't complete mission?",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
internal fun AlarmRingingIdleView(
    state: RingingState,
    use24Hour: Boolean,
    hasMissions: Boolean,
    onSnooze: () -> Unit,
    onPrimaryAction: () -> Unit,
    displayTimeOverride: LocalTime? = null
) {
    var currentTime by remember { mutableStateOf(displayTimeOverride ?: LocalTime.now()) }
    LaunchedEffect(displayTimeOverride) {
        if (displayTimeOverride != null) {
            currentTime = displayTimeOverride
        } else {
            while (true) {
                currentTime = LocalTime.now()
                delay(1_000L)
            }
        }
    }

    val timeFormatter = remember(use24Hour) {
        DateTimeFormatter.ofPattern(if (use24Hour) "HH:mm" else "hh:mm a")
    }
    val alarm = state.alarm
    val canSnooze = alarm != null && state.snoozeCount < alarm.maxSnoozeCount
    val customMessage = alarm?.customMessage?.trim().orEmpty()
    val coverBitmap by produceState<Bitmap?>(initialValue = null, alarm?.coverPhotoPath) {
        value = withContext(Dispatchers.IO) {
            CustomMediaStore.decodeCoverPhoto(alarm?.coverPhotoPath)
        }
    }
    val hasCover = coverBitmap != null
    val primaryTextColor = if (hasCover) Color.White else MaterialTheme.colorScheme.onBackground
    val secondaryTextColor = if (hasCover) {
        Color.White.copy(alpha = 0.88f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (coverBitmap != null) {
            Image(
                bitmap = coverBitmap!!.asImageBitmap(),
                contentDescription = "Alarm cover photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.45f),
                                Color.Black.copy(alpha = 0.35f),
                                Color.Black.copy(alpha = 0.78f)
                            )
                        )
                    )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            if (state.missionAudio.lowerVolumeEnabled || state.missionAudio.isMuted) {
                MissionAudioStatusBanner(state = state.missionAudio)
            } else {
                Spacer(modifier = Modifier.height(24.dp))
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = currentTime.format(timeFormatter),
                    style = TextStyle(
                        fontSize = 76.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryTextColor,
                        fontFeatureSettings = "tnum"
                    )
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = alarm?.label?.ifBlank { "Alarm" } ?: "Alarm",
                    style = MaterialTheme.typography.headlineSmall,
                    color = secondaryTextColor
                )
                if (customMessage.isNotBlank()) {
                    Spacer(modifier = Modifier.height(18.dp))
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (hasCover) {
                            Color.Black.copy(alpha = 0.45f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer
                        }
                    ) {
                        Text(
                            text = customMessage,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (hasCover) Color.White else MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (canSnooze) {
                    Button(
                        onClick = onSnooze,
                        modifier = Modifier
                            .weight(1f)
                            .height(60.dp),
                        shape = RoundedCornerShape(30.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (hasCover) {
                                Color.White.copy(alpha = 0.22f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            contentColor = if (hasCover) Color.White else MaterialTheme.colorScheme.onSurface
                        )
                    ) {
                        Text(
                            text = "Snooze ${alarm!!.snoozeMinutes}m",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }

                Button(
                    onClick = onPrimaryAction,
                    modifier = Modifier
                        .weight(1f)
                        .height(60.dp),
                    shape = RoundedCornerShape(30.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text(
                        text = if (hasMissions) "Start Mission" else "Dismiss",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

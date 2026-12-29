package com.foss.clock.ui.alarm

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VolumeOff
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.foss.clock.app.ClockApplication
import com.foss.clock.data.db.AlarmEntity
import com.foss.clock.data.media.CustomAudioTrack
import com.foss.clock.data.media.CustomMediaStore
import com.foss.clock.domain.alarm.AlarmSoundPreviewPlayer
import com.foss.clock.domain.alarm.BundledAlarmSounds
import com.foss.clock.domain.alarm.NextAlarmCalculator
import com.foss.clock.domain.alarm.SoundPreviewState
import com.foss.clock.domain.mission.Difficulty
import com.foss.clock.domain.mission.MissionConfig
import com.foss.clock.domain.mission.MissionRunner
import com.foss.clock.service.RingingState
import com.foss.clock.ui.common.TwoDigitFieldLogic
import com.foss.clock.ui.common.rememberTwoDigitFieldState
import com.foss.clock.ui.ringing.AlarmRingingIdleView
import com.foss.clock.ui.ringing.MathMissionScreen
import com.foss.clock.ui.ringing.NfcMissionScreen
import com.foss.clock.ui.ringing.StepMissionScreen
import com.foss.clock.ui.theme.AtmosphericBackground
import com.foss.clock.ui.theme.FalarmyButtons
import com.foss.clock.ui.theme.FalarmyConfirmDialog
import com.foss.clock.ui.theme.FalarmyMotion
import com.foss.clock.ui.theme.PixelHaptics
import com.foss.clock.ui.theme.frostedGlass
import com.foss.clock.ui.theme.snappyPressScale
import java.time.LocalTime
import java.time.ZonedDateTime
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val DAY_LABELS = listOf("M", "T", "W", "T", "F", "S", "S")
private val DAY_FULL_NAMES = listOf(
    "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"
)

private enum class AlarmEditorTab(val label: String) {
    Schedule("Schedule"),
    Missions("Missions"),
    Style("Style")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AlarmEditorSheet(
    initialAlarm: AlarmEntity?,
    haptics: PixelHaptics,
    onDismiss: () -> Unit,
    onSave: (AlarmEntity) -> Unit,
    onDelete: ((AlarmEntity) -> Unit)? = null
) {
    val context = LocalContext.current
    val appContainer = (context.applicationContext as ClockApplication).container
    val prefs = appContainer.userPreferences
    val alarmDao = appContainer.database.alarmDao()
    val use24HourPref by prefs.use24HourFormat.collectAsStateWithLifecycle(initialValue = false)
    val forceSpeaker by prefs.forceSpeakerForAlarms.collectAsStateWithLifecycle(initialValue = true)
    val scope = rememberCoroutineScope()

    val soundPreviewPlayer = remember(context) { AlarmSoundPreviewPlayer(context, scope) }
    val previewState by soundPreviewPlayer.state.collectAsStateWithLifecycle()

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, soundPreviewPlayer) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                soundPreviewPlayer.stop()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            soundPreviewPlayer.stop()
        }
    }

    val startHour24 = initialAlarm?.hour ?: 7
    var use24Hour by remember { mutableStateOf(use24HourPref) }
    var isPm by remember { mutableStateOf(startHour24 >= 12) }
    var hourText by remember {
        mutableStateOf(
            if (use24HourPref) String.format("%02d", startHour24)
            else String.format("%02d", to12Hour(startHour24))
        )
    }
    var minuteText by remember {
        mutableStateOf(String.format("%02d", initialAlarm?.minute ?: 0))
    }

    LaunchedEffect(use24HourPref) {
        if (use24Hour != use24HourPref) {
            val current24 = resolveHour24(hourText, use24Hour, isPm)
            use24Hour = use24HourPref
            isPm = current24 >= 12
            hourText = if (use24HourPref) {
                String.format("%02d", current24)
            } else {
                String.format("%02d", to12Hour(current24))
            }
        }
    }
    var isRepeatMode by remember { mutableStateOf((initialAlarm?.repeatDaysBitmask ?: 0) != 0) }
    var repeatMask by remember { mutableIntStateOf(initialAlarm?.repeatDaysBitmask ?: 0) }
    var skipNext by remember { mutableStateOf(initialAlarm?.skipNextOccurrence ?: false) }

    var now by remember { mutableStateOf(ZonedDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(15_000L)
            now = ZonedDateTime.now()
        }
    }
    var label by remember { mutableStateOf(initialAlarm?.label ?: "") }
    var customMessage by remember { mutableStateOf(initialAlarm?.customMessage ?: "") }
    var coverPhotoPath by remember { mutableStateOf(initialAlarm?.coverPhotoPath) }
    var coverPhotoError by remember { mutableStateOf<String?>(null) }
    var ringtoneUri by remember { mutableStateOf(initialAlarm?.ringtoneUri) }
    var customTracks by remember { mutableStateOf<List<CustomAudioTrack>>(emptyList()) }
    var customAudioError by remember { mutableStateOf<String?>(null) }
    var customAudioPickerCallback by remember { mutableStateOf<((CustomAudioTrack) -> Unit)?>(null) }
    var volumePercent by remember { mutableIntStateOf(initialAlarm?.volumePercent ?: 85) }
    var gradualRampSeconds by remember { mutableIntStateOf(initialAlarm?.gradualRampSeconds ?: 30) }
    var vibrate by remember { mutableStateOf(initialAlarm?.vibrate ?: true) }
    var lowerVolumeOnTouch by remember { mutableStateOf(initialAlarm?.lowerVolumeOnTouch ?: false) }
    var lowerVolumeOnTouchPercent by remember { mutableIntStateOf(initialAlarm?.lowerVolumeOnTouchPercent ?: 0) }
    var snoozeMinutes by remember { mutableIntStateOf(initialAlarm?.snoozeMinutes ?: 5) }
    var maxSnoozeCount by remember { mutableIntStateOf(initialAlarm?.maxSnoozeCount ?: 0) }
    var wakeUpCheckMinutes by remember { mutableStateOf(initialAlarm?.wakeUpCheckMinutes) }
    var speakTimeIntervalSeconds by remember { mutableIntStateOf(initialAlarm?.speakTimeIntervalSeconds ?: 0) }
    var showNfcRegister by remember { mutableStateOf(false) }
    var editingNfcIndex by remember { mutableStateOf<Int?>(null) }
    var previewMission by remember { mutableStateOf<MissionConfig?>(null) }
    var showRingingPreview by remember { mutableStateOf(false) }
    var showSoundPicker by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableStateOf(AlarmEditorTab.Schedule) }
    var showDiscardDialog by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var stepPermissionDenied by remember { mutableStateOf(false) }

    val missions = remember {
        mutableStateListOf<MissionConfig>().apply {
            initialAlarm?.let { addAll(MissionRunner.parseMissions(it.missionsJson)) }
        }
    }

    val initialSnapshot = remember(initialAlarm) {
        val baseMissions = initialAlarm?.let { MissionRunner.encodeMissions(MissionRunner.parseMissions(it.missionsJson)) }
            ?: MissionRunner.encodeMissions(emptyList())
        AlarmEntity(
            id = initialAlarm?.id ?: 0L,
            hour = initialAlarm?.hour ?: 7,
            minute = initialAlarm?.minute ?: 0,
            repeatDaysBitmask = initialAlarm?.repeatDaysBitmask ?: 0,
            isEnabled = initialAlarm?.isEnabled ?: true,
            skipNextOccurrence = initialAlarm?.skipNextOccurrence ?: false,
            label = initialAlarm?.label?.trim() ?: "",
            ringtoneUri = initialAlarm?.ringtoneUri,
            volumePercent = initialAlarm?.volumePercent ?: 85,
            gradualRampSeconds = initialAlarm?.gradualRampSeconds ?: 30,
            vibrate = initialAlarm?.vibrate ?: true,
            snoozeMinutes = initialAlarm?.snoozeMinutes ?: 5,
            maxSnoozeCount = initialAlarm?.maxSnoozeCount ?: 0,
            wakeUpCheckMinutes = initialAlarm?.wakeUpCheckMinutes,
            speakTimeIntervalSeconds = initialAlarm?.speakTimeIntervalSeconds ?: 0,
            missionsJson = baseMissions,
            coverPhotoPath = initialAlarm?.coverPhotoPath,
            customMessage = initialAlarm?.customMessage?.trim() ?: "",
            lowerVolumeOnTouch = initialAlarm?.lowerVolumeOnTouch ?: false,
            lowerVolumeOnTouchPercent = initialAlarm?.lowerVolumeOnTouchPercent ?: 0
        )
    }

    val currentEffectiveMask = if (isRepeatMode) repeatMask else 0
    val currentEntityDraft = AlarmEntity(
        id = initialAlarm?.id ?: 0L,
        hour = resolveHour24(hourText, use24Hour, isPm),
        minute = (minuteText.toIntOrNull() ?: 0).coerceIn(0, 59),
        repeatDaysBitmask = currentEffectiveMask,
        isEnabled = initialAlarm?.isEnabled ?: true,
        skipNextOccurrence = if (currentEffectiveMask == 0) false else skipNext,
        label = label.trim(),
        ringtoneUri = ringtoneUri,
        volumePercent = volumePercent,
        gradualRampSeconds = gradualRampSeconds,
        vibrate = vibrate,
        snoozeMinutes = snoozeMinutes,
        maxSnoozeCount = maxSnoozeCount,
        wakeUpCheckMinutes = wakeUpCheckMinutes,
        speakTimeIntervalSeconds = speakTimeIntervalSeconds,
        missionsJson = MissionRunner.encodeMissions(missions.toList()),
        coverPhotoPath = coverPhotoPath,
        customMessage = customMessage.trim(),
        lowerVolumeOnTouch = lowerVolumeOnTouch,
        lowerVolumeOnTouchPercent = lowerVolumeOnTouchPercent
    )
    val isDirty = currentEntityDraft != initialSnapshot
    val requestDismiss = {
        if (isDirty) {
            showDiscardDialog = true
        } else {
            onDismiss()
        }
    }

    LaunchedEffect(Unit) {
        customTracks = withContext(Dispatchers.IO) {
            CustomMediaStore.listAudioTracks(context)
        }
    }

    val customTitleMap = remember(customTracks) {
        customTracks.associate { it.uriToken to it.title }
    }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            customAudioError = null
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    CustomMediaStore.importAudio(context, uri)
                }
                result.onSuccess { track ->
                    val refreshed = withContext(Dispatchers.IO) {
                        CustomMediaStore.listAudioTracks(context)
                    }
                    customTracks = refreshed
                    val cb = customAudioPickerCallback
                    if (cb != null) {
                        cb(track)
                    } else {
                        val current = BundledAlarmSounds.parseSelection(ringtoneUri)
                        ringtoneUri = if (current.isRandom) {
                            BundledAlarmSounds.encodeSelection(
                                current.uris + track.uriToken,
                                isRandom = true
                            )
                        } else {
                            track.uriToken
                        }
                    }
                }.onFailure { err ->
                    customAudioError = err.message ?: "Could not import audio file"
                }
            }
        }
    }

    val coverPhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            coverPhotoError = null
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    CustomMediaStore.importCoverPhoto(context, uri)
                }
                result.onSuccess { newPath ->
                    coverPhotoPath = newPath
                }.onFailure { err ->
                    coverPhotoError = err.message ?: "Could not load selected photo"
                }
            }
        }
    }

    val activityRecognitionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            stepPermissionDenied = false
            missions.add(MissionConfig.StepCount(targetSteps = 30))
        } else {
            stepPermissionDenied = true
        }
    }

    Dialog(
        onDismissRequest = requestDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        AtmosphericBackground(
            orbShiftProgress = selectedTab.ordinal / 2f
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .systemBarsPadding()
                    .imePadding()
            ) {
                // Sticky Header: always visible regardless of scroll position
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = requestDismiss) { Text("Cancel") }
                    Text(
                        text = if (initialAlarm == null) "New Alarm" else "Edit Alarm",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Button(
                        onClick = {
                            haptics.buttonClick()
                            onSave(currentEntityDraft)
                        }
                    ) {
                        Text("Save")
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))

                val previewAlarm = currentEntityDraft
                val timeUntilText = NextAlarmCalculator.formatTimeUntil(previewAlarm, now)

                // Pinned Compact Modern Time Hero
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(top = 12.dp, bottom = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AlarmTimeClockCard(
                        hourText = hourText,
                        minuteText = minuteText,
                        use24Hour = use24Hour,
                        isPm = isPm,
                        timeUntilText = timeUntilText,
                        onHourChange = { hourText = it },
                        onMinuteChange = { minuteText = it },
                        onStepHour = { delta ->
                            haptics.wheelTick()
                            val minHour = if (use24Hour) 0 else 1
                            val maxHour = if (use24Hour) 23 else 12
                            hourText = TwoDigitFieldLogic.step(hourText, delta, minHour, maxHour)
                        },
                        onStepMinute = { delta ->
                            haptics.wheelTick()
                            minuteText = TwoDigitFieldLogic.step(minuteText, delta, 0, 59)
                        },
                        onSelectPm = { pm ->
                            haptics.buttonClick()
                            isPm = pm
                        }
                    )

                    // Segmented 3-tab bar below the pinned time hero
                    AlarmEditorTabBar(
                        selectedTab = selectedTab,
                        onSelectTab = { tab ->
                            haptics.buttonClick()
                            selectedTab = tab
                        }
                    )
                }

                AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = {
                        val forward = targetState.ordinal > initialState.ordinal
                        (slideInHorizontally(animationSpec = FalarmyMotion.TabSlideInTween) { width ->
                            if (forward) width / 10 else -width / 10
                        } + scaleIn(
                            initialScale = 0.988f,
                            animationSpec = FalarmyMotion.SnappyFloatSpring
                        ) + fadeIn(animationSpec = FalarmyMotion.QuickFadeInTween)) togetherWith
                            (slideOutHorizontally(animationSpec = FalarmyMotion.TabSlideOutTween) { width ->
                                if (forward) -width / 14 else width / 14
                            } + fadeOut(animationSpec = FalarmyMotion.QuickFadeOutTween))
                    },
                    label = "alarmEditorTabTransition",
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) { tab ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                        .padding(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    when (tab) {
                        AlarmEditorTab.Schedule -> {
                            // One-off / Repeat Schedule & Label Card
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .frostedGlass(
                                        shape = RoundedCornerShape(24.dp),
                                        fillAlpha = 0.48f,
                                        shadowElevation = 0.dp
                                    )
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (!isRepeatMode) "One-off alarm" else "Repeat",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Row(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                            .padding(3.dp),
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        FormatPill(
                                            label = "One-off",
                                            selected = !isRepeatMode,
                                            onClick = {
                                                haptics.buttonClick()
                                                isRepeatMode = false
                                                repeatMask = 0
                                                skipNext = false
                                            }
                                        )
                                        FormatPill(
                                            label = "Repeat",
                                            selected = isRepeatMode,
                                            onClick = {
                                                haptics.buttonClick()
                                                isRepeatMode = true
                                                if (repeatMask == 0) {
                                                    repeatMask = 0b0011111 // Mon-Fri default
                                                }
                                            }
                                        )
                                    }
                                }

                                if (isRepeatMode) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        DAY_LABELS.forEachIndexed { index, dayChar ->
                                            val selected = (repeatMask and (1 shl index)) != 0
                                            val dayName = DAY_FULL_NAMES[index]
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(48.dp)
                                                    .semantics(mergeDescendants = true) {
                                                        contentDescription = dayName
                                                        this.selected = selected
                                                        role = Role.Checkbox
                                                    }
                                                    .clickable {
                                                        haptics.buttonClick()
                                                        repeatMask = repeatMask xor (1 shl index)
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(38.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh
                                                        ),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = dayChar,
                                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                                        fontWeight = FontWeight.SemiBold
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    if (repeatMask == 0) {
                                        Text(
                                            text = "Select at least one day, or this alarm will save as one-off.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        FilterChip(
                                            selected = repeatMask == 0b0011111,
                                            onClick = {
                                                haptics.buttonClick()
                                                repeatMask = 0b0011111
                                            },
                                            label = { Text("Mon-Fri") }
                                        )
                                        FilterChip(
                                            selected = repeatMask == 0b1100000,
                                            onClick = {
                                                haptics.buttonClick()
                                                repeatMask = 0b1100000
                                            },
                                            label = { Text("Weekends") }
                                        )
                                        FilterChip(
                                            selected = repeatMask == 0b1111111,
                                            onClick = {
                                                haptics.buttonClick()
                                                repeatMask = 0b1111111
                                            },
                                            label = { Text("Every day") }
                                        )
                                    }

                                    if (repeatMask != 0) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("Skip next occurrence", color = MaterialTheme.colorScheme.onSurface)
                                            Switch(
                                                checked = skipNext,
                                                onCheckedChange = { skipNext = it }
                                            )
                                        }
                                    }
                                }

                                OutlinedTextField(
                                    value = label,
                                    onValueChange = { label = it },
                                    label = { Text("Label") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            // Wake-up Options Card (Snooze, Wake-Up Check, TTS)
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .frostedGlass(
                                        shape = RoundedCornerShape(24.dp),
                                        fillAlpha = 0.48f,
                                        shadowElevation = 0.dp
                                    )
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Text(
                                    text = "Wake-up Options",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.SemiBold
                                )

                                // Snooze settings
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = if (maxSnoozeCount == 0) "Snooze: Disabled" else "Snooze: ${snoozeMinutes}m (max ${maxSnoozeCount}x)",
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Medium
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        listOf(0, 1, 3, 5).forEach { count ->
                                            FilterChip(
                                                selected = maxSnoozeCount == count,
                                                onClick = {
                                                    haptics.buttonClick()
                                                    maxSnoozeCount = count
                                                },
                                                label = { Text(if (count == 0) "Off" else "${count}x") }
                                            )
                                        }
                                    }
                                    if (maxSnoozeCount > 0) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Duration: ${snoozeMinutes} min",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                listOf(5, 10, 15).forEach { preset ->
                                                    FilterChip(
                                                        selected = snoozeMinutes == preset,
                                                        onClick = {
                                                            haptics.buttonClick()
                                                            snoozeMinutes = preset
                                                        },
                                                        label = { Text("${preset}m") }
                                                    )
                                                }
                                            }
                                        }
                                        Slider(
                                            value = snoozeMinutes.toFloat(),
                                            onValueChange = { snoozeMinutes = it.roundToInt() },
                                            valueRange = 1f..30f
                                        )
                                    }
                                }

                                // Wake-Up Check
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = if (wakeUpCheckMinutes == null) "Wake-Up Check: Off" else "Wake-Up Check: ${wakeUpCheckMinutes}m after dismiss",
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Medium
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        listOf(null, 1, 3, 5, 10, 15).forEach { mins ->
                                            FilterChip(
                                                selected = wakeUpCheckMinutes == mins,
                                                onClick = {
                                                    haptics.buttonClick()
                                                    wakeUpCheckMinutes = mins
                                                },
                                                label = { Text(if (mins == null) "Off" else "${mins}m") }
                                            )
                                        }
                                    }
                                }

                                // Read Current Time Aloud
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = if (speakTimeIntervalSeconds == 0) {
                                            "Read Current Time Aloud: Off"
                                        } else {
                                            "Read Current Time Aloud: Every ${speakTimeIntervalSeconds}s"
                                        },
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.Medium
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        listOf(0, 15, 30, 60).forEach { sec ->
                                            FilterChip(
                                                selected = speakTimeIntervalSeconds == sec,
                                                onClick = {
                                                    haptics.buttonClick()
                                                    speakTimeIntervalSeconds = sec
                                                },
                                                label = { Text(if (sec == 0) "Off" else "${sec}s") }
                                            )
                                        }
                                    }
                                }
                            }

                            // Destructive Delete Action (edit mode only)
                            if (initialAlarm != null && onDelete != null) {
                                TextButton(
                                    onClick = {
                                        haptics.buttonClick()
                                        showDeleteConfirmDialog = true
                                    },
                                    colors = FalarmyButtons.destructiveTextColors(),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = null,
                                        modifier = Modifier
                                            .size(18.dp)
                                            .padding(end = 6.dp)
                                    )
                                    Text("Delete Alarm")
                                }
                            }
                        }

                        AlarmEditorTab.Style -> {
                            // Sound & Volume Card
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .frostedGlass(
                                        shape = RoundedCornerShape(24.dp),
                                        fillAlpha = 0.48f,
                                        shadowElevation = 0.dp
                                    )
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                        .clickable {
                                            haptics.buttonClick()
                                            showSoundPicker = true
                                        }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Outlined.MusicNote, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface)
                                        Column(modifier = Modifier.padding(start = 10.dp)) {
                                            Text(
                                                text = "Alarm Sound",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Text(
                                                text = BundledAlarmSounds.describeSelection(ringtoneUri, customTitleMap),
                                                color = MaterialTheme.colorScheme.onSurface,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            haptics.buttonClick()
                                            showSoundPicker = true
                                        }
                                    ) {
                                        Text("Choose")
                                    }
                                }

                                Column {
                                    Text("Volume: $volumePercent%", color = MaterialTheme.colorScheme.onSurface)
                                    Slider(
                                        value = volumePercent.toFloat(),
                                        onValueChange = { volumePercent = it.roundToInt() },
                                        valueRange = 10f..100f
                                    )
                                }

                                Column {
                                    Text(
                                        text = if (gradualRampSeconds == 0) "Gradual ramp: Off" else "Gradual ramp: ${gradualRampSeconds}s",
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Slider(
                                        value = gradualRampSeconds.toFloat(),
                                        onValueChange = { gradualRampSeconds = (it / 5f).roundToInt() * 5 },
                                        valueRange = 0f..300f
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Vibrate", color = MaterialTheme.colorScheme.onSurface)
                                    Switch(checked = vibrate, onCheckedChange = { vibrate = it })
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(end = 12.dp)
                                    ) {
                                        Text(
                                            text = "Lower Volume on Touch",
                                            color = MaterialTheme.colorScheme.onSurface,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            text = "Quiet the alarm briefly while you interact with the screen (resumes after 15s idle)",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = lowerVolumeOnTouch,
                                        onCheckedChange = {
                                            haptics.buttonClick()
                                            lowerVolumeOnTouch = it
                                        }
                                    )
                                }

                                if (lowerVolumeOnTouch) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = if (lowerVolumeOnTouchPercent == 0) {
                                                "Volume while touching: 0% (silent)"
                                            } else {
                                                "Volume while touching: $lowerVolumeOnTouchPercent%"
                                            },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Slider(
                                            value = lowerVolumeOnTouchPercent.toFloat(),
                                            onValueChange = {
                                                lowerVolumeOnTouchPercent = it.roundToInt().coerceIn(0, 100)
                                            },
                                            valueRange = 0f..100f
                                        )
                                    }
                                }

                                if (previewState.isPlaying) {
                                    Button(
                                        onClick = {
                                            haptics.buttonClick()
                                            soundPreviewPlayer.stop()
                                        },
                                        colors = FalarmyButtons.secondaryColors(),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Stop,
                                            contentDescription = null,
                                            modifier = Modifier.padding(end = 6.dp)
                                        )
                                        Text("Stop Sound Preview (${previewState.rampProgressPercent}%)")
                                    }
                                } else {
                                    OutlinedButton(
                                        onClick = {
                                            haptics.buttonClick()
                                            soundPreviewPlayer.start(
                                                ringtoneUri = ringtoneUri,
                                                volumePercent = volumePercent,
                                                gradualRampSeconds = gradualRampSeconds,
                                                vibrate = vibrate,
                                                forceSpeaker = forceSpeaker
                                            )
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.PlayArrow,
                                            contentDescription = null,
                                            modifier = Modifier.padding(end = 6.dp)
                                        )
                                        Text("Sound Preview")
                                    }
                                }
                            }

                            // Cover Photo & Message Card
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .frostedGlass(
                                        shape = RoundedCornerShape(24.dp),
                                        fillAlpha = 0.48f,
                                        shadowElevation = 0.dp
                                    )
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CoverPhotoMessageSection(
                                    coverPhotoPath = coverPhotoPath,
                                    customMessage = customMessage,
                                    errorText = coverPhotoError,
                                    onCustomMessageChange = { customMessage = it },
                                    onPickPhoto = {
                                        haptics.buttonClick()
                                        coverPhotoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    onRemovePhoto = {
                                        haptics.buttonClick()
                                        coverPhotoPath = null
                                        coverPhotoError = null
                                    }
                                )
                            }

                            // Single Preview Ringing Screen Action
                            OutlinedButton(
                                onClick = {
                                    haptics.buttonClick()
                                    soundPreviewPlayer.stop()
                                    showRingingPreview = true
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Visibility,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .padding(end = 6.dp)
                                )
                                Text("Preview Alarm")
                            }
                        }

                        AlarmEditorTab.Missions -> {
                            // Missions Card
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .frostedGlass(
                                        shape = RoundedCornerShape(24.dp),
                                        fillAlpha = 0.48f,
                                        shadowElevation = 0.dp
                                    )
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "Missions (${missions.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.SemiBold
                                )

                                if (missions.isEmpty()) {
                                    Text(
                                        text = "No mission — alarm can be dismissed with a single swipe. Add one or more to run in order.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                missions.forEachIndexed { idx, mission ->
                                    MissionConfigRow(
                                        index = idx,
                                        total = missions.size,
                                        mission = mission,
                                        onUpdate = { updated -> missions[idx] = updated },
                                        onPreview = {
                                            haptics.buttonClick()
                                            previewMission = mission
                                        },
                                        onMoveUp = {
                                            if (idx > 0) {
                                                val item = missions.removeAt(idx)
                                                missions.add(idx - 1, item)
                                            }
                                        },
                                        onMoveDown = {
                                            if (idx < missions.lastIndex) {
                                                val item = missions.removeAt(idx)
                                                missions.add(idx + 1, item)
                                            }
                                        },
                                        onRemove = { missions.removeAt(idx) },
                                        onEditNfc = {
                                            editingNfcIndex = idx
                                            showNfcRegister = true
                                        }
                                    )
                                }

                                if (stepPermissionDenied) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f))
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Physical activity permission is needed to count steps.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.weight(1f)
                                        )
                                        TextButton(
                                            onClick = {
                                                context.startActivity(
                                                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                                        data = Uri.fromParts("package", context.packageName, null)
                                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                    }
                                                )
                                            }
                                        ) {
                                            Text("Settings")
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            haptics.buttonClick()
                                            missions.add(MissionConfig.Math())
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("+ Math")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            haptics.buttonClick()
                                            val granted = ContextCompat.checkSelfPermission(
                                                context,
                                                Manifest.permission.ACTIVITY_RECOGNITION
                                            ) == PackageManager.PERMISSION_GRANTED
                                            if (granted) {
                                                stepPermissionDenied = false
                                                missions.add(MissionConfig.StepCount(targetSteps = 30))
                                            } else {
                                                activityRecognitionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
                                            }
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("+ Steps")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            haptics.buttonClick()
                                            editingNfcIndex = null
                                            showNfcRegister = true
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("+ NFC")
                                    }
                                }
                            }
                        }
                    }
                }
                }
            }
        }
    }

    if (showDiscardDialog) {
        FalarmyConfirmDialog(
            title = "Discard changes?",
            message = "Your unsaved edits to this alarm will be lost.",
            confirmLabel = "Discard",
            dismissLabel = "Keep editing",
            icon = Icons.Outlined.DeleteOutline,
            isDestructiveConfirm = true,
            onConfirm = {
                showDiscardDialog = false
                haptics.buttonClick()
                onDismiss()
            },
            onDismiss = { showDiscardDialog = false }
        )
    }

    if (showDeleteConfirmDialog && initialAlarm != null && onDelete != null) {
        FalarmyConfirmDialog(
            title = "Delete alarm?",
            message = "This alarm will be permanently removed and unscheduled.",
            confirmLabel = "Delete",
            dismissLabel = "Cancel",
            icon = Icons.Outlined.DeleteOutline,
            isDestructiveConfirm = true,
            onConfirm = {
                showDeleteConfirmDialog = false
                haptics.buttonClick()
                onDelete(initialAlarm)
            },
            onDismiss = { showDeleteConfirmDialog = false }
        )
    }

    if (showNfcRegister) {
        val existingNfc = editingNfcIndex?.let { missions.getOrNull(it) as? MissionConfig.Nfc }
        NfcRegisterSheet(
            initialConfig = existingNfc,
            haptics = haptics,
            onDismiss = { showNfcRegister = false },
            onSave = { nfcConfig ->
                showNfcRegister = false
                val idx = editingNfcIndex
                if (idx != null && idx in missions.indices) {
                    missions[idx] = nfcConfig
                } else {
                    missions.add(nfcConfig)
                }
            }
        )
    }

    previewMission?.let { mission ->
        MissionPreviewDialog(
            mission = mission,
            haptics = haptics,
            onDismiss = { previewMission = null }
        )
    }

    if (showRingingPreview) {
        val previewHour = resolveHour24(hourText, use24Hour, isPm)
        val previewMinute = (minuteText.toIntOrNull() ?: 0).coerceIn(0, 59)
        val draftAlarm = AlarmEntity(
            id = initialAlarm?.id ?: 0L,
            hour = previewHour,
            minute = previewMinute,
            repeatDaysBitmask = repeatMask,
            isEnabled = true,
            label = label.trim(),
            ringtoneUri = ringtoneUri,
            volumePercent = volumePercent,
            gradualRampSeconds = gradualRampSeconds,
            vibrate = vibrate,
            snoozeMinutes = snoozeMinutes,
            maxSnoozeCount = maxSnoozeCount,
            wakeUpCheckMinutes = wakeUpCheckMinutes,
            speakTimeIntervalSeconds = speakTimeIntervalSeconds,
            missionsJson = MissionRunner.encodeMissions(missions.toList()),
            coverPhotoPath = coverPhotoPath,
            customMessage = customMessage.trim(),
            lowerVolumeOnTouch = lowerVolumeOnTouch,
            lowerVolumeOnTouchPercent = lowerVolumeOnTouchPercent
        )
        AlarmRingingPreviewDialog(
            alarm = draftAlarm,
            missions = missions.toList(),
            use24Hour = use24Hour,
            previewState = previewState,
            haptics = haptics,
            onStartSound = {
                soundPreviewPlayer.start(
                    ringtoneUri = ringtoneUri,
                    volumePercent = volumePercent,
                    gradualRampSeconds = gradualRampSeconds,
                    vibrate = vibrate,
                    forceSpeaker = forceSpeaker
                )
            },
            onStopSound = { soundPreviewPlayer.stop() },
            onDismiss = {
                soundPreviewPlayer.stop()
                showRingingPreview = false
            }
        )
    }

    if (showSoundPicker) {
        AlarmSoundPickerDialog(
            initialUri = ringtoneUri,
            customTracks = customTracks,
            errorText = customAudioError,
            isPlaying = previewState.isPlaying,
            haptics = haptics,
            onPreviewSound = { previewUri ->
                soundPreviewPlayer.start(
                    ringtoneUri = previewUri,
                    volumePercent = volumePercent,
                    gradualRampSeconds = 0,
                    vibrate = false,
                    forceSpeaker = forceSpeaker
                )
            },
            onStopPreview = { soundPreviewPlayer.stop() },
            onPickCustomAudio = { onImported ->
                customAudioPickerCallback = onImported
                audioPickerLauncher.launch(arrayOf("audio/mpeg", "audio/mp3", "audio/*"))
            },
            onDeleteCustomTrack = { token ->
                scope.launch {
                    withContext(Dispatchers.IO) {
                        CustomMediaStore.deleteAudioTrack(context, token)
                        alarmDao.getAll().forEach { saved ->
                            val updated = BundledAlarmSounds.removeToken(saved.ringtoneUri, token)
                            if (updated != saved.ringtoneUri) {
                                alarmDao.upsert(saved.copy(ringtoneUri = updated))
                            }
                        }
                    }
                    customTracks = withContext(Dispatchers.IO) {
                        CustomMediaStore.listAudioTracks(context)
                    }
                    ringtoneUri = BundledAlarmSounds.removeToken(ringtoneUri, token)
                }
            },
            onDismiss = {
                soundPreviewPlayer.stop()
                customAudioPickerCallback = null
                customAudioError = null
                showSoundPicker = false
            },
            onSave = { updatedUri ->
                soundPreviewPlayer.stop()
                customAudioPickerCallback = null
                customAudioError = null
                ringtoneUri = updatedUri
                showSoundPicker = false
            }
        )
    }
}

@Composable
private fun AlarmRingingPreviewDialog(
    alarm: AlarmEntity,
    missions: List<MissionConfig>,
    use24Hour: Boolean,
    previewState: SoundPreviewState,
    haptics: PixelHaptics,
    onStartSound: () -> Unit,
    onStopSound: () -> Unit,
    onDismiss: () -> Unit
) {
    var activeMissionIndex by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(Unit) {
        onStartSound()
    }

    DisposableEffect(Unit) {
        onDispose { onStopSound() }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            val currentMissionIndex = activeMissionIndex
            if (currentMissionIndex != null && currentMissionIndex in missions.indices) {
                val mission = missions[currentMissionIndex]
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .systemBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Preview · Mission ${currentMissionIndex + 1} of ${missions.size}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (previewState.isPlaying && alarm.gradualRampSeconds > 0) {
                                Text(
                                    text = "${previewState.rampProgressPercent}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(end = 4.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    haptics.buttonClick()
                                    if (previewState.isPlaying) onStopSound() else onStartSound()
                                }
                            ) {
                                Icon(
                                    imageVector = if (previewState.isPlaying) Icons.Outlined.VolumeUp else Icons.Outlined.VolumeOff,
                                    contentDescription = if (previewState.isPlaying) "Mute preview" else "Play preview sound",
                                    tint = MaterialTheme.colorScheme.onBackground
                                )
                            }
                            TextButton(onClick = onDismiss) {
                                Text("Close")
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        val advanceOrClose = {
                            val nextIndex = currentMissionIndex + 1
                            if (nextIndex < missions.size) {
                                activeMissionIndex = nextIndex
                            } else {
                                onDismiss()
                            }
                        }
                        when (mission) {
                            is MissionConfig.Math -> MathMissionScreen(
                                config = mission,
                                haptics = haptics,
                                onInteraction = {},
                                onMissionComplete = advanceOrClose
                            )
                            is MissionConfig.StepCount -> StepMissionScreen(
                                config = mission,
                                haptics = haptics,
                                onInteraction = {},
                                onMissionComplete = advanceOrClose
                            )
                            is MissionConfig.Nfc -> NfcMissionScreen(
                                config = mission,
                                haptics = haptics,
                                onInteraction = {},
                                onMissionComplete = advanceOrClose
                            )
                        }
                    }
                }
            } else {
                Box(modifier = Modifier.fillMaxSize()) {
                    AlarmRingingIdleView(
                        state = RingingState(
                            isRinging = true,
                            alarm = alarm,
                            missions = missions,
                            activeMissionIndex = 0,
                            snoozeCount = 0
                        ),
                        use24Hour = use24Hour,
                        hasMissions = missions.isNotEmpty(),
                        displayTimeOverride = LocalTime.of(alarm.hour, alarm.minute),
                        onSnooze = {
                            haptics.buttonClick()
                            onDismiss()
                        },
                        onPrimaryAction = {
                            haptics.buttonClick()
                            if (missions.isNotEmpty()) {
                                activeMissionIndex = 0
                            } else {
                                onDismiss()
                            }
                        }
                    )

                    Row(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .fillMaxWidth()
                            .systemBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (previewState.isPlaying && alarm.gradualRampSeconds > 0) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color.Black.copy(alpha = 0.55f)
                                ) {
                                    Text(
                                        text = "${previewState.rampProgressPercent}%",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.55f)
                            ) {
                                IconButton(
                                    onClick = {
                                        haptics.buttonClick()
                                        if (previewState.isPlaying) onStopSound() else onStartSound()
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (previewState.isPlaying) Icons.Outlined.VolumeUp else Icons.Outlined.VolumeOff,
                                        contentDescription = if (previewState.isPlaying) "Mute preview" else "Play preview sound",
                                        tint = Color.White
                                    )
                                }
                            }
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.55f)
                            ) {
                                IconButton(onClick = {
                                    haptics.buttonClick()
                                    onDismiss()
                                }) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "Close preview",
                                        tint = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MissionPreviewDialog(
    mission: MissionConfig,
    haptics: PixelHaptics,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .systemBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Mission Preview",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    TextButton(onClick = onDismiss) {
                        Text("Close Preview")
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Box(modifier = Modifier.weight(1f)) {
                    when (mission) {
                        is MissionConfig.Math -> MathMissionScreen(
                            config = mission,
                            haptics = haptics,
                            onInteraction = {},
                            onMissionComplete = onDismiss
                        )
                        is MissionConfig.StepCount -> StepMissionScreen(
                            config = mission,
                            haptics = haptics,
                            onInteraction = {},
                            onMissionComplete = onDismiss
                        )
                        is MissionConfig.Nfc -> NfcMissionScreen(
                            config = mission,
                            haptics = haptics,
                            onInteraction = {},
                            onMissionComplete = onDismiss
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MissionConfigRow(
    index: Int,
    total: Int,
    mission: MissionConfig,
    onUpdate: (MissionConfig) -> Unit,
    onPreview: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit,
    onEditNfc: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = when (mission) {
                    is MissionConfig.Math -> "${index + 1}. Math (${mission.difficulty.name.lowercase().replaceFirstChar { it.uppercase() }}, ${mission.problemCount})"
                    is MissionConfig.StepCount -> "${index + 1}. Step Count (${mission.targetSteps} steps)"
                    is MissionConfig.Nfc -> "${index + 1}. NFC Tag (${mission.allowedTagUids.size} tags)"
                },
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (index > 0) {
                    IconButton(onClick = onMoveUp, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Outlined.ArrowUpward, contentDescription = "Move mission up", tint = MaterialTheme.colorScheme.onSurface)
                    }
                }
                if (index < total - 1) {
                    IconButton(onClick = onMoveDown, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.Outlined.ArrowDownward, contentDescription = "Move mission down", tint = MaterialTheme.colorScheme.onSurface)
                    }
                }
                IconButton(onClick = onRemove, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Outlined.Close, contentDescription = "Remove mission", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        when (mission) {
            is MissionConfig.Math -> {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Difficulty.entries.forEach { diff ->
                        FilterChip(
                            selected = mission.difficulty == diff,
                            onClick = { onUpdate(mission.copy(difficulty = diff)) },
                            label = { Text(diff.name.lowercase().replaceFirstChar { it.uppercase() }) }
                        )
                    }
                }
                Text("Problems: ${mission.problemCount}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Slider(
                    value = mission.problemCount.toFloat(),
                    onValueChange = { onUpdate(mission.copy(problemCount = it.roundToInt())) },
                    valueRange = 1f..10f
                )
            }
            is MissionConfig.StepCount -> {
                Text("Target steps: ${mission.targetSteps}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Slider(
                    value = mission.targetSteps.toFloat(),
                    onValueChange = {
                        val snapped = ((it / 5f).roundToInt() * 5).coerceIn(10, 100)
                        onUpdate(mission.copy(targetSteps = snapped))
                    },
                    valueRange = 10f..100f
                )
            }
            is MissionConfig.Nfc -> {
                val labels = mission.allowedTagUids.joinToString(", ") {
                    mission.tagLabels[it] ?: it
                }
                Text("Tags: $labels", color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedButton(onClick = onEditNfc) {
                    Text("Edit NFC Tags")
                }
            }
        }

        OutlinedButton(
            onClick = onPreview,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.Outlined.PlayArrow,
                contentDescription = null,
                modifier = Modifier.padding(end = 6.dp)
            )
            Text("Preview Mission")
        }
    }
}

@Composable
private fun AlarmEditorTabBar(
    selectedTab: AlarmEditorTab,
    onSelectTab: (AlarmEditorTab) -> Unit
) {
    val tabs = AlarmEditorTab.entries
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .frostedGlass(
                shape = RoundedCornerShape(20.dp),
                fillAlpha = 0.46f,
                shadowElevation = 4.dp
            )
            .padding(4.dp)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val tabWidth = maxWidth / tabs.size
            val indicatorOffset by animateDpAsState(
                targetValue = tabWidth * selectedTab.ordinal,
                animationSpec = FalarmyMotion.SnappyDpSpring,
                label = "editorTabIndicator"
            )

            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(tabWidth)
                    .fillMaxHeight()
                    .frostedGlass(
                        shape = RoundedCornerShape(15.dp),
                        fillAlpha = 0.86f,
                        shadowElevation = 2.dp,
                        borderWidth = 1.dp,
                        accentTint = MaterialTheme.colorScheme.primaryContainer
                    )
            )

            Row(modifier = Modifier.fillMaxSize()) {
                tabs.forEach { tab ->
                    val isSelected = selectedTab == tab
                    val interaction = remember { MutableInteractionSource() }
                    val contentColor by animateColorAsState(
                        targetValue = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        animationSpec = FalarmyMotion.ColorCrossfadeTween,
                        label = "editorTabTextColor"
                    )
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .snappyPressScale(interaction, pressedScale = 0.93f)
                            .clip(RoundedCornerShape(15.dp))
                            .semantics(mergeDescendants = true) {
                                this.selected = isSelected
                                role = Role.Tab
                            }
                            .clickable(
                                interactionSource = interaction,
                                indication = null,
                                onClick = { onSelectTab(tab) }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            color = contentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AlarmTimeClockCard(
    hourText: String,
    minuteText: String,
    use24Hour: Boolean,
    isPm: Boolean,
    timeUntilText: String,
    onHourChange: (String) -> Unit,
    onMinuteChange: (String) -> Unit,
    onStepHour: (Int) -> Unit,
    onStepMinute: (Int) -> Unit,
    onSelectPm: (Boolean) -> Unit
) {
    val hourFocusRequester = remember { FocusRequester() }
    val minuteFocusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TimeDigitTile(
                value = hourText,
                hint = if (use24Hour) "HH" else "12",
                unitLabel = "hour",
                minValue = if (use24Hour) 0 else 1,
                maxValue = if (use24Hour) 23 else 12,
                fallbackValue = if (use24Hour) 0 else 12,
                imeAction = ImeAction.Next,
                focusRequester = hourFocusRequester,
                onValueChange = onHourChange,
                onAutoAdvance = { minuteFocusRequester.requestFocus() },
                onImeAction = { minuteFocusRequester.requestFocus() },
                onStep = onStepHour
            )

            Text(
                text = ":",
                style = TextStyle(
                    fontSize = 48.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFeatureSettings = "tnum"
                ),
                modifier = Modifier.padding(horizontal = 8.dp)
            )

            TimeDigitTile(
                value = minuteText,
                hint = "00",
                unitLabel = "minute",
                minValue = 0,
                maxValue = 59,
                fallbackValue = 0,
                imeAction = ImeAction.Done,
                focusRequester = minuteFocusRequester,
                onValueChange = onMinuteChange,
                onAutoAdvance = { focusManager.clearFocus() },
                onImeAction = { focusManager.clearFocus() },
                onStep = onStepMinute
            )

            if (!use24Hour) {
                Spacer(modifier = Modifier.width(12.dp))
                Column(
                    modifier = Modifier
                        .width(58.dp)
                        .height(88.dp)
                        .frostedGlass(
                            shape = RoundedCornerShape(22.dp),
                            fillAlpha = 0.50f,
                            shadowElevation = 5.dp
                        )
                        .padding(4.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    AmPmSegment(
                        label = "AM",
                        selected = !isPm,
                        onClick = { onSelectPm(false) },
                        modifier = Modifier.weight(1f)
                    )
                    AmPmSegment(
                        label = "PM",
                        selected = isPm,
                        onClick = { onSelectPm(true) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Text(
            text = timeUntilText,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun TimeDigitTile(
    value: String,
    hint: String,
    unitLabel: String,
    minValue: Int,
    maxValue: Int,
    fallbackValue: Int,
    imeAction: ImeAction,
    focusRequester: FocusRequester,
    onValueChange: (String) -> Unit,
    onAutoAdvance: () -> Unit,
    onImeAction: () -> Unit,
    onStep: (Int) -> Unit
) {
    val fieldState = rememberTwoDigitFieldState(value)
    val tileInteractionSource = remember { MutableInteractionSource() }
    val currentOnStep by rememberUpdatedState(onStep)
    val stepThresholdPx = with(LocalDensity.current) { 26.dp.toPx() }
    val containerColor = if (fieldState.isFocused) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val contentColor = if (fieldState.isFocused) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    Box(
        modifier = Modifier
            .size(width = 104.dp, height = 88.dp)
            .frostedGlass(
                shape = RoundedCornerShape(24.dp),
                fillAlpha = if (fieldState.isFocused) 0.78f else 0.50f,
                shadowElevation = if (fieldState.isFocused) 8.dp else 5.dp,
                accentTint = if (fieldState.isFocused) MaterialTheme.colorScheme.primaryContainer else null
            )
            .semantics {
                contentDescription = unitLabel.replaceFirstChar { it.uppercase() }
                stateDescription = "Tap to type or drag up and down to adjust"
            }
            .pointerInput(stepThresholdPx) {
                var accumulated = 0f
                detectVerticalDragGestures(
                    onDragStart = { accumulated = 0f },
                    onDragEnd = { accumulated = 0f },
                    onDragCancel = { accumulated = 0f },
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        accumulated += dragAmount
                        while (accumulated <= -stepThresholdPx) {
                            currentOnStep(+1)
                            accumulated += stepThresholdPx
                        }
                        while (accumulated >= stepThresholdPx) {
                            currentOnStep(-1)
                            accumulated -= stepThresholdPx
                        }
                    }
                )
            }
            .clickable(
                interactionSource = tileInteractionSource,
                indication = null
            ) { focusRequester.requestFocus() },
        contentAlignment = Alignment.Center
    ) {
        BasicTextField(
            value = fieldState.textFieldValue,
            onValueChange = { newTfv ->
                fieldState.onValueChange(
                    newTfv = newTfv,
                    maxValue = maxValue,
                    onCommit = onValueChange,
                    onAutoAdvance = onAutoAdvance
                )
            },
            singleLine = true,
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = imeAction
            ),
            keyboardActions = KeyboardActions(
                onNext = { onImeAction() },
                onDone = { onImeAction() }
            ),
            textStyle = TextStyle(
                fontSize = 54.sp,
                fontWeight = FontWeight.Medium,
                color = contentColor,
                textAlign = TextAlign.Center,
                fontFeatureSettings = "tnum"
            ),
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester)
                .onFocusChanged { focusState ->
                    fieldState.onFocusChanged(
                        focused = focusState.isFocused,
                        minValue = minValue,
                        maxValue = maxValue,
                        fallbackValue = fallbackValue,
                        onCommit = onValueChange
                    )
                },
            decorationBox = { innerTextField ->
                Box(contentAlignment = Alignment.Center) {
                    if (fieldState.textFieldValue.text.isEmpty()) {
                        Text(
                            text = hint,
                            style = TextStyle(
                                fontSize = 54.sp,
                                fontWeight = FontWeight.Medium,
                                color = contentColor.copy(alpha = 0.4f),
                                fontFeatureSettings = "tnum"
                            )
                        )
                    }
                    innerTextField()
                }
            }
        )
    }
}

@Composable
private fun AmPmSegment(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(
                if (selected) MaterialTheme.colorScheme.primary
                else Color.Transparent
            )
            .semantics(mergeDescendants = true) {
                this.selected = selected
                role = Role.RadioButton
            }
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) MaterialTheme.colorScheme.onPrimary
            else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun FormatPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(13.dp))
            .background(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent)
            .semantics(mergeDescendants = true) {
                this.selected = selected
                role = Role.RadioButton
            }
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun resolveHour24(hourText: String, use24Hour: Boolean, isPm: Boolean): Int {
    return if (use24Hour) {
        (hourText.toIntOrNull() ?: 0).coerceIn(0, 23)
    } else {
        to24Hour((hourText.toIntOrNull() ?: 12).coerceIn(1, 12), isPm)
    }
}

private fun to12Hour(hour24: Int): Int = when {
    hour24 == 0 -> 12
    hour24 > 12 -> hour24 - 12
    else -> hour24
}

private fun to24Hour(hour12: Int, isPm: Boolean): Int {
    val clamped = hour12.coerceIn(1, 12)
    return when {
        !isPm && clamped == 12 -> 0
        isPm && clamped == 12 -> 12
        isPm -> clamped + 12
        else -> clamped
    }
}

@Composable
private fun CoverPhotoMessageSection(
    coverPhotoPath: String?,
    customMessage: String,
    errorText: String?,
    onCustomMessageChange: (String) -> Unit,
    onPickPhoto: () -> Unit,
    onRemovePhoto: () -> Unit
) {
    val coverBitmap by produceState<Bitmap?>(initialValue = null, coverPhotoPath) {
        value = withContext(Dispatchers.IO) {
            CustomMediaStore.decodeCoverPhoto(coverPhotoPath, maxDimensionPx = 960)
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.Image,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface
                )
                Column(modifier = Modifier.padding(start = 10.dp)) {
                    Text(
                        text = "Cover Photo & Message",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Shown on the ringing screen when the alarm fires",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (coverBitmap != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp)
                    .clip(RoundedCornerShape(16.dp))
            ) {
                Image(
                    bitmap = coverBitmap!!.asImageBitmap(),
                    contentDescription = "Alarm cover photo preview",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.15f),
                                    Color.Black.copy(alpha = 0.65f)
                                )
                            )
                        )
                )
                if (customMessage.isNotBlank()) {
                    Text(
                        text = customMessage.trim(),
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onPickPhoto,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Image,
                    contentDescription = null,
                    modifier = Modifier
                        .size(18.dp)
                        .padding(end = 4.dp)
                )
                Text(if (coverPhotoPath == null) "Add Cover Photo" else "Change Photo")
            }
            if (coverPhotoPath != null) {
                OutlinedButton(onClick = onRemovePhoto) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Remove cover photo",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        if (!errorText.isNullOrBlank()) {
            Text(
                text = errorText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }

        OutlinedTextField(
            value = customMessage,
            onValueChange = { onCustomMessageChange(it.take(180)) },
            label = { Text("Custom message") },
            placeholder = { Text("Optional wake-up note shown with your alarm") },
            minLines = 1,
            maxLines = 3,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun AlarmSoundPickerDialog(
    initialUri: String?,
    customTracks: List<CustomAudioTrack>,
    errorText: String?,
    isPlaying: Boolean,
    haptics: PixelHaptics,
    onPreviewSound: (String?) -> Unit,
    onStopPreview: () -> Unit,
    onPickCustomAudio: (onImported: (CustomAudioTrack) -> Unit) -> Unit,
    onDeleteCustomTrack: (String) -> Unit,
    onDismiss: () -> Unit,
    onSave: (String?) -> Unit
) {
    val defaultSoundKey = "__default__"
    val initialSelection = remember(initialUri) { BundledAlarmSounds.parseSelection(initialUri) }
    var randomMode by remember { mutableStateOf(initialSelection.isRandom) }
    var previewingUri by remember { mutableStateOf<String?>(null) }
    var trackPendingDelete by remember { mutableStateOf<CustomAudioTrack?>(null) }
    val customTrackTokens = remember(customTracks) { customTracks.map { it.uriToken }.toSet() }
    val selectedUris = remember {
        mutableStateListOf<String>().apply {
            addAll(
                initialSelection.uris.filter { uri ->
                    !uri.startsWith(CustomAudioTrack.CUSTOM_AUDIO_PREFIX) || uri in customTrackTokens
                }
            )
        }
    }

    LaunchedEffect(Unit) {
        onStopPreview()
    }

    LaunchedEffect(isPlaying) {
        if (!isPlaying) {
            previewingUri = null
        }
    }

    DisposableEffect(Unit) {
        onDispose { onStopPreview() }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .systemBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Text(
                        text = "Alarm Sound",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Button(
                        onClick = {
                            haptics.buttonClick()
                            onSave(BundledAlarmSounds.encodeSelection(selectedUris.toList(), randomMode))
                        }
                    ) {
                        Text(
                            if (randomMode && selectedUris.isNotEmpty()) "Done (${selectedUris.size})"
                            else "Done"
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainer)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Multi-select & Random", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Medium)
                            Text(
                                text = "Pick multiple sounds and play one at random when the alarm rings",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = randomMode,
                            onCheckedChange = { enabled ->
                                haptics.buttonClick()
                                randomMode = enabled
                                if (!enabled && selectedUris.size > 1) {
                                    val first = selectedUris.first()
                                    selectedUris.clear()
                                    selectedUris.add(first)
                                }
                            }
                        )
                    }

                    // Default system alarm option
                    val isDefaultPreviewing = isPlaying && previewingUri == defaultSoundKey
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (selectedUris.isEmpty()) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainer
                            )
                            .clickable {
                                haptics.buttonClick()
                                randomMode = false
                                selectedUris.clear()
                            }
                            .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Default Alarm Sound", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Medium)
                            Text("System default alarm tone", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (selectedUris.isEmpty()) {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = "Selected",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            IconButton(
                                onClick = {
                                    haptics.buttonClick()
                                    if (isDefaultPreviewing) {
                                        onStopPreview()
                                        previewingUri = null
                                    } else {
                                        previewingUri = defaultSoundKey
                                        onPreviewSound(null)
                                    }
                                },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = if (isDefaultPreviewing) Icons.Outlined.Stop else Icons.Outlined.PlayArrow,
                                    contentDescription = if (isDefaultPreviewing) "Stop preview" else "Preview default alarm sound",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    // Custom imported tunes section
                    Text(
                        text = "Your Custom Tunes",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp)
                    )

                    OutlinedButton(
                        onClick = {
                            haptics.buttonClick()
                            onPickCustomAudio { importedTrack ->
                                if (randomMode) {
                                    if (importedTrack.uriToken !in selectedUris) {
                                        selectedUris.add(importedTrack.uriToken)
                                    }
                                } else {
                                    selectedUris.clear()
                                    selectedUris.add(importedTrack.uriToken)
                                }
                                previewingUri = importedTrack.uriToken
                                onPreviewSound(importedTrack.uriToken)
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.UploadFile,
                            contentDescription = null,
                            modifier = Modifier
                                .size(18.dp)
                                .padding(end = 6.dp)
                        )
                        Text("Add Custom Tune (MP3)")
                    }

                    if (!errorText.isNullOrBlank()) {
                        Text(
                            text = errorText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    customTracks.forEach { track ->
                        val isSelected = track.uriToken in selectedUris
                        val isTrackPreviewing = isPlaying && previewingUri == track.uriToken
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainer
                                )
                                .clickable {
                                    haptics.buttonClick()
                                    if (randomMode) {
                                        if (isSelected) {
                                            selectedUris.remove(track.uriToken)
                                        } else {
                                            selectedUris.add(track.uriToken)
                                        }
                                    } else {
                                        selectedUris.clear()
                                        selectedUris.add(track.uriToken)
                                    }
                                }
                                .padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = track.title,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Imported audio · Offline ready",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (randomMode) {
                                    Checkbox(
                                        checked = isSelected,
                                        onCheckedChange = { checked ->
                                            haptics.buttonClick()
                                            if (checked && !isSelected) {
                                                selectedUris.add(track.uriToken)
                                            } else if (!checked) {
                                                selectedUris.remove(track.uriToken)
                                            }
                                        }
                                    )
                                } else if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Outlined.Check,
                                        contentDescription = "Selected",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        haptics.buttonClick()
                                        if (isTrackPreviewing) {
                                            onStopPreview()
                                            previewingUri = null
                                        } else {
                                            previewingUri = track.uriToken
                                            onPreviewSound(track.uriToken)
                                        }
                                    },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isTrackPreviewing) Icons.Outlined.Stop else Icons.Outlined.PlayArrow,
                                        contentDescription = if (isTrackPreviewing) "Stop preview" else "Preview ${track.title}",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        haptics.buttonClick()
                                        trackPendingDelete = track
                                    },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = "Delete ${track.title}",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = "Bundled Sounds",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp)
                    )

                    BundledAlarmSounds.tracks.forEach { track ->
                        val isSelected = track.uriToken in selectedUris
                        val isTrackPreviewing = isPlaying && previewingUri == track.uriToken
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (isSelected) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainer)
                                .clickable {
                                    haptics.buttonClick()
                                    if (randomMode) {
                                        if (isSelected) {
                                            selectedUris.remove(track.uriToken)
                                        } else {
                                            selectedUris.add(track.uriToken)
                                        }
                                    } else {
                                        selectedUris.clear()
                                        selectedUris.add(track.uriToken)
                                    }
                                }
                                .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(track.title, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Medium)
                                Text(
                                    text = "${track.artist} · ${track.license}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (randomMode) {
                                    Checkbox(
                                        checked = isSelected,
                                        onCheckedChange = { checked ->
                                            haptics.buttonClick()
                                            if (checked && !isSelected) {
                                                selectedUris.add(track.uriToken)
                                            } else if (!checked) {
                                                selectedUris.remove(track.uriToken)
                                            }
                                        }
                                    )
                                } else if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Outlined.Check,
                                        contentDescription = "Selected",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        haptics.buttonClick()
                                        if (isTrackPreviewing) {
                                            onStopPreview()
                                            previewingUri = null
                                        } else {
                                            previewingUri = track.uriToken
                                            onPreviewSound(track.uriToken)
                                        }
                                    },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isTrackPreviewing) Icons.Outlined.Stop else Icons.Outlined.PlayArrow,
                                        contentDescription = if (isTrackPreviewing) "Stop preview" else "Preview ${track.title}",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }

                    val legacyCustomUris = selectedUris.filter {
                        !it.startsWith("bundled:") && !it.startsWith(CustomAudioTrack.CUSTOM_AUDIO_PREFIX)
                    }
                    if (legacyCustomUris.isNotEmpty()) {
                        Text(
                            text = "Legacy Custom URI (${legacyCustomUris.size} selected)",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }

    trackPendingDelete?.let { pendingTrack ->
        FalarmyConfirmDialog(
            title = "Delete custom tune?",
            message = "\"${pendingTrack.title}\" will be permanently deleted. Any alarms using it will remove it and fall back to your remaining sounds or the default alarm tone.",
            confirmLabel = "Delete",
            dismissLabel = "Cancel",
            icon = Icons.Outlined.DeleteOutline,
            isDestructiveConfirm = true,
            onConfirm = {
                trackPendingDelete = null
                haptics.buttonClick()
                if (isPlaying && previewingUri == pendingTrack.uriToken) {
                    onStopPreview()
                    previewingUri = null
                }
                selectedUris.remove(pendingTrack.uriToken)
                onDeleteCustomTrack(pendingTrack.uriToken)
            },
            onDismiss = { trackPendingDelete = null }
        )
    }
}

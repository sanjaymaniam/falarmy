package com.foss.clock.ui.alarm

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.foss.clock.app.ClockApplication
import com.foss.clock.data.db.AlarmEntity
import com.foss.clock.domain.alarm.NextAlarmCalculator
import com.foss.clock.domain.alarm.PreflightChecker
import com.foss.clock.domain.alarm.PreflightStatus
import com.foss.clock.domain.mission.MissionConfig
import com.foss.clock.domain.mission.MissionRunner
import com.foss.clock.domain.timer.TimerEngine
import com.foss.clock.ui.theme.FalarmyButtons
import com.foss.clock.ui.theme.FalarmyConfirmDialog
import com.foss.clock.ui.theme.FalarmyMotion
import com.foss.clock.ui.theme.LocalIsDarkTheme
import com.foss.clock.ui.theme.frostedGlass
import com.foss.clock.ui.theme.snappyPressScale
import java.time.LocalTime
import java.time.ZonedDateTime
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmListScreen(
    preflightStatus: PreflightStatus,
    onRequestPostNotifications: () -> Unit,
    onOpenSettings: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val container = (context.applicationContext as ClockApplication).container
    val alarmDao = container.database.alarmDao()
    val alarms by alarmDao.observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
    val snoozedAlarm by container.userPreferences.snoozedAlarmState.collectAsStateWithLifecycle(initialValue = null)
    val use24Hour by container.userPreferences.use24HourFormat.collectAsStateWithLifecycle(initialValue = false)
    val scope = rememberCoroutineScope()
    val hasEnabledAlarms = alarms.any { it.isEnabled }
    val hasActiveSnooze = snoozedAlarm != null
    var now by remember { mutableStateOf(ZonedDateTime.now()) }
    LaunchedEffect(hasEnabledAlarms, hasActiveSnooze) {
        if (!hasEnabledAlarms && !hasActiveSnooze) return@LaunchedEffect
        now = ZonedDateTime.now()
        while (true) {
            delay(1_000L)
            now = ZonedDateTime.now()
        }
    }
    val nowMillis = now.toInstant().toEpochMilli()

    var showEditor by remember { mutableStateOf(false) }
    var editingAlarm by remember { mutableStateOf<AlarmEntity?>(null) }
    var alarmPendingDelete by remember { mutableStateOf<AlarmEntity?>(null) }
    var showSnoozedLockedDialog by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Text(
                    text = "Alarm",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Normal,
                    color = MaterialTheme.colorScheme.onBackground
                )
            },
            windowInsets = WindowInsets(0, 0, 0, 0),
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = Color.Transparent,
                titleContentColor = MaterialTheme.colorScheme.onBackground
            ),
            actions = {
                val addInteraction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .padding(end = 14.dp)
                        .size(44.dp)
                        .snappyPressScale(addInteraction, pressedScale = 0.88f)
                        .frostedGlass(
                            shape = CircleShape,
                            fillAlpha = 0.68f,
                            shadowElevation = 5.dp,
                            borderWidth = 1.dp
                        )
                        .clickable(
                            interactionSource = addInteraction,
                            indication = null,
                            onClick = {
                                container.haptics.buttonClick()
                                editingAlarm = null
                                showEditor = true
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = "Add alarm",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        )

        val soonestAlarmText = remember(alarms, now) {
            alarms.filter { it.isEnabled }
                .minByOrNull { alarm -> NextAlarmCalculator.computeNextTriggerMillis(alarm, now) }
                ?.let { alarm -> NextAlarmCalculator.formatTimeUntil(alarm, now) }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(top = 4.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (soonestAlarmText != null) {
                item(key = "next_alarm_pill") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 2.dp),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier.frostedGlass(
                                shape = CircleShape,
                                fillAlpha = 0.60f,
                                shadowElevation = 4.dp,
                                borderWidth = 1.dp
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 15.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Schedule,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = soonestAlarmText,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            if (!preflightStatus.coreAlarmPermissionsGranted) {
                item(key = "preflight_banner") {
                    PreflightBanner(
                        status = preflightStatus,
                        onGrantFullScreenIntent = {
                            context.startActivity(PreflightChecker.fullScreenIntentSettingsIntent(context))
                        },
                        onRequestNotifications = onRequestPostNotifications,
                        onGrantExactAlarms = {
                            context.startActivity(PreflightChecker.exactAlarmSettingsIntent(context))
                        },
                        onGrantBatteryUnrestricted = {
                            context.startActivity(PreflightChecker.batteryOptimizationSettingsIntent())
                        }
                    )
                }
            }

            if (alarms.isEmpty()) {
                item(key = "empty_state") {
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.85f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "No alarms yet",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Tap + to create an alarm with Math, Step Count, or NFC missions.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(alarms, key = { it.id }) { alarm ->
                    Box(
                        modifier = Modifier.animateItem(
                            fadeInSpec = FalarmyMotion.QuickFadeTween,
                            fadeOutSpec = FalarmyMotion.QuickFadeTween,
                            placementSpec = FalarmyMotion.SnappyOffsetSpring
                        )
                    ) {
                        val snoozeRemainingMillis = snoozedAlarm
                            ?.takeIf { it.alarmId == alarm.id && it.snoozeUntilMillis > nowMillis }
                            ?.let { it.snoozeUntilMillis - nowMillis }
                        val isAlarmSnoozed = snoozeRemainingMillis != null
                        AlarmCard(
                            alarm = alarm,
                            use24Hour = use24Hour,
                            now = now,
                            snoozeRemainingMillis = snoozeRemainingMillis,
                            onClick = {
                                container.haptics.buttonClick()
                                if (isAlarmSnoozed) {
                                    showSnoozedLockedDialog = true
                                } else {
                                    editingAlarm = alarm
                                    showEditor = true
                                }
                            },
                            onToggle = { enabled ->
                                container.haptics.buttonClick()
                                scope.launch {
                                    val activeSnooze = container.userPreferences.getSnoozedAlarmStateOnce()
                                    val lockedBySnooze = activeSnooze != null &&
                                        activeSnooze.alarmId == alarm.id &&
                                        activeSnooze.snoozeUntilMillis > System.currentTimeMillis()
                                    if (!enabled && lockedBySnooze) {
                                        showSnoozedLockedDialog = true
                                        return@launch
                                    }
                                    if (enabled) {
                                        alarmDao.setEnabled(alarm.id, true)
                                        container.alarmScheduler.schedule(alarm.copy(isEnabled = true))
                                    } else {
                                        alarmDao.disableAndResetSkip(alarm.id)
                                        container.alarmScheduler.cancel(alarm.id)
                                    }
                                }
                            },
                            onDuplicate = {
                                container.haptics.buttonClick()
                                scope.launch {
                                    val (nextHour, nextMinute) = findNextAvailableAlarmTime(
                                        baseHour = alarm.hour,
                                        baseMinute = alarm.minute,
                                        existingAlarms = alarms
                                    )
                                    val duplicated = alarm.copy(
                                        id = 0,
                                        hour = nextHour,
                                        minute = nextMinute,
                                        skipNextOccurrence = false
                                    )
                                    val newId = alarmDao.upsert(duplicated)
                                    val resolved = duplicated.copy(id = newId)
                                    if (resolved.isEnabled) {
                                        container.alarmScheduler.schedule(resolved)
                                    }
                                }
                            },
                            onToggleSkipNext = {
                                container.haptics.buttonClick()
                                scope.launch {
                                    val activeSnooze = container.userPreferences.getSnoozedAlarmStateOnce()
                                    val lockedBySnooze = activeSnooze != null &&
                                        activeSnooze.alarmId == alarm.id &&
                                        activeSnooze.snoozeUntilMillis > System.currentTimeMillis()
                                    if (lockedBySnooze) {
                                        showSnoozedLockedDialog = true
                                        return@launch
                                    }
                                    val nextSkip = !alarm.skipNextOccurrence
                                    alarmDao.setSkipNextOccurrence(alarm.id, nextSkip)
                                    if (alarm.isEnabled) {
                                        container.alarmScheduler.schedule(
                                            alarm.copy(skipNextOccurrence = nextSkip)
                                        )
                                    }
                                }
                            },
                            onDelete = {
                                container.haptics.buttonClick()
                                if (isAlarmSnoozed) {
                                    showSnoozedLockedDialog = true
                                } else {
                                    alarmPendingDelete = alarm
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    alarmPendingDelete?.let { alarm ->
        val formattedTime = formatAlarmTime(alarm.hour, alarm.minute, use24Hour)
        Dialog(onDismissRequest = { alarmPendingDelete = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .frostedGlass(
                        shape = RoundedCornerShape(28.dp),
                        fillAlpha = 0.86f,
                        shadowElevation = 10.dp
                    )
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.errorContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Delete,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            text = "Delete alarm?",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Text(
                        text = "Are you sure you want to delete this alarm?",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = formattedTime,
                                style = TextStyle(
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontFeatureSettings = "tnum"
                                )
                            )
                            if (alarm.label.isNotBlank()) {
                                Text(
                                    text = alarm.label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = { alarmPendingDelete = null },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Cancel")
                        }
                        Button(
                            onClick = {
                                alarmPendingDelete = null
                                container.haptics.buttonClick()
                                scope.launch {
                                    val activeSnooze = container.userPreferences.getSnoozedAlarmStateOnce()
                                    if (activeSnooze != null &&
                                        activeSnooze.alarmId == alarm.id &&
                                        activeSnooze.snoozeUntilMillis > System.currentTimeMillis()
                                    ) {
                                        showSnoozedLockedDialog = true
                                        return@launch
                                    }
                                    container.alarmScheduler.cancel(alarm.id)
                                    alarmDao.delete(alarm)
                                }
                            },
                            colors = FalarmyButtons.destructiveSolidColors(),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Delete")
                        }
                    }
                }
        }
    }

    if (showSnoozedLockedDialog) {
        FalarmyConfirmDialog(
            title = "Alarm is snoozed",
            message = "A snoozed alarm cannot be turned off, edited, or deleted until it rings again and is dismissed.",
            confirmLabel = "OK",
            dismissLabel = "Close",
            icon = Icons.Outlined.Schedule,
            onConfirm = { showSnoozedLockedDialog = false },
            onDismiss = { showSnoozedLockedDialog = false }
        )
    }

    if (showEditor) {
        AlarmEditorSheet(
            initialAlarm = editingAlarm,
            haptics = container.haptics,
            onDismiss = { showEditor = false },
            onSave = { saved ->
                showEditor = false
                scope.launch {
                    val activeSnooze = container.userPreferences.getSnoozedAlarmStateOnce()
                    if (saved.id != 0L &&
                        activeSnooze != null &&
                        activeSnooze.alarmId == saved.id &&
                        activeSnooze.snoozeUntilMillis > System.currentTimeMillis()
                    ) {
                        showSnoozedLockedDialog = true
                        return@launch
                    }
                    val id = alarmDao.upsert(saved)
                    val resolved = if (saved.id == 0L) saved.copy(id = id) else saved
                    if (resolved.isEnabled) {
                        container.alarmScheduler.schedule(resolved)
                    } else {
                        container.alarmScheduler.cancel(resolved.id)
                    }
                }
            },
            onDelete = editingAlarm?.let { existing ->
                { toDelete ->
                    showEditor = false
                    scope.launch {
                        val activeSnooze = container.userPreferences.getSnoozedAlarmStateOnce()
                        if (activeSnooze != null &&
                            activeSnooze.alarmId == toDelete.id &&
                            activeSnooze.snoozeUntilMillis > System.currentTimeMillis()
                        ) {
                            showSnoozedLockedDialog = true
                            return@launch
                        }
                        container.alarmScheduler.cancel(toDelete.id)
                        alarmDao.delete(toDelete)
                    }
                }
            }
        )
    }
}

@Composable
private fun PreflightBanner(
    status: PreflightStatus,
    onGrantFullScreenIntent: () -> Unit,
    onRequestNotifications: () -> Unit,
    onGrantExactAlarms: () -> Unit,
    onGrantBatteryUnrestricted: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .frostedGlass(
                shape = RoundedCornerShape(26.dp),
                fillAlpha = 0.56f,
                shadowElevation = 0.dp
            )
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.WarningAmber,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
                Text(
                    text = "Action Required for Lock-Screen Alarms",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Grant these permissions so alarms can wake your device reliably over the lock screen.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(12.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!status.canUseFullScreenIntent) {
                    Button(
                        onClick = onGrantFullScreenIntent,
                        colors = FalarmyButtons.destructiveTonalColors(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Allow Full-Screen Intents")
                    }
                }
                if (!status.hasPostNotifications) {
                    Button(
                        onClick = onRequestNotifications,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Allow Notifications")
                    }
                }
                if (!status.canScheduleExactAlarms) {
                    Button(
                        onClick = onGrantExactAlarms,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Allow Exact Alarms")
                    }
                }
                if (!status.isIgnoringBatteryOptimizations) {
                    Button(
                        onClick = onGrantBatteryUnrestricted,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Set Battery to Unrestricted")
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Optional: Power-Off Guard for sideloaded apps can be configured later in Settings.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AlarmCard(
    alarm: AlarmEntity,
    use24Hour: Boolean,
    now: ZonedDateTime,
    snoozeRemainingMillis: Long? = null,
    onClick: () -> Unit,
    onToggle: (Boolean) -> Unit,
    onDuplicate: () -> Unit,
    onToggleSkipNext: () -> Unit,
    onDelete: () -> Unit
) {
    val isSnoozed = snoozeRemainingMillis != null
    var menuExpanded by remember { mutableStateOf(false) }
    val missions = remember(alarm.missionsJson) { MissionRunner.parseMissions(alarm.missionsJson) }
    val repeatSummary = remember(alarm.repeatDaysBitmask, alarm.skipNextOccurrence) {
        formatRepeatSummary(alarm.repeatDaysBitmask, alarm.skipNextOccurrence)
    }
    val timeUntilText = remember(
        alarm.isEnabled,
        alarm.hour,
        alarm.minute,
        alarm.repeatDaysBitmask,
        alarm.skipNextOccurrence,
        now
    ) {
        if (alarm.isEnabled) NextAlarmCalculator.formatTimeUntil(alarm, now) else null
    }
    val formattedTime = remember(alarm.hour, alarm.minute, use24Hour) {
        formatAlarmTime(alarm.hour, alarm.minute, use24Hour)
    }

    val interactionSource = remember { MutableInteractionSource() }
    val fillAlpha by animateFloatAsState(
        targetValue = if (alarm.isEnabled) 0.66f else 0.38f,
        animationSpec = FalarmyMotion.SnappyFloatSpring,
        label = "alarmCardGlassAlpha"
    )
    val timeColor by animateColorAsState(
        targetValue = if (alarm.isEnabled) {
            MaterialTheme.colorScheme.onSurface
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.50f)
        },
        animationSpec = FalarmyMotion.ColorCrossfadeTween,
        label = "alarmTimeColor"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .snappyPressScale(interactionSource, pressedScale = 0.96f)
            .frostedGlass(
                shape = RoundedCornerShape(28.dp),
                fillAlpha = fillAlpha,
                shadowElevation = 0.dp,
                borderWidth = 1.dp
            )
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = formattedTime,
                    style = TextStyle(
                        fontSize = 42.sp,
                        fontWeight = FontWeight.Light,
                        letterSpacing = (-1.2).sp,
                        color = timeColor,
                        fontFeatureSettings = "tnum"
                    )
                )
                val subtitle = buildString {
                    append(repeatSummary)
                    if (alarm.label.isNotBlank()) {
                        append(" · ")
                        append(alarm.label)
                    }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (alarm.customMessage.isNotBlank() || !alarm.coverPhotoPath.isNullOrBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        if (!alarm.coverPhotoPath.isNullOrBlank()) {
                            Icon(
                                imageVector = Icons.Outlined.Image,
                                contentDescription = "Has cover photo",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        if (alarm.customMessage.isNotBlank()) {
                            Text(
                                text = alarm.customMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                if (snoozeRemainingMillis != null) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.90f),
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "Snoozed · ${TimerEngine.formatDuration(snoozeRemainingMillis)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                } else if (timeUntilText != null) {
                    Text(
                        text = timeUntilText,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
                if (missions.isNotEmpty()) {
                    val missionSummary = missions.joinToString(" → ") { m ->
                        when (m) {
                            is MissionConfig.Math -> "Math (${m.problemCount})"
                            is MissionConfig.StepCount -> "${m.targetSteps} Steps"
                            is MissionConfig.Nfc -> "NFC"
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f),
                        modifier = Modifier.padding(top = 6.dp)
                    ) {
                        Text(
                            text = missionSummary,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(
                            imageVector = Icons.Outlined.MoreVert,
                            contentDescription = "More options",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Duplicate") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.ContentCopy,
                                    contentDescription = null
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onDuplicate()
                            }
                        )
                        if (alarm.repeatDaysBitmask != 0) {
                            DropdownMenuItem(
                                enabled = !isSnoozed,
                                text = {
                                    Text(if (alarm.skipNextOccurrence) "Resume next" else "Skip next")
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Outlined.SkipNext,
                                        contentDescription = null
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onToggleSkipNext()
                                }
                            )
                        }
                        DropdownMenuItem(
                            enabled = !isSnoozed,
                            text = {
                                Text(
                                    "Delete",
                                    color = if (isSnoozed) {
                                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                                    } else {
                                        MaterialTheme.colorScheme.error
                                    }
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = null,
                                    tint = if (isSnoozed) {
                                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                                    } else {
                                        MaterialTheme.colorScheme.error
                                    }
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onDelete()
                            }
                        )
                    }
                }
                Switch(
                    checked = if (isSnoozed) true else alarm.isEnabled,
                    enabled = !isSnoozed,
                    onCheckedChange = onToggle
                )
            }
        }
    }
}

private fun formatAlarmTime(hour: Int, minute: Int, use24Hour: Boolean): String {
    return if (use24Hour) {
        String.format("%02d:%02d", hour, minute)
    } else {
        val hour12 = when {
            hour == 0 -> 12
            hour > 12 -> hour - 12
            else -> hour
        }
        val period = if (hour < 12) "AM" else "PM"
        String.format("%02d:%02d %s", hour12, minute, period)
    }
}

internal fun findNextAvailableAlarmTime(
    baseHour: Int,
    baseMinute: Int,
    existingAlarms: List<AlarmEntity>
): Pair<Int, Int> {
    val taken = existingAlarms.mapTo(HashSet()) { it.hour to it.minute }
    val baseTotal = baseHour * 60 + baseMinute
    for (offset in 5 until 1440 step 5) {
        val candidate = (baseTotal + offset) % 1440
        val hour = candidate / 60
        val minute = candidate % 60
        if ((hour to minute) !in taken) return hour to minute
    }
    for (offset in 1 until 1440) {
        val candidate = (baseTotal + offset) % 1440
        val hour = candidate / 60
        val minute = candidate % 60
        if ((hour to minute) !in taken) return hour to minute
    }
    val fallback = (baseTotal + 5) % 1440
    return (fallback / 60) to (fallback % 60)
}

private fun formatRepeatSummary(bitmask: Int, skipNext: Boolean): String {
    if (bitmask == 0) return "One-time"
    if (bitmask == 0b1111111) return if (skipNext) "Every day (Skip next)" else "Every day"
    val names = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    val active = names.filterIndexed { index, _ -> (bitmask and (1 shl index)) != 0 }
    val base = active.joinToString(", ")
    return if (skipNext) "$base (Skip next)" else base
}

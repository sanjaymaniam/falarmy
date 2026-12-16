package com.foss.clock.ui.alarm

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Shield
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.foss.clock.app.ClockApplication
import com.foss.clock.data.db.AlarmEntity
import com.foss.clock.domain.alarm.NextAlarmCalculator
import com.foss.clock.domain.alarm.PreflightChecker
import com.foss.clock.domain.alarm.PreflightStatus
import com.foss.clock.domain.mission.MissionConfig
import com.foss.clock.domain.mission.MissionRunner
import com.foss.clock.ui.theme.DestructiveRed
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
    val use24Hour by container.userPreferences.use24HourFormat.collectAsStateWithLifecycle(initialValue = false)
    val scope = rememberCoroutineScope()
    val hasEnabledAlarms = alarms.any { it.isEnabled }
    var now by remember { mutableStateOf(ZonedDateTime.now()) }
    LaunchedEffect(hasEnabledAlarms) {
        if (!hasEnabledAlarms) return@LaunchedEffect
        now = ZonedDateTime.now()
        while (true) {
            delay(1_000L)
            now = ZonedDateTime.now()
        }
    }

    var showEditor by remember { mutableStateOf(false) }
    var editingAlarm by remember { mutableStateOf<AlarmEntity?>(null) }
    var alarmPendingDelete by remember { mutableStateOf<AlarmEntity?>(null) }
    var showPowerGuardSetup by rememberSaveable { mutableStateOf(false) }
    var dismissedPowerGuardCard by rememberSaveable { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Alarm", fontWeight = FontWeight.SemiBold) },
            windowInsets = WindowInsets(0, 0, 0, 0),
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background,
                titleContentColor = MaterialTheme.colorScheme.onBackground
            ),
            actions = {
                IconButton(
                    onClick = {
                        container.haptics.buttonClick()
                        editingAlarm = null
                        showEditor = true
                    }
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = "Add alarm",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(
                        imageVector = Icons.Outlined.MoreVert,
                        contentDescription = "Settings",
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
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

            if (!preflightStatus.isPowerMenuGuardReady && !dismissedPowerGuardCard) {
                item(key = "power_off_guard_card") {
                    PowerOffGuardCard(
                        onStartSetup = { showPowerGuardSetup = true },
                        onDismiss = { dismissedPowerGuardCard = true }
                    )
                }
            }

            if (alarms.isEmpty()) {
                item(key = "empty_state") {
                    Text(
                        text = "No alarms yet. Tap + to create an alarm with Math or Step Count missions.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                }
            } else {
                items(alarms, key = { it.id }) { alarm ->
                    AlarmCard(
                        alarm = alarm,
                        use24Hour = use24Hour,
                        now = now,
                        onClick = {
                            container.haptics.buttonClick()
                            editingAlarm = alarm
                            showEditor = true
                        },
                        onToggle = { enabled ->
                            container.haptics.buttonClick()
                            scope.launch {
                                alarmDao.setEnabled(alarm.id, enabled)
                                val updated = alarm.copy(isEnabled = enabled)
                                if (enabled) {
                                    container.alarmScheduler.schedule(updated)
                                } else {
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
                            alarmPendingDelete = alarm
                        }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    if (showPowerGuardSetup) {
        PowerOffGuardSetupDialog(
            isReady = preflightStatus.isPowerMenuGuardReady,
            onOpenAccessibility = {
                context.startActivity(PreflightChecker.accessibilitySettingsIntent())
            },
            onOpenAppInfo = {
                context.startActivity(PreflightChecker.appDetailsSettingsIntent(context))
            },
            onDismiss = { showPowerGuardSetup = false }
        )
    }

    alarmPendingDelete?.let { alarm ->
        val formattedTime = formatAlarmTime(alarm.hour, alarm.minute, use24Hour)
        Dialog(onDismissRequest = { alarmPendingDelete = null }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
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
                                .background(DestructiveRed.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Delete,
                                contentDescription = null,
                                tint = DestructiveRed,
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
                                    container.alarmScheduler.cancel(alarm.id)
                                    alarmDao.delete(alarm)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = DestructiveRed,
                                contentColor = Color.White
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Delete")
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        AlarmEditorSheet(
            initialAlarm = editingAlarm,
            haptics = container.haptics,
            onDismiss = { showEditor = false },
            onSave = { saved ->
                showEditor = false
                scope.launch {
                    val id = alarmDao.upsert(saved)
                    val resolved = if (saved.id == 0L) saved.copy(id = id) else saved
                    container.alarmScheduler.schedule(resolved)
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
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.WarningAmber,
                    contentDescription = null,
                    tint = DestructiveRed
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
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DestructiveRed,
                            contentColor = Color.White
                        ),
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
        }
    }
}

@Composable
private fun PowerOffGuardCard(
    onStartSetup: () -> Unit,
    onDismiss: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.Shield,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Power-Off Guard (Optional)",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Blocks the power menu while an alarm is ringing. Sideloaded apps need a 3-step Accessibility setup.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onStartSetup,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Set up Power-Off Guard")
                }
                TextButton(onClick = onDismiss) {
                    Text("Not now", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

private data class GuardSetupStep(
    val title: String,
    val description: String,
    val actionLabel: String
)

private val GuardSetupSteps = listOf(
    GuardSetupStep(
        title = "1. Trigger Restricted Settings prompt",
        description = "Open Accessibility and tap Falarmy Power-Off Guard. Android will show \"App was denied access\" — tap Close and return here.",
        actionLabel = "Open Accessibility"
    ),
    GuardSetupStep(
        title = "2. Allow Restricted Settings in App Info",
        description = "Open App Info, tap the three-dot menu in the top-right corner, and choose Allow restricted settings.",
        actionLabel = "Open App Info"
    ),
    GuardSetupStep(
        title = "3. Turn on Power-Off Guard",
        description = "Return to Accessibility and switch Falarmy Power-Off Guard on.",
        actionLabel = "Open Accessibility"
    )
)

@Composable
private fun PowerOffGuardSetupDialog(
    isReady: Boolean,
    onOpenAccessibility: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onDismiss: () -> Unit
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    var currentStep by rememberSaveable { mutableIntStateOf(0) }
    var launchedStep by rememberSaveable { mutableStateOf<Int?>(null) }

    LaunchedEffect(isReady) {
        if (isReady) {
            onDismiss()
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val pending = launchedStep
                if (pending != null) {
                    currentStep = minOf(pending + 1, GuardSetupSteps.lastIndex)
                    launchedStep = null
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Enable Power-Off Guard",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Android blocks Accessibility for sideloaded apps until you unlock Restricted Settings. Tap any step below to jump directly.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    GuardSetupSteps.forEachIndexed { index, step ->
                        val isActive = index == currentStep
                        val isCompleted = index < currentStep
                        val containerColor = if (isActive) {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        } else {
                            MaterialTheme.colorScheme.background
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(containerColor)
                                .clickable { currentStep = index }
                                .padding(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (isCompleted) {
                                    Icon(
                                        imageVector = Icons.Outlined.CheckCircle,
                                        contentDescription = "Completed",
                                        tint = Color(0xFF2E9E5B),
                                        modifier = Modifier.size(18.dp)
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isActive) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.outline
                                                }
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${index + 1}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isActive) {
                                                MaterialTheme.colorScheme.onPrimary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                Text(
                                    text = step.title,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isActive || isCompleted) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            if (isActive) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = step.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Button(
                                    onClick = {
                                        launchedStep = index
                                        if (index == 1) {
                                            onOpenAppInfo()
                                        } else {
                                            onOpenAccessibility()
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(step.actionLabel)
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Close", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun AlarmCard(
    alarm: AlarmEntity,
    use24Hour: Boolean,
    now: ZonedDateTime,
    onClick: () -> Unit,
    onToggle: (Boolean) -> Unit,
    onDuplicate: () -> Unit,
    onToggleSkipNext: () -> Unit,
    onDelete: () -> Unit
) {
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

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = formattedTime,
                    style = TextStyle(
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (alarm.isEnabled) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                        },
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
                if (timeUntilText != null) {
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
                    Text(
                        text = missionSummary,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 4.dp)
                    )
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
                            text = { Text("Delete", color = DestructiveRed) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = null,
                                    tint = DestructiveRed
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
                    checked = alarm.isEnabled,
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

package com.foss.clock.ui.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BrightnessAuto
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.foss.clock.BuildConfig
import com.foss.clock.app.ClockApplication
import com.foss.clock.data.db.AlarmEntity
import com.foss.clock.domain.alarm.BundledAlarmSounds
import com.foss.clock.domain.alarm.PreflightChecker
import com.foss.clock.ui.theme.AccentPreset
import com.foss.clock.ui.theme.FalarmyMotion
import com.foss.clock.ui.theme.ThemeMode
import com.foss.clock.ui.theme.frostedGlass
import com.foss.clock.ui.theme.snappyPressScale
import java.time.LocalTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class SettingsTab(val label: String) {
    GENERAL("General"),
    ALARM("Alarm"),
    TIMER("Timer")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val container = (context.applicationContext as ClockApplication).container
    val prefs = container.userPreferences
    val alarmDao = container.database.alarmDao()
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val lifecycleOwner = LocalLifecycleOwner.current
    var preflightStatus by remember { mutableStateOf(PreflightChecker.check(context)) }
    var showPowerGuardSetup by rememberSaveable { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                preflightStatus = PreflightChecker.check(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val accentName by prefs.accentColorName.collectAsStateWithLifecycle(initialValue = "OCHRE")
    val selectedAccent = AccentPreset.fromName(accentName)
    val themeModeName by prefs.themeModeName.collectAsStateWithLifecycle(initialValue = "SYSTEM")
    val selectedThemeMode = ThemeMode.fromName(themeModeName)
    val use24Hour by prefs.use24HourFormat.collectAsStateWithLifecycle(initialValue = false)
    val forceSpeaker by prefs.forceSpeakerForAlarms.collectAsStateWithLifecycle(initialValue = true)
    val overrideDndAndSilent by prefs.overrideDndAndSilentMode.collectAsStateWithLifecycle(initialValue = true)
    val showMiniTimer by prefs.showMiniTimer.collectAsStateWithLifecycle(initialValue = true)
    val autoStartPresets by prefs.autoStartPresets.collectAsStateWithLifecycle(initialValue = true)

    var selectedTab by remember { mutableStateOf(SettingsTab.GENERAL) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var showAudioCredits by remember { mutableStateOf(false) }

    val overlayPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        if (Settings.canDrawOverlays(context)) {
            scope.launch { prefs.setShowMiniTimer(true) }
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val json = container.backupManager.exportJson()
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    }
                }
                statusMessage = "Backup exported"
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val raw = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        input.bufferedReader().readText()
                    }
                }
                if (raw != null) {
                    val count = runCatching { container.backupManager.importJson(raw) }.getOrNull()
                    statusMessage = if (count != null) {
                        "Imported $count alarm(s)"
                    } else {
                        "Invalid backup file"
                    }
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.96f),
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.75f)
                .padding(bottom = 24.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                TextButton(onClick = onDismiss) { Text("Done") }
            }

            // Frosted sliding pill tab bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp)
                    .height(44.dp)
                    .frostedGlass(
                        shape = RoundedCornerShape(18.dp),
                        fillAlpha = 0.46f,
                        shadowElevation = 2.dp
                    )
                    .padding(4.dp)
            ) {
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val tabs = SettingsTab.entries
                    val tabWidth = maxWidth / tabs.size
                    val indicatorOffset by animateDpAsState(
                        targetValue = tabWidth * selectedTab.ordinal,
                        animationSpec = FalarmyMotion.SnappyDpSpring,
                        label = "settingsTabIndicator"
                    )
                    Box(
                        modifier = Modifier
                            .offset(x = indicatorOffset)
                            .width(tabWidth)
                            .fillMaxHeight()
                            .frostedGlass(
                                shape = RoundedCornerShape(14.dp),
                                fillAlpha = 0.86f,
                                shadowElevation = 1.dp,
                                accentTint = MaterialTheme.colorScheme.primaryContainer
                            )
                    )
                    Row(modifier = Modifier.fillMaxSize()) {
                        tabs.forEach { tab ->
                            val isSelected = selectedTab == tab
                            val interaction = remember { MutableInteractionSource() }
                            val textColor by animateColorAsState(
                                targetValue = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                animationSpec = FalarmyMotion.ColorCrossfadeTween,
                                label = "settingsTabText"
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .snappyPressScale(interaction, pressedScale = 0.93f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable(
                                        interactionSource = interaction,
                                        indication = null,
                                        onClick = {
                                            container.haptics.buttonClick()
                                            selectedTab = tab
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = textColor
                                )
                            }
                        }
                    }
                }
            }

            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = {
                    val forward = targetState.ordinal > initialState.ordinal
                    (slideInHorizontally(animationSpec = FalarmyMotion.TabSlideInTween) { width ->
                        if (forward) width / 10 else -width / 10
                    } + fadeIn(animationSpec = FalarmyMotion.QuickFadeInTween)) togetherWith
                        (slideOutHorizontally(animationSpec = FalarmyMotion.TabSlideOutTween) { width ->
                            if (forward) -width / 14 else width / 14
                        } + fadeOut(animationSpec = FalarmyMotion.QuickFadeOutTween))
                },
                label = "settingsTabTransition",
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) { currentTab ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                when (currentTab) {
                    SettingsTab.GENERAL -> {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Theme", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Medium)
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .frostedGlass(
                                        shape = RoundedCornerShape(18.dp),
                                        fillAlpha = 0.48f,
                                        shadowElevation = 0.dp
                                    )
                                    .padding(4.dp)
                            ) {
                                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                                    val modes = ThemeMode.entries
                                    val segWidth = maxWidth / modes.size
                                    val segOffset by animateDpAsState(
                                        targetValue = segWidth * selectedThemeMode.ordinal,
                                        animationSpec = FalarmyMotion.SnappyDpSpring,
                                        label = "themeModeIndicator"
                                    )
                                    Box(
                                        modifier = Modifier
                                            .offset(x = segOffset)
                                            .width(segWidth)
                                            .fillMaxHeight()
                                            .frostedGlass(
                                                shape = RoundedCornerShape(14.dp),
                                                fillAlpha = 0.90f,
                                                shadowElevation = 0.dp,
                                                accentTint = MaterialTheme.colorScheme.primary
                                            )
                                    )
                                    Row(modifier = Modifier.fillMaxSize()) {
                                        modes.forEach { mode ->
                                            val isSelected = mode == selectedThemeMode
                                            val interaction = remember { MutableInteractionSource() }
                                            val icon = when (mode) {
                                                ThemeMode.SYSTEM -> Icons.Outlined.BrightnessAuto
                                                ThemeMode.LIGHT -> Icons.Outlined.LightMode
                                                ThemeMode.DARK -> Icons.Outlined.DarkMode
                                            }
                                            val fgColor by animateColorAsState(
                                                targetValue = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                                animationSpec = FalarmyMotion.ColorCrossfadeTween,
                                                label = "themeModeFg"
                                            )
                                            Row(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .fillMaxHeight()
                                                    .snappyPressScale(interaction, pressedScale = 0.93f)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .clickable(
                                                        interactionSource = interaction,
                                                        indication = null,
                                                        onClick = {
                                                            container.haptics.buttonClick()
                                                            scope.launch { prefs.setThemeModeName(mode.name) }
                                                        }
                                                    ),
                                                horizontalArrangement = Arrangement.Center,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = icon,
                                                    contentDescription = null,
                                                    tint = fgColor,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = mode.label,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = fgColor
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Accent Color", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Medium)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                AccentPreset.entries.forEach { preset ->
                                    val isSelected = preset == selectedAccent
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.clickable {
                                            container.haptics.buttonClick()
                                            scope.launch { prefs.setAccentColorName(preset.name) }
                                        }
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (preset == AccentPreset.DYNAMIC) {
                                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                                    } else {
                                                        preset.primary
                                                    }
                                                )
                                                .border(
                                                    width = if (isSelected) 2.5.dp else 1.dp,
                                                    color = if (isSelected) {
                                                        MaterialTheme.colorScheme.onSurface
                                                    } else {
                                                        MaterialTheme.colorScheme.outline
                                                    },
                                                    shape = CircleShape
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (preset == AccentPreset.DYNAMIC) {
                                                Icon(
                                                    imageVector = Icons.Outlined.AutoAwesome,
                                                    contentDescription = preset.label,
                                                    tint = MaterialTheme.colorScheme.onSurface,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            } else if (isSelected) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Check,
                                                    contentDescription = preset.label,
                                                    tint = Color.Black,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = preset.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isSelected) {
                                                MaterialTheme.colorScheme.onSurface
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        SettingsSwitchRow(
                            title = "24-Hour (Airport Time)",
                            subtitle = "Off uses 12-hour AM / PM format",
                            checked = use24Hour,
                            onCheckedChange = { scope.launch { prefs.setUse24HourFormat(it) } }
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedButton(
                                onClick = { exportLauncher.launch("falarmy-backup.json") },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Export JSON")
                            }
                            OutlinedButton(
                                onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Import JSON")
                            }
                        }

                        OutlinedButton(
                            onClick = { showAudioCredits = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Bundled Audio & Artist Credits")
                        }

                        Text(
                            text = "Falarmy v${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp)
                        )
                    }

                    SettingsTab.ALARM -> {
                        OutlinedButton(
                            onClick = {
                                container.haptics.buttonClick()
                                scope.launch {
                                    val triggerAt = System.currentTimeMillis() + 5_000L
                                    val now = LocalTime.now()
                                    val testAlarm = AlarmEntity(
                                        hour = now.hour,
                                        minute = now.minute,
                                        label = "Test Alarm",
                                        gradualRampSeconds = 5,
                                        snoozeMinutes = 1,
                                        maxSnoozeCount = 1,
                                        isEnabled = true
                                    )
                                    val id = alarmDao.upsert(testAlarm)
                                    container.alarmScheduler.schedule(
                                        alarm = testAlarm.copy(id = id),
                                        triggerAtMillis = triggerAt
                                    )
                                    statusMessage = "Test alarm scheduled in 5 seconds"
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.NotificationsActive,
                                contentDescription = null,
                                modifier = Modifier.padding(end = 8.dp)
                            )
                            Text("Test Alarm")
                        }

                        SettingsSwitchRow(
                            title = "Force Speaker for Alarms",
                            subtitle = "Play alarm through phone speaker even with Bluetooth connected",
                            checked = forceSpeaker,
                            onCheckedChange = { scope.launch { prefs.setForceSpeakerForAlarms(it) } }
                        )

                        SettingsSwitchRow(
                            title = "Override DND & Silent Mode",
                            subtitle = "Play alarm sound on top even when Do Not Disturb or Silent mode is active",
                            checked = overrideDndAndSilent,
                            onCheckedChange = { scope.launch { prefs.setOverrideDndAndSilentMode(it) } }
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                        OutlinedButton(
                            onClick = { showPowerGuardSetup = true },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                when {
                                    preflightStatus.hasWriteSecureSettings -> "Power-Off Guard: Auto-Toggle (Banking Safe)"
                                    preflightStatus.isPowerMenuGuardEnabled -> "Power-Off Guard: Enabled (Manual)"
                                    else -> "Power-Off Guard (Optional)"
                                }
                            )
                        }

                        if (preflightStatus.isPowerMenuGuardEnabled && !preflightStatus.hasWriteSecureSettings) {
                            Text(
                                text = "Manual Accessibility is active. Banking and regulated apps may be blocked unless you switch to Auto-Toggle (ADB/Shizuku) or turn it off.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                context.startActivity(
                                    Intent(Settings.ACTION_NFC_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Pixel NFC Unlock Settings")
                        }
                    }

                    SettingsTab.TIMER -> {
                        SettingsSwitchRow(
                            title = "Show Mini Timer",
                            subtitle = "Floating pill when backgrounded while a timer runs",
                            checked = showMiniTimer,
                            onCheckedChange = { enabled ->
                                if (enabled && !Settings.canDrawOverlays(context)) {
                                    overlayPermissionLauncher.launch(
                                        Intent(
                                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                            Uri.parse("package:${context.packageName}")
                                        )
                                    )
                                } else {
                                    scope.launch { prefs.setShowMiniTimer(enabled) }
                                }
                            }
                        )

                        SettingsSwitchRow(
                            title = "Auto-Start Timer Presets",
                            subtitle = "Start countdown immediately when tapping a preset chip",
                            checked = autoStartPresets,
                            onCheckedChange = { scope.launch { prefs.setAutoStartPresets(it) } }
                        )
                    }
                }

                statusMessage?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                    Spacer(modifier = Modifier.height(8.dp))
                }
            }
        }
    }

    if (showAudioCredits) {
        Dialog(onDismissRequest = { showAudioCredits = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .frostedGlass(
                        shape = RoundedCornerShape(30.dp),
                        fillAlpha = 0.88f,
                        shadowElevation = 14.dp
                    )
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Audio Credits",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BundledAlarmSounds.tracks.forEach { track ->
                        Column {
                            Text(
                                text = "${track.title} by ${track.artist}",
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${track.license} · ${track.creditUrl}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(
                        text = "Music promoted by https://www.chosic.com/free-music/all/",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = { showAudioCredits = false },
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) { Text("Close") }
            }
        }
    }

    if (showPowerGuardSetup) {
        PowerOffGuardSetupDialog(
            hasWriteSecureSettings = preflightStatus.hasWriteSecureSettings,
            isAccessibilityEnabled = preflightStatus.isPowerMenuGuardEnabled,
            onCopyAdbCommand = {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(
                    ClipData.newPlainText(
                        "Power-Off Guard ADB command",
                        "adb shell pm grant com.foss.clock android.permission.WRITE_SECURE_SETTINGS"
                    )
                )
                statusMessage = "Copied ADB command to clipboard"
            },
            onOpenAccessibility = {
                context.startActivity(PreflightChecker.accessibilitySettingsIntent())
            },
            onOpenAppInfo = {
                context.startActivity(PreflightChecker.appDetailsSettingsIntent(context))
            },
            onDismiss = { showPowerGuardSetup = false }
        )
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
    hasWriteSecureSettings: Boolean,
    isAccessibilityEnabled: Boolean,
    onCopyAdbCommand: () -> Unit,
    onOpenAccessibility: () -> Unit,
    onOpenAppInfo: () -> Unit,
    onDismiss: () -> Unit
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    var showManualSteps by rememberSaveable { mutableStateOf(false) }
    var currentStep by rememberSaveable { mutableIntStateOf(0) }
    var launchedStep by rememberSaveable { mutableStateOf<Int?>(null) }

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
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Power-Off Guard (Optional)",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Dismisses the power menu while an alarm is ringing. Sideloaded apps with Accessibility enabled during normal use may trigger blocks in banking and regulated apps.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(14.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (hasWriteSecureSettings) {
                            "Auto-Toggle Active (Banking Safe)"
                        } else {
                            "Recommended: Auto-Toggle via ADB or Shizuku"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Grant WRITE_SECURE_SETTINGS once via PC ADB or on-device with Shizuku/LADB so Falarmy enables Accessibility only while an alarm rings:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "adb shell pm grant com.foss.clock android.permission.WRITE_SECURE_SETTINGS",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    OutlinedButton(
                        onClick = onCopyAdbCommand,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier
                                .size(16.dp)
                                .padding(end = 4.dp)
                        )
                        Text("Copy ADB Command")
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                TextButton(
                    onClick = { showManualSteps = !showManualSteps },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        when {
                            showManualSteps -> "Hide Manual Accessibility Setup"
                            isAccessibilityEnabled -> "Manage Manual Accessibility (Enabled)"
                            else -> "Manual Accessibility Setup"
                        }
                    )
                }

                if (showManualSteps) {
                    Spacer(modifier = Modifier.height(6.dp))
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
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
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
            Text(title, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

package com.foss.clock.ui.settings

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.foss.clock.app.ClockApplication
import com.foss.clock.data.db.AlarmEntity
import com.foss.clock.domain.alarm.BundledAlarmSounds
import com.foss.clock.domain.alarm.PreflightChecker
import com.foss.clock.ui.theme.AccentPreset
import com.foss.clock.ui.theme.SurfaceCard
import com.foss.clock.ui.theme.SurfaceElevated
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

    val accentName by prefs.accentColorName.collectAsStateWithLifecycle(initialValue = "LILAC")
    val selectedAccent = AccentPreset.fromName(accentName)
    val use24Hour by prefs.use24HourFormat.collectAsStateWithLifecycle(initialValue = false)
    val forceSpeaker by prefs.forceSpeakerForAlarms.collectAsStateWithLifecycle(initialValue = true)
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
        containerColor = SurfaceCard
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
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
                    color = Color.White
                )
                TextButton(onClick = onDismiss) { Text("Done") }
            }

            PrimaryTabRow(
                selectedTabIndex = selectedTab.ordinal,
                containerColor = SurfaceCard,
                contentColor = Color.White
            ) {
                SettingsTab.entries.forEach { tab ->
                    Tab(
                        selected = selectedTab == tab,
                        onClick = {
                            container.haptics.buttonClick()
                            selectedTab = tab
                        },
                        text = { Text(tab.label) },
                        selectedContentColor = MaterialTheme.colorScheme.primary,
                        unselectedContentColor = Color(0xFF9A9AA6)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (selectedTab) {
                    SettingsTab.GENERAL -> {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Accent Color", color = Color.White, fontWeight = FontWeight.Medium)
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
                                                    if (preset == AccentPreset.DYNAMIC) SurfaceElevated else preset.primary
                                                )
                                                .border(
                                                    width = if (isSelected) 2.5.dp else 1.dp,
                                                    color = if (isSelected) Color.White else Color(0xFF3A3A40),
                                                    shape = CircleShape
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (preset == AccentPreset.DYNAMIC) {
                                                Icon(
                                                    imageVector = Icons.Outlined.AutoAwesome,
                                                    contentDescription = preset.label,
                                                    tint = Color.White,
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
                                            color = if (isSelected) Color.White else Color(0xFF9A9AA6)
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

                        HorizontalDivider(color = Color(0xFF28282E))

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

                        HorizontalDivider(color = Color(0xFF28282E))

                        OutlinedButton(
                            onClick = {
                                context.startActivity(PreflightChecker.accessibilitySettingsIntent())
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            val status = remember { PreflightChecker.check(context) }
                            Text(
                                when {
                                    status.hasWriteSecureSettings -> "Power-Off Guard: Auto-Toggle (GPay Safe)"
                                    status.isPowerMenuGuardEnabled -> "Power-Off Guard: Enabled (Accessibility)"
                                    else -> "Enable Power-Off Guard (Accessibility)"
                                }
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

    if (showAudioCredits) {
        AlertDialog(
            onDismissRequest = { showAudioCredits = false },
            title = { Text("Audio Credits") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BundledAlarmSounds.tracks.forEach { track ->
                        Column {
                            Text(
                                text = "${track.title} by ${track.artist}",
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White
                            )
                            Text(
                                text = "${track.license} · ${track.creditUrl}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFB8B8C2)
                            )
                        }
                    }
                    Text(
                        text = "Music promoted by https://www.chosic.com/free-music/all/",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF9A9AA6)
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showAudioCredits = false }) { Text("Close") }
            }
        )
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
            Text(title, color = Color.White, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Color(0xFF9A9AA6))
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

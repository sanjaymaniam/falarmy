package com.foss.clock.ui.alarm

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.core.content.ContextCompat
import com.foss.clock.data.db.AlarmEntity
import com.foss.clock.domain.mission.Difficulty
import com.foss.clock.domain.mission.MissionConfig
import com.foss.clock.domain.mission.MissionRunner
import com.foss.clock.ui.theme.PixelHaptics
import com.foss.clock.ui.theme.SurfaceCard
import com.foss.clock.ui.theme.SurfaceElevated
import kotlin.math.roundToInt

private val DAY_LABELS = listOf("M", "T", "W", "T", "F", "S", "S")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmEditorSheet(
    initialAlarm: AlarmEntity?,
    haptics: PixelHaptics,
    onDismiss: () -> Unit,
    onSave: (AlarmEntity) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var hour by remember { mutableIntStateOf(initialAlarm?.hour ?: 7) }
    var minute by remember { mutableIntStateOf(initialAlarm?.minute ?: 0) }
    var repeatMask by remember { mutableIntStateOf(initialAlarm?.repeatDaysBitmask ?: 0) }
    var skipNext by remember { mutableStateOf(initialAlarm?.skipNextOccurrence ?: false) }
    var label by remember { mutableStateOf(initialAlarm?.label ?: "") }
    var ringtoneUri by remember { mutableStateOf(initialAlarm?.ringtoneUri) }
    var volumePercent by remember { mutableIntStateOf(initialAlarm?.volumePercent ?: 85) }
    var gradualRampSeconds by remember { mutableIntStateOf(initialAlarm?.gradualRampSeconds ?: 30) }
    var vibrate by remember { mutableStateOf(initialAlarm?.vibrate ?: true) }
    var snoozeMinutes by remember { mutableIntStateOf(initialAlarm?.snoozeMinutes ?: 5) }
    var maxSnoozeCount by remember { mutableIntStateOf(initialAlarm?.maxSnoozeCount ?: 0) }
    var wakeUpCheckMinutes by remember { mutableStateOf(initialAlarm?.wakeUpCheckMinutes) }
    var showNfcRegister by remember { mutableStateOf(false) }
    var editingNfcIndex by remember { mutableStateOf<Int?>(null) }

    val missions = remember {
        mutableStateListOf<MissionConfig>().apply {
            initialAlarm?.let { addAll(MissionRunner.parseMissions(it.missionsJson)) }
        }
    }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            ringtoneUri = uri.toString()
        }
    }

    val activityRecognitionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            missions.add(MissionConfig.StepCount(targetSteps = 30))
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDismiss) { Text("Cancel") }
                Text(
                    text = if (initialAlarm == null) "New Alarm" else "Edit Alarm",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
                Button(
                    onClick = {
                        haptics.buttonClick()
                        val entity = AlarmEntity(
                            id = initialAlarm?.id ?: 0L,
                            hour = hour,
                            minute = minute,
                            repeatDaysBitmask = repeatMask,
                            isEnabled = true,
                            skipNextOccurrence = if (repeatMask == 0) false else skipNext,
                            label = label.trim(),
                            ringtoneUri = ringtoneUri,
                            volumePercent = volumePercent,
                            gradualRampSeconds = gradualRampSeconds,
                            vibrate = vibrate,
                            snoozeMinutes = snoozeMinutes,
                            maxSnoozeCount = maxSnoozeCount,
                            wakeUpCheckMinutes = wakeUpCheckMinutes,
                            missionsJson = MissionRunner.encodeMissions(missions.toList())
                        )
                        onSave(entity)
                    }
                ) {
                    Text("Save")
                }
            }

            // Time selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TimeStepperColumn(
                    value = hour,
                    onIncrement = {
                        haptics.wheelTick()
                        hour = (hour + 1) % 24
                    },
                    onDecrement = {
                        haptics.wheelTick()
                        hour = (hour + 23) % 24
                    }
                )
                Text(
                    text = ":",
                    style = TextStyle(fontSize = 48.sp, fontWeight = FontWeight.Bold, color = Color.White),
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
                TimeStepperColumn(
                    value = minute,
                    onIncrement = {
                        haptics.wheelTick()
                        minute = (minute + 1) % 60
                    },
                    onDecrement = {
                        haptics.wheelTick()
                        minute = (minute + 59) % 60
                    }
                )
            }

            // Weekday repeat chips (Mon..Sun)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                DAY_LABELS.forEachIndexed { index, dayChar ->
                    val selected = (repeatMask and (1 shl index)) != 0
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(
                                if (selected) MaterialTheme.colorScheme.primary else SurfaceElevated
                            )
                            .clickable {
                                haptics.buttonClick()
                                repeatMask = repeatMask xor (1 shl index)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = dayChar,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else Color.White,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            if (repeatMask != 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Skip next occurrence", color = Color.White)
                    Switch(
                        checked = skipNext,
                        onCheckedChange = { skipNext = it }
                    )
                }
            }

            OutlinedTextField(
                value = label,
                onValueChange = { label = it },
                label = { Text("Label") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // Sound & Volume
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.MusicNote, contentDescription = null, tint = Color.White)
                    Text(
                        text = if (ringtoneUri == null) "Default Alarm Sound" else "Custom Audio File",
                        color = Color.White,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
                Row {
                    if (ringtoneUri != null) {
                        TextButton(onClick = { ringtoneUri = null }) { Text("Reset") }
                    }
                    OutlinedButton(onClick = { audioPickerLauncher.launch(arrayOf("audio/*")) }) {
                        Text("Pick Audio")
                    }
                }
            }

            Column {
                Text("Volume: $volumePercent%", color = Color.White)
                Slider(
                    value = volumePercent.toFloat(),
                    onValueChange = { volumePercent = it.roundToInt() },
                    valueRange = 10f..100f
                )
            }

            Column {
                Text("Gradual ramp: ${gradualRampSeconds}s", color = Color.White)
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
                Text("Vibrate", color = Color.White)
                Switch(checked = vibrate, onCheckedChange = { vibrate = it })
            }

            // Snooze settings
            Column {
                Text(
                    text = if (maxSnoozeCount == 0) "Snooze: Disabled" else "Snooze: ${snoozeMinutes}m (max $maxSnoozeCount×)",
                    color = Color.White
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(0, 1, 3, 5).forEach { count ->
                        FilterChip(
                            selected = maxSnoozeCount == count,
                            onClick = {
                                haptics.buttonClick()
                                maxSnoozeCount = count
                            },
                            label = { Text(if (count == 0) "Off" else "${count}×") }
                        )
                    }
                }
                if (maxSnoozeCount > 0) {
                    Slider(
                        value = snoozeMinutes.toFloat(),
                        onValueChange = { snoozeMinutes = it.roundToInt() },
                        valueRange = 1f..30f
                    )
                }
            }

            // Wake-Up Check
            Column {
                Text(
                    text = if (wakeUpCheckMinutes == null) "Wake-Up Check: Off" else "Wake-Up Check: ${wakeUpCheckMinutes}m after dismiss",
                    color = Color.White
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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

            // Mission Chain Builder
            Text(
                text = "Missions (${missions.size})",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                fontWeight = FontWeight.SemiBold
            )

            missions.forEachIndexed { idx, mission ->
                MissionConfigRow(
                    index = idx,
                    total = missions.size,
                    mission = mission,
                    onUpdate = { updated -> missions[idx] = updated },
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
}

@Composable
private fun TimeStepperColumn(
    value: Int,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(onClick = onIncrement) {
            Icon(Icons.Outlined.ArrowUpward, contentDescription = "Increase", tint = Color.White)
        }
        Text(
            text = String.format("%02d", value),
            style = TextStyle(
                fontSize = 48.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                fontFeatureSettings = "tnum"
            )
        )
        IconButton(onClick = onDecrement) {
            Icon(Icons.Outlined.ArrowDownward, contentDescription = "Decrease", tint = Color.White)
        }
    }
}

@Composable
private fun MissionConfigRow(
    index: Int,
    total: Int,
    mission: MissionConfig,
    onUpdate: (MissionConfig) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit,
    onEditNfc: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SurfaceElevated)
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
                color = Color.White,
                fontWeight = FontWeight.Medium
            )
            Row {
                if (index > 0) {
                    IconButton(onClick = onMoveUp, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Outlined.ArrowUpward, contentDescription = "Move up", tint = Color.White)
                    }
                }
                if (index < total - 1) {
                    IconButton(onClick = onMoveDown, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Outlined.ArrowDownward, contentDescription = "Move down", tint = Color.White)
                    }
                }
                IconButton(onClick = onRemove, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Outlined.Close, contentDescription = "Remove", tint = Color(0xFFB8B8C2))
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
                Text("Problems: ${mission.problemCount}", color = Color(0xFFB8B8C2))
                Slider(
                    value = mission.problemCount.toFloat(),
                    onValueChange = { onUpdate(mission.copy(problemCount = it.roundToInt())) },
                    valueRange = 1f..10f
                )
            }
            is MissionConfig.StepCount -> {
                Text("Target steps: ${mission.targetSteps}", color = Color(0xFFB8B8C2))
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
                Text("Tags: $labels", color = Color(0xFFB8B8C2))
                OutlinedButton(onClick = onEditNfc) {
                    Text("Edit NFC Tags")
                }
            }
        }
    }
}

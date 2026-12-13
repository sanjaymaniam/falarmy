package com.foss.clock.ui.timer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.foss.clock.app.ClockApplication
import com.foss.clock.data.db.TimerPresetEntity
import com.foss.clock.service.TimerForegroundService
import com.foss.clock.ui.theme.TrueBlack
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimerScreen(
    onOpenSettings: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val container = (context.applicationContext as ClockApplication).container
    val timerDao = container.database.timerDao()

    val presets by container.presetManager.presets.collectAsStateWithLifecycle(initialValue = emptyList())
    val activeTimers by timerDao.observeActiveTimers().collectAsStateWithLifecycle(initialValue = emptyList())
    val autoStartPresets by container.userPreferences.autoStartPresets.collectAsStateWithLifecycle(initialValue = false)

    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        container.presetManager.ensureDefaultsSeeded()
    }

    var isAddingNewTimer by remember { mutableStateOf(false) }
    var selectedTimerId by remember { mutableStateOf<Long?>(null) }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var editingPreset by remember { mutableStateOf<TimerPresetEntity?>(null) }
    var showPresetDialog by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Timer", fontWeight = FontWeight.SemiBold) },
            windowInsets = WindowInsets(0, 0, 0, 0),
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = TrueBlack,
                titleContentColor = Color.White
            ),
            actions = {
                IconButton(onClick = { showOverflowMenu = true }) {
                    Icon(
                        imageVector = Icons.Outlined.MoreVert,
                        contentDescription = "Timer menu",
                        tint = Color.White
                    )
                }
                DropdownMenu(
                    expanded = showOverflowMenu,
                    onDismissRequest = { showOverflowMenu = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Add preset timer") },
                        onClick = {
                            showOverflowMenu = false
                            editingPreset = null
                            showPresetDialog = true
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Settings") },
                        onClick = {
                            showOverflowMenu = false
                            onOpenSettings()
                        }
                    )
                }
            }
        )

        if (activeTimers.isEmpty() || isAddingNewTimer) {
            TimerSetupScreen(
                presets = presets,
                autoStartPresets = autoStartPresets,
                haptics = container.haptics,
                onStartTimer = { durationMillis, label ->
                    isAddingNewTimer = false
                    TimerForegroundService.startTimer(context, durationMillis, label)
                },
                onEditPreset = { preset ->
                    editingPreset = preset
                    showPresetDialog = true
                },
                onDeletePreset = { preset ->
                    scope.launch { container.presetManager.deletePreset(preset) }
                },
                onCancelAddMode = if (activeTimers.isNotEmpty()) {
                    { isAddingNewTimer = false }
                } else {
                    null
                }
            )
        } else {
            TimerActiveScreen(
                timers = activeTimers,
                selectedTimerId = selectedTimerId,
                haptics = container.haptics,
                onSelectTimer = { selectedTimerId = it },
                onPause = { id ->
                    TimerForegroundService.sendTimerAction(context, TimerForegroundService.ACTION_PAUSE_TIMER, id)
                },
                onResume = { id ->
                    TimerForegroundService.sendTimerAction(context, TimerForegroundService.ACTION_RESUME_TIMER, id)
                },
                onDelete = { id ->
                    TimerForegroundService.sendTimerAction(context, TimerForegroundService.ACTION_DELETE_TIMER, id)
                },
                onAddOneMinute = { id ->
                    TimerForegroundService.sendTimerAction(context, TimerForegroundService.ACTION_ADD_ONE_MINUTE, id)
                },
                onRename = { id, label ->
                    TimerForegroundService.sendTimerAction(context, TimerForegroundService.ACTION_RENAME_TIMER, id, label)
                },
                onAddNewTimer = { isAddingNewTimer = true }
            )
        }
    }

    if (showPresetDialog) {
        PresetEditorDialog(
            initial = editingPreset,
            onDismiss = { showPresetDialog = false },
            onSave = { preset ->
                showPresetDialog = false
                scope.launch { container.presetManager.savePreset(preset) }
            }
        )
    }
}

@Composable
private fun PresetEditorDialog(
    initial: TimerPresetEntity?,
    onDismiss: () -> Unit,
    onSave: (TimerPresetEntity) -> Unit
) {
    val initSec = ((initial?.durationMillis ?: 300_000L) / 1000L).toInt()
    var label by remember { mutableStateOf(initial?.label ?: "") }
    var hours by remember { mutableStateOf((initSec / 3600).toString()) }
    var minutes by remember { mutableStateOf(((initSec % 3600) / 60).toString()) }
    var seconds by remember { mutableStateOf((initSec % 60).toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Preset Timer" else "Edit Preset Timer") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("Label (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = hours,
                        onValueChange = { if (it.length <= 2) hours = it.filter(Char::isDigit) },
                        label = { Text("H") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = minutes,
                        onValueChange = { if (it.length <= 2) minutes = it.filter(Char::isDigit) },
                        label = { Text("M") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = seconds,
                        onValueChange = { if (it.length <= 2) seconds = it.filter(Char::isDigit) },
                        label = { Text("S") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val h = (hours.toIntOrNull() ?: 0).coerceIn(0, 99)
                    val m = (minutes.toIntOrNull() ?: 0).coerceIn(0, 59)
                    val s = (seconds.toIntOrNull() ?: 0).coerceIn(0, 59)
                    val totalMs = ((h * 3600L) + (m * 60L) + s) * 1000L
                    if (totalMs > 0L) {
                        onSave(
                            TimerPresetEntity(
                                id = initial?.id ?: 0L,
                                label = label.trim(),
                                durationMillis = totalMs,
                                sortOrder = initial?.sortOrder ?: 0
                            )
                        )
                    }
                }
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

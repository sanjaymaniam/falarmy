package com.foss.clock.ui.timer

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.foss.clock.app.ClockApplication
import com.foss.clock.data.db.TimerPresetEntity
import com.foss.clock.service.TimerForegroundService
import com.foss.clock.ui.common.rememberTwoDigitFieldState
import com.foss.clock.ui.theme.FalarmyMotion
import com.foss.clock.ui.theme.frostedGlass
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
    val autoStartPresets by container.userPreferences.autoStartPresets.collectAsStateWithLifecycle(initialValue = true)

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
            title = {
                Text(
                    text = "Timer",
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
                IconButton(onClick = { showOverflowMenu = true }) {
                    Icon(
                        imageVector = Icons.Outlined.MoreVert,
                        contentDescription = "Timer menu",
                        tint = MaterialTheme.colorScheme.onBackground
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

        val showSetup = activeTimers.isEmpty() || isAddingNewTimer
        AnimatedContent(
            targetState = showSetup,
            transitionSpec = {
                (fadeIn(animationSpec = FalarmyMotion.QuickFadeInTween) +
                    scaleIn(initialScale = 0.96f, animationSpec = FalarmyMotion.SnappyFloatSpring)) togetherWith
                    fadeOut(animationSpec = FalarmyMotion.QuickFadeOutTween)
            },
            label = "timerModeTransition",
            modifier = Modifier.weight(1f)
        ) { inSetup ->
            if (inSetup) {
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
    var hours by remember { mutableStateOf(String.format("%02d", (initSec / 3600).coerceIn(0, 99))) }
    var minutes by remember { mutableStateOf(String.format("%02d", (initSec % 3600) / 60)) }
    var seconds by remember { mutableStateOf(String.format("%02d", initSec % 60)) }

    val hourFocus = remember { FocusRequester() }
    val minuteFocus = remember { FocusRequester() }
    val secondFocus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .frostedGlass(
                    shape = RoundedCornerShape(28.dp),
                    fillAlpha = 0.88f,
                    shadowElevation = 10.dp
                )
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (initial == null) "Add Preset Timer" else "Edit Preset Timer",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            OutlinedTextField(
                value = label,
                onValueChange = { label = it },
                label = { Text("Label (optional)") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TwoDigitPresetField(
                    value = hours,
                    label = "H",
                    maxValue = 99,
                    imeAction = ImeAction.Next,
                    focusRequester = hourFocus,
                    onValueChange = { hours = it },
                    onAdvance = { minuteFocus.requestFocus() },
                    modifier = Modifier.weight(1f)
                )
                TwoDigitPresetField(
                    value = minutes,
                    label = "M",
                    maxValue = 59,
                    imeAction = ImeAction.Next,
                    focusRequester = minuteFocus,
                    onValueChange = { minutes = it },
                    onAdvance = { secondFocus.requestFocus() },
                    modifier = Modifier.weight(1f)
                )
                TwoDigitPresetField(
                    value = seconds,
                    label = "S",
                    maxValue = 59,
                    imeAction = ImeAction.Done,
                    focusRequester = secondFocus,
                    onValueChange = { seconds = it },
                    onAdvance = { focusManager.clearFocus() },
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(onClick = onDismiss) { Text("Cancel") }
                Button(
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
            }
        }
    }
}

@Composable
private fun TwoDigitPresetField(
    value: String,
    label: String,
    maxValue: Int,
    imeAction: ImeAction,
    focusRequester: FocusRequester,
    onValueChange: (String) -> Unit,
    onAdvance: () -> Unit,
    modifier: Modifier = Modifier
) {
    val fieldState = rememberTwoDigitFieldState(value)

    OutlinedTextField(
        value = fieldState.textFieldValue,
        onValueChange = { newTfv ->
            fieldState.onValueChange(
                newTfv = newTfv,
                maxValue = maxValue,
                onCommit = onValueChange,
                onAutoAdvance = onAdvance
            )
        },
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Number,
            imeAction = imeAction
        ),
        keyboardActions = KeyboardActions(
            onNext = { onAdvance() },
            onDone = { onAdvance() }
        ),
        modifier = modifier
            .focusRequester(focusRequester)
            .onFocusChanged { focusState ->
                fieldState.onFocusChanged(
                    focused = focusState.isFocused,
                    minValue = 0,
                    maxValue = maxValue,
                    fallbackValue = 0,
                    onCommit = onValueChange
                )
            }
    )
}

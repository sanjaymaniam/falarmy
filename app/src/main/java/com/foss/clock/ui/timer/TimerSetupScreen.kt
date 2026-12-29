package com.foss.clock.ui.timer

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Backspace
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.ui.window.Dialog
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.foss.clock.data.db.TimerPresetEntity
import com.foss.clock.domain.timer.TimerEngine
import com.foss.clock.ui.common.MicrowaveTimeState
import com.foss.clock.ui.theme.FalarmyButtons
import com.foss.clock.ui.theme.FalarmyConfirmDialog
import com.foss.clock.ui.theme.PixelHaptics
import com.foss.clock.ui.theme.frostedGlass
import com.foss.clock.ui.theme.snappyPressScale
import androidx.compose.foundation.interaction.MutableInteractionSource
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TimerSetupScreen(
    presets: List<TimerPresetEntity>,
    autoStartPresets: Boolean,
    haptics: PixelHaptics,
    onStartTimer: (durationMillis: Long, label: String) -> Unit,
    onEditPreset: (TimerPresetEntity) -> Unit,
    onDeletePreset: (TimerPresetEntity) -> Unit,
    onCancelAddMode: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var hours by remember { mutableIntStateOf(0) }
    var minutes by remember { mutableIntStateOf(10) }
    var seconds by remember { mutableIntStateOf(0) }
    var showDirectEntry by remember { mutableStateOf(false) }
    var longPressedPreset by remember { mutableStateOf<TimerPresetEntity?>(null) }

    val totalMillis = ((hours * 3600L) + (minutes * 60L) + seconds) * 1000L

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Spacer(modifier = Modifier.height(8.dp))

        // 3-Column Infinite Wheel Picker in a frosted glass card with center selection lens
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .frostedGlass(
                    shape = RoundedCornerShape(32.dp),
                    fillAlpha = 0.62f,
                    shadowElevation = 6.dp,
                    borderWidth = 1.dp
                )
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 22.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text("Hours", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(88.dp), textAlign = TextAlign.Center)
                    Spacer(modifier = Modifier.width(16.dp))
                    Text("Minutes", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(88.dp), textAlign = TextAlign.Center)
                    Spacer(modifier = Modifier.width(16.dp))
                    Text("Seconds", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(88.dp), textAlign = TextAlign.Center)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    // Subtle frosted selection lens behind the active center row
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp)
                            .height(64.dp)
                            .frostedGlass(
                                shape = RoundedCornerShape(20.dp),
                                fillAlpha = 0.50f,
                                shadowElevation = 0.dp,
                                borderWidth = 1.dp
                            )
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        WheelColumn(
                            value = hours,
                            rangeSize = 100,
                            haptics = haptics,
                            onValueChange = { hours = it },
                            onCenterClick = { showDirectEntry = true }
                        )
                        Text(
                            text = ":",
                            style = TextStyle(fontSize = 40.sp, fontWeight = FontWeight.ExtraLight, color = MaterialTheme.colorScheme.onSurfaceVariant),
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        WheelColumn(
                            value = minutes,
                            rangeSize = 60,
                            haptics = haptics,
                            onValueChange = { minutes = it },
                            onCenterClick = { showDirectEntry = true }
                        )
                        Text(
                            text = ":",
                            style = TextStyle(fontSize = 40.sp, fontWeight = FontWeight.ExtraLight, color = MaterialTheme.colorScheme.onSurfaceVariant),
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        WheelColumn(
                            value = seconds,
                            rangeSize = 60,
                            haptics = haptics,
                            onValueChange = { seconds = it },
                            onCenterClick = { showDirectEntry = true }
                        )
                    }
                }
            }
        }

        // Circular Preset Chips (84dp diameter)
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
            contentPadding = PaddingValues(horizontal = 8.dp)
        ) {
            items(presets, key = { it.id }) { preset ->
                val presetInteraction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .snappyPressScale(presetInteraction, pressedScale = 0.90f)
                        .frostedGlass(
                            shape = CircleShape,
                            fillAlpha = 0.64f,
                            shadowElevation = 4.dp,
                            borderWidth = 1.dp
                        )
                        .combinedClickable(
                            interactionSource = presetInteraction,
                            indication = null,
                            onClick = {
                                haptics.buttonClick()
                                val totalSec = (preset.durationMillis / 1000L).toInt()
                                hours = (totalSec / 3600).coerceIn(0, 99)
                                minutes = (totalSec % 3600) / 60
                                seconds = totalSec % 60
                                if (autoStartPresets && preset.durationMillis > 0L) {
                                    onStartTimer(preset.durationMillis, preset.label)
                                }
                            },
                            onLongClick = {
                                haptics.buttonClick()
                                longPressedPreset = preset
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 6.dp)
                    ) {
                        if (preset.label.isNotBlank()) {
                            Text(
                                text = preset.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = TimerEngine.formatFullHms(preset.durationMillis),
                            style = TextStyle(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontFeatureSettings = "tnum"
                            )
                        )
                    }
                }
            }
        }

        // Start Pill Button (+ optional Cancel when adding a second timer)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally)
        ) {
            if (onCancelAddMode != null) {
                Button(
                    onClick = onCancelAddMode,
                    modifier = Modifier
                        .width(120.dp)
                        .height(56.dp),
                    shape = RoundedCornerShape(28.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    )
                ) {
                    Text("Cancel", style = MaterialTheme.typography.titleMedium)
                }
            }

            Button(
                onClick = {
                    haptics.buttonClick()
                    onStartTimer(totalMillis, "")
                },
                enabled = totalMillis > 0L,
                modifier = Modifier
                    .width(160.dp)
                    .height(56.dp),
                shape = RoundedCornerShape(28.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text(
                    text = "Start",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }

    if (showDirectEntry) {
        DirectTimeEntryDialog(
            initialHours = hours,
            initialMinutes = minutes,
            initialSeconds = seconds,
            haptics = haptics,
            onDismiss = { showDirectEntry = false },
            onConfirm = { h, m, s ->
                hours = h
                minutes = m
                seconds = s
                showDirectEntry = false
            }
        )
    }

    longPressedPreset?.let { preset ->
        FalarmyConfirmDialog(
            title = preset.label.ifBlank { TimerEngine.formatFullHms(preset.durationMillis) },
            message = "Edit or delete this preset timer?",
            confirmLabel = "Edit",
            dismissLabel = "Delete",
            icon = Icons.Outlined.Timer,
            isDestructiveConfirm = false,
            isDestructiveDismiss = true,
            onConfirm = {
                longPressedPreset = null
                onEditPreset(preset)
            },
            onDismiss = { longPressedPreset = null },
            onDismissButtonClick = {
                longPressedPreset = null
                onDeletePreset(preset)
            }
        )
    }
}

@Composable
private fun WheelColumn(
    value: Int,
    rangeSize: Int,
    haptics: PixelHaptics,
    onValueChange: (Int) -> Unit,
    onCenterClick: () -> Unit
) {
    val itemHeightDp = 64.dp
    val totalVirtualItems = rangeSize * 1000
    val middleBase = (totalVirtualItems / 2) - ((totalVirtualItems / 2) % rangeSize)

    val listState = rememberLazyListState(initialFirstVisibleItemIndex = middleBase + value - 1)
    val flingBehavior = rememberSnapFlingBehavior(lazyListState = listState)

    val centerIndex by remember {
        derivedStateOf {
            // Item at index + 1 is the center of the 3-row viewport
            listState.firstVisibleItemIndex + 1
        }
    }

    var lastTickValue by remember { mutableIntStateOf(value) }

    // Sync external value changes (e.g. preset tap or direct entry) without fighting user scroll
    LaunchedEffect(value) {
        val currentCenterValue = (listState.firstVisibleItemIndex + 1) % rangeSize
        if (currentCenterValue != value && !listState.isScrollInProgress) {
            lastTickValue = value
            val targetFirstVisible = (listState.firstVisibleItemIndex + 1) - currentCenterValue + value - 1
            listState.scrollToItem(targetFirstVisible)
        }
    }

    LaunchedEffect(centerIndex) {
        val snappedValue = centerIndex % rangeSize
        if (snappedValue != lastTickValue) {
            lastTickValue = snappedValue
            haptics.wheelTick()
            onValueChange(snappedValue)
        }
    }

    LazyColumn(
        state = listState,
        flingBehavior = flingBehavior,
        modifier = Modifier
            .width(88.dp)
            .height(itemHeightDp * 3),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        items(totalVirtualItems) { index ->
            val digit = index % rangeSize
            val isCenter = index == centerIndex
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(itemHeightDp)
                    .clickable(enabled = isCenter, onClick = onCenterClick),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = String.format("%02d", digit),
                    style = TextStyle(
                        fontSize = if (isCenter) 50.sp else 32.sp,
                        fontWeight = if (isCenter) FontWeight.Light else FontWeight.ExtraLight,
                        letterSpacing = (-1.0).sp,
                        color = if (isCenter) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.30f)
                        },
                        fontFeatureSettings = "tnum"
                    )
                )
            }
        }
    }
}

@Composable
private fun DirectTimeEntryDialog(
    initialHours: Int,
    initialMinutes: Int,
    initialSeconds: Int,
    haptics: PixelHaptics,
    onDismiss: () -> Unit,
    onConfirm: (Int, Int, Int) -> Unit
) {
    var state by remember {
        mutableStateOf(MicrowaveTimeState.fromHms(initialHours, initialMinutes, initialSeconds))
    }
    val (h, m, s) = state.rawHms()
    val readoutColor = if (state.hasEdited) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .frostedGlass(
                    shape = RoundedCornerShape(30.dp),
                    fillAlpha = 0.88f,
                    shadowElevation = 14.dp
                )
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Enter Duration",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.Bottom
                ) {
                    KeypadUnitReadout(value = h, unit = "h", color = readoutColor)
                    Text(
                        text = " : ",
                        style = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.Bold, color = readoutColor)
                    )
                    KeypadUnitReadout(value = m, unit = "m", color = readoutColor)
                    Text(
                        text = " : ",
                        style = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.Bold, color = readoutColor)
                    )
                    KeypadUnitReadout(value = s, unit = "s", color = readoutColor)
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        listOf(1, 2, 3),
                        listOf(4, 5, 6),
                        listOf(7, 8, 9)
                    ).forEach { rowDigits ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            rowDigits.forEach { digit ->
                                KeypadDigitButton(
                                    label = digit.toString(),
                                    onClick = {
                                        haptics.buttonClick()
                                        state = state.appendDigit(digit)
                                    }
                                )
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .clickable {
                                    haptics.buttonClick()
                                    state = state.clear()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "CLR",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        KeypadDigitButton(
                            label = "0",
                            onClick = {
                                haptics.buttonClick()
                                state = state.appendDigit(0)
                            }
                        )

                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .clickable {
                                    haptics.buttonClick()
                                    state = state.backspace()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Backspace,
                                contentDescription = "Backspace",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = onDismiss,
                    shape = CircleShape,
                    colors = FalarmyButtons.secondaryColors(),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) { Text("Cancel") }
                Button(
                    onClick = {
                        val (normH, normM, normS) = state.normalizedHms()
                        onConfirm(normH, normM, normS)
                    },
                    shape = CircleShape,
                    colors = FalarmyButtons.primaryColors(),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) { Text("Set") }
            }
        }
    }
}

@Composable
private fun KeypadUnitReadout(
    value: Int,
    unit: String,
    color: Color
) {
    Row(verticalAlignment = Alignment.Bottom) {
        Text(
            text = String.format("%02d", value),
            style = TextStyle(
                fontSize = 32.sp,
                fontWeight = FontWeight.Bold,
                color = color,
                fontFeatureSettings = "tnum"
            )
        )
        Text(
            text = unit,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 2.dp, bottom = 4.dp)
        )
    }
}

@Composable
private fun KeypadDigitButton(
    label: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(64.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = TextStyle(
                fontSize = 24.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                fontFeatureSettings = "tnum"
            )
        )
    }
}

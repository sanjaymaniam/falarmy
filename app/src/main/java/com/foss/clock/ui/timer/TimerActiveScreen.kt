package com.foss.clock.ui.timer

import android.os.SystemClock
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.foss.clock.data.db.ActiveTimerEntity
import com.foss.clock.domain.timer.TimerEngine
import com.foss.clock.ui.theme.FalarmyButtons
import com.foss.clock.ui.theme.FalarmyMotion
import com.foss.clock.ui.theme.PixelHaptics
import com.foss.clock.ui.theme.frostedGlass
import com.foss.clock.ui.theme.snappyPressScale

@Composable
fun TimerActiveScreen(
    timers: List<ActiveTimerEntity>,
    selectedTimerId: Long?,
    haptics: PixelHaptics,
    onSelectTimer: (Long) -> Unit,
    onPause: (Long) -> Unit,
    onResume: (Long) -> Unit,
    onDelete: (Long) -> Unit,
    onAddOneMinute: (Long) -> Unit,
    onRename: (Long, String) -> Unit,
    onAddNewTimer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val active = timers.firstOrNull { it.id == selectedTimerId } ?: timers.firstOrNull() ?: return

    var remainingMillis by remember(active.id, active.isRunning, active.remainingMillis, active.endElapsedRealtime) {
        mutableLongStateOf(TimerEngine.computeRemainingMillis(active, SystemClock.elapsedRealtime()))
    }

    // Native refresh-rate (60/120Hz) frame-synced loop while running
    LaunchedEffect(active.id, active.isRunning, active.endElapsedRealtime) {
        if (!active.isRunning) {
            remainingMillis = active.remainingMillis
            return@LaunchedEffect
        }
        while (true) {
            withFrameMillis {
                remainingMillis = TimerEngine.computeRemainingMillis(active, SystemClock.elapsedRealtime())
            }
        }
    }

    var showRenameDialog by remember { mutableStateOf(false) }

    val progress = if (active.totalDurationMillis > 0L) {
        (remainingMillis.toFloat() / active.totalDurationMillis.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    val completionClock = remember(remainingMillis / 1000L, active.isRunning) {
        TimerEngine.formatCompletionClock(remainingMillis)
    }

    val accentColor = MaterialTheme.colorScheme.primary

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Multi-timer switcher when >1 timer active
            if (timers.size > 1) {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    contentPadding = PaddingValues(horizontal = 4.dp)
                ) {
                    items(timers, key = { it.id }) { timer ->
                        val rem = TimerEngine.computeRemainingMillis(timer, SystemClock.elapsedRealtime())
                        val isSelected = timer.id == active.id
                        val chipInteraction = remember { MutableInteractionSource() }
                        val textColor by animateColorAsState(
                            targetValue = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            animationSpec = FalarmyMotion.ColorCrossfadeTween,
                            label = "timerChipColor"
                        )
                        Box(
                            modifier = Modifier
                                .snappyPressScale(chipInteraction, pressedScale = 0.92f)
                                .frostedGlass(
                                    shape = CircleShape,
                                    fillAlpha = if (isSelected) 0.78f else 0.44f,
                                    shadowElevation = 0.dp,
                                    accentTint = if (isSelected) MaterialTheme.colorScheme.primaryContainer else null
                                )
                                .clickable(
                                    interactionSource = chipInteraction,
                                    indication = null,
                                    onClick = {
                                        haptics.buttonClick()
                                        onSelectTimer(timer.id)
                                    }
                                )
                                .padding(horizontal = 16.dp, vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = timer.label.ifBlank { TimerEngine.formatDuration(rem) },
                                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                color = textColor
                            )
                        }
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(8.dp))
            }

            // Center Circular Progress Ring (~300dp, 10dp stroke)
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier.size(300.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokePx = 10.dp.toPx()
                        drawArc(
                            color = trackColor,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = accentColor,
                            startAngle = -90f,
                            sweepAngle = 360f * progress,
                            useCenter = false,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = active.label.ifBlank { "Tap to label" },
                            style = MaterialTheme.typography.titleMedium,
                            color = if (active.label.isBlank()) {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.clickable { showRenameDialog = true }
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = TimerEngine.formatDuration(remainingMillis),
                            style = TextStyle(
                                fontSize = 58.sp,
                                fontWeight = FontWeight.ExtraLight,
                                letterSpacing = (-1.8).sp,
                                color = MaterialTheme.colorScheme.onBackground,
                                fontFeatureSettings = "tnum"
                            )
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.Notifications,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = " $completionClock",
                                style = TextStyle(
                                    fontSize = 15.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontFeatureSettings = "tnum"
                                )
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                val plusOneInteraction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .snappyPressScale(plusOneInteraction, pressedScale = 0.92f)
                        .frostedGlass(
                            shape = RoundedCornerShape(22.dp),
                            fillAlpha = 0.64f,
                            shadowElevation = 4.dp,
                            borderWidth = 1.dp
                        )
                        .clickable(
                            interactionSource = plusOneInteraction,
                            indication = null,
                            onClick = {
                                haptics.buttonClick()
                                onAddOneMinute(active.id)
                            }
                        )
                        .padding(horizontal = 20.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "+1:00",
                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            // Bottom Action Row: Cancel (tonal red) | Pause (neutral glass) / Resume (accent)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                val cancelInteraction = remember { MutableInteractionSource() }
                val cancelContentColor = FalarmyButtons.destructiveTonalContent()
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(58.dp)
                        .snappyPressScale(cancelInteraction, pressedScale = 0.94f)
                        .frostedGlass(
                            shape = CircleShape,
                            fillAlpha = 0.72f,
                            shadowElevation = 0.dp,
                            accentTint = FalarmyButtons.destructiveTonalTint()
                        )
                        .clickable(
                            interactionSource = cancelInteraction,
                            indication = null,
                            onClick = {
                                haptics.buttonClick()
                                onDelete(active.id)
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = null,
                            tint = cancelContentColor,
                            modifier = Modifier.padding(end = 6.dp)
                        )
                        Text(
                            text = "Cancel",
                            style = MaterialTheme.typography.titleMedium,
                            color = cancelContentColor
                        )
                    }
                }

                val toggleInteraction = remember { MutableInteractionSource() }
                val toggleTint by animateColorAsState(
                    targetValue = if (active.isRunning) {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    } else {
                        accentColor
                    },
                    animationSpec = FalarmyMotion.ColorCrossfadeTween,
                    label = "timerToggleColor"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(58.dp)
                        .snappyPressScale(toggleInteraction, pressedScale = 0.94f)
                        .frostedGlass(
                            shape = CircleShape,
                            fillAlpha = if (active.isRunning) 0.62f else 0.88f,
                            shadowElevation = 0.dp,
                            accentTint = if (active.isRunning) null else toggleTint
                        )
                        .clickable(
                            interactionSource = toggleInteraction,
                            indication = null,
                            onClick = {
                                haptics.buttonClick()
                                if (active.isRunning) onPause(active.id) else onResume(active.id)
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    val fg = if (active.isRunning) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onPrimary
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (active.isRunning) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                            contentDescription = null,
                            tint = fg,
                            modifier = Modifier.padding(end = 6.dp)
                        )
                        Text(
                            text = if (active.isRunning) "Pause" else "Resume",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = fg
                        )
                    }
                }
            }
        }

        val addInteraction = remember { MutableInteractionSource() }
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(16.dp)
                .size(44.dp)
                .snappyPressScale(addInteraction, pressedScale = 0.88f)
                .frostedGlass(
                    shape = CircleShape,
                    fillAlpha = 0.62f,
                    shadowElevation = 4.dp
                )
                .clickable(
                    interactionSource = addInteraction,
                    indication = null,
                    onClick = {
                        haptics.buttonClick()
                        onAddNewTimer()
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Outlined.Add,
                contentDescription = "Add timer",
                tint = MaterialTheme.colorScheme.onSurface
            )
        }
    }

    if (showRenameDialog) {
        var text by remember(active.label) { mutableStateOf(active.label) }
        Dialog(onDismissRequest = { showRenameDialog = false }) {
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
                Text(
                    text = "Rename Timer",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Label") },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = { showRenameDialog = false }) { Text("Cancel") }
                    Button(
                        onClick = {
                            onRename(active.id, text.trim())
                            showRenameDialog = false
                        }
                    ) { Text("Save") }
                }
            }
        }
    }
}

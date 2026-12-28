package com.foss.clock.ui.timer

import android.os.SystemClock
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.foss.clock.data.db.ActiveTimerEntity
import com.foss.clock.domain.timer.TimerEngine
import com.foss.clock.ui.theme.DestructiveRed
import com.foss.clock.ui.theme.PixelHaptics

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
                        FilterChip(
                            selected = timer.id == active.id,
                            onClick = {
                                haptics.buttonClick()
                                onSelectTimer(timer.id)
                            },
                            label = {
                                Text(
                                    text = timer.label.ifBlank { TimerEngine.formatDuration(rem) },
                                    style = TextStyle(fontFeatureSettings = "tnum")
                                )
                            }
                        )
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

                OutlinedButton(
                    onClick = {
                        haptics.buttonClick()
                        onAddOneMinute(active.id)
                    },
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Text("+1:00", style = TextStyle(fontFeatureSettings = "tnum"))
                }
            }

            // Bottom Action Row: Delete | Pause / Resume
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Button(
                    onClick = {
                        haptics.buttonClick()
                        onDelete(active.id)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(58.dp),
                    shape = RoundedCornerShape(29.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    )
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = null,
                        modifier = Modifier.padding(end = 6.dp)
                    )
                    Text("Delete", style = MaterialTheme.typography.titleMedium)
                }

                Button(
                    onClick = {
                        haptics.buttonClick()
                        if (active.isRunning) onPause(active.id) else onResume(active.id)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(58.dp),
                    shape = RoundedCornerShape(29.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (active.isRunning) DestructiveRed else accentColor,
                        contentColor = if (active.isRunning) Color.White else MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(
                        imageVector = if (active.isRunning) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.padding(end = 6.dp)
                    )
                    Text(
                        text = if (active.isRunning) "Pause" else "Resume",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        FloatingActionButton(
            onClick = {
                haptics.buttonClick()
                onAddNewTimer()
            },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(16.dp)
                .size(44.dp)
        ) {
            Icon(Icons.Outlined.Add, contentDescription = "Add timer")
        }
    }

    if (showRenameDialog) {
        var text by remember(active.label) { mutableStateOf(active.label) }
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text("Rename Timer") },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Label") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRename(active.id, text.trim())
                        showRenameDialog = false
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) { Text("Cancel") }
            }
        )
    }
}

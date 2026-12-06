package com.foss.clock.ui.alarm

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.foss.clock.app.ClockApplication
import com.foss.clock.data.db.AlarmEntity
import com.foss.clock.domain.alarm.PreflightChecker
import com.foss.clock.domain.alarm.PreflightStatus
import com.foss.clock.ui.theme.DestructiveRed
import com.foss.clock.ui.theme.SurfaceCard
import com.foss.clock.ui.theme.SurfaceElevated
import com.foss.clock.ui.theme.TrueBlack
import java.time.LocalTime
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlarmListScreen(
    preflightStatus: PreflightStatus,
    onRequestPostNotifications: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val container = (context.applicationContext as ClockApplication).container
    val alarmDao = container.database.alarmDao()
    val alarms by alarmDao.observeAll().collectAsStateWithLifecycle(initialValue = emptyList())
    val scope = rememberCoroutineScope()

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Alarm", fontWeight = FontWeight.SemiBold) },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = TrueBlack,
                titleContentColor = Color.White
            ),
            actions = {
                IconButton(
                    onClick = {
                        container.haptics.buttonClick()
                        scope.launch {
                            val now = LocalTime.now().plusMinutes(1)
                            val newAlarm = AlarmEntity(
                                hour = now.hour,
                                minute = now.minute,
                                label = "Morning Alarm",
                                isEnabled = true
                            )
                            val id = alarmDao.upsert(newAlarm)
                            container.alarmScheduler.schedule(newAlarm.copy(id = id))
                        }
                    }
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = "Add alarm",
                        tint = Color.White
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
            if (!preflightStatus.allCriticalGranted) {
                item(key = "preflight_banner") {
                    PreflightBanner(
                        status = preflightStatus,
                        onGrantFullScreenIntent = {
                            context.startActivity(PreflightChecker.fullScreenIntentSettingsIntent(context))
                        },
                        onRequestNotifications = onRequestPostNotifications,
                        onGrantExactAlarms = {
                            context.startActivity(PreflightChecker.exactAlarmSettingsIntent(context))
                        }
                    )
                }
            }

            item(key = "phase1_test_action") {
                OutlinedButton(
                    onClick = {
                        container.haptics.buttonClick()
                        scope.launch {
                            val triggerAt = System.currentTimeMillis() + 5_000L
                            val now = LocalTime.now()
                            val testAlarm = AlarmEntity(
                                hour = now.hour,
                                minute = now.minute,
                                label = "5s Reliability Test",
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
                    Text("Schedule 5s Test Alarm")
                }
            }

            if (alarms.isEmpty()) {
                item(key = "empty_state") {
                    Text(
                        text = "No alarms yet. Tap + to add one or run a 5s test alarm.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFF9A9AA6),
                        modifier = Modifier.padding(vertical = 24.dp)
                    )
                }
            } else {
                items(alarms, key = { it.id }) { alarm ->
                    AlarmCard(
                        alarm = alarm,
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
                        onDelete = {
                            container.haptics.buttonClick()
                            scope.launch {
                                container.alarmScheduler.cancel(alarm.id)
                                alarmDao.delete(alarm)
                            }
                        }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun PreflightBanner(
    status: PreflightStatus,
    onGrantFullScreenIntent: () -> Unit,
    onRequestNotifications: () -> Unit,
    onGrantExactAlarms: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceCard),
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
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Sideloaded apps on Android 15/16 need these permissions to wake your Pixel over the lock screen.",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFB8B8C2)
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
                            containerColor = SurfaceElevated,
                            contentColor = Color.White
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
                            containerColor = SurfaceElevated,
                            contentColor = Color.White
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Allow Exact Alarms")
                    }
                }
            }
        }
    }
}

@Composable
private fun AlarmCard(
    alarm: AlarmEntity,
    onToggle: (Boolean) -> Unit,
    onDelete: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceCard),
        modifier = Modifier.fillMaxWidth()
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
                    text = String.format("%02d:%02d", alarm.hour, alarm.minute),
                    style = TextStyle(
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (alarm.isEnabled) Color.White else Color(0xFF6E6E78),
                        fontFeatureSettings = "tnum"
                    )
                )
                if (alarm.label.isNotBlank()) {
                    Text(
                        text = alarm.label,
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFB8B8C2)
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = "Delete alarm",
                        tint = Color(0xFF8A8A96)
                    )
                }
                Switch(
                    checked = alarm.isEnabled,
                    onCheckedChange = onToggle
                )
            }
        }
    }
}

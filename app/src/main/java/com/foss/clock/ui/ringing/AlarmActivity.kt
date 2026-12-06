package com.foss.clock.ui.ringing

import android.os.Bundle
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.foss.clock.service.AlarmForegroundService
import com.foss.clock.service.RingingState
import com.foss.clock.ui.theme.FalarmyTheme
import com.foss.clock.ui.theme.SurfaceElevated
import com.foss.clock.ui.theme.TrueBlack
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.delay

/**
 * Full-screen lock-screen activity for ringing alarms.
 * Intercepts hardware volume keys so alarms cannot be silenced accidentally.
 */
class AlarmActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.BLACK),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.BLACK)
        )

        val haptics = (application as ClockApplication).container.haptics

        setContent {
            val useDynamicColor by (application as ClockApplication)
                .container
                .userPreferences
                .useDynamicColor
                .collectAsStateWithLifecycle(initialValue = true)

            val ringingState by AlarmForegroundService.ringingState.collectAsStateWithLifecycle()

            var sawRinging by remember { mutableStateOf(false) }
            LaunchedEffect(ringingState.isRinging) {
                if (ringingState.isRinging) {
                    sawRinging = true
                } else if (sawRinging) {
                    finish()
                }
            }

            FalarmyTheme(useDynamicColor = useDynamicColor) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = TrueBlack
                ) {
                    AlarmRingingScreen(
                        state = ringingState,
                        onSnooze = {
                            haptics.buttonClick()
                            AlarmForegroundService.sendAction(
                                this@AlarmActivity,
                                AlarmForegroundService.ACTION_SNOOZE_ALARM
                            )
                        },
                        onDismiss = {
                            haptics.missionComplete()
                            AlarmForegroundService.sendAction(
                                this@AlarmActivity,
                                AlarmForegroundService.ACTION_DISMISS_ALARM
                            )
                        }
                    )
                }
            }
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (isVolumeKey(keyCode) && AlarmForegroundService.ringingState.value.isRinging) {
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
        if (isVolumeKey(keyCode) && AlarmForegroundService.ringingState.value.isRinging) {
            return true
        }
        return super.onKeyUp(keyCode, event)
    }

    private fun isVolumeKey(keyCode: Int): Boolean =
        keyCode == KeyEvent.KEYCODE_VOLUME_DOWN ||
            keyCode == KeyEvent.KEYCODE_VOLUME_UP ||
            keyCode == KeyEvent.KEYCODE_VOLUME_MUTE
}

@Composable
private fun AlarmRingingScreen(
    state: RingingState,
    onSnooze: () -> Unit,
    onDismiss: () -> Unit
) {
    var currentTime by remember { mutableStateOf(LocalTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            currentTime = LocalTime.now()
            delay(1_000L)
        }
    }

    val timeFormatter = remember { DateTimeFormatter.ofPattern("HH:mm") }
    val alarm = state.alarm
    val canSnooze = alarm != null && state.snoozeCount < alarm.maxSnoozeCount

    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Spacer(modifier = Modifier.height(24.dp))

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = currentTime.format(timeFormatter),
                style = TextStyle(
                    fontSize = 76.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    fontFeatureSettings = "tnum"
                )
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = alarm?.label?.ifBlank { "Alarm" } ?: "Alarm",
                style = MaterialTheme.typography.headlineSmall,
                color = Color(0xFFB8B8C2)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (canSnooze) {
                Button(
                    onClick = onSnooze,
                    modifier = Modifier
                        .weight(1f)
                        .height(60.dp),
                    shape = RoundedCornerShape(30.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SurfaceElevated,
                        contentColor = Color.White
                    )
                ) {
                    Text(
                        text = "Snooze ${alarm!!.snoozeMinutes}m",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }

            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .weight(1f)
                    .height(60.dp),
                shape = RoundedCornerShape(30.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Text(
                    text = "Dismiss",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

package com.foss.clock.ui.ringing

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.foss.clock.domain.mission.Difficulty
import com.foss.clock.ui.theme.PixelHaptics
import kotlinx.coroutines.delay

private enum class EscapeMode {
    HOLD_60S,
    HARD_MATH_15
}

@Composable
fun EscapeHatchScreen(
    haptics: PixelHaptics,
    onInteraction: () -> Unit,
    onBack: () -> Unit,
    onEscapeSuccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    var mode by rememberSaveable { mutableStateOf(EscapeMode.HOLD_60S) }

    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) {
                Text("Back to Mission")
            }
            OutlinedButton(
                onClick = {
                    haptics.buttonClick()
                    mode = if (mode == EscapeMode.HOLD_60S) {
                        EscapeMode.HARD_MATH_15
                    } else {
                        EscapeMode.HOLD_60S
                    }
                }
            ) {
                Text(
                    text = if (mode == EscapeMode.HOLD_60S) "Use 15 Hard Math" else "Use 60s Hold"
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        when (mode) {
            EscapeMode.HOLD_60S -> HoldToEscapeContent(
                haptics = haptics,
                onInteraction = onInteraction,
                onComplete = onEscapeSuccess
            )
            EscapeMode.HARD_MATH_15 -> MathChallengeContent(
                difficulty = Difficulty.HARD,
                totalProblems = 15,
                haptics = haptics,
                onInteraction = onInteraction,
                onComplete = onEscapeSuccess
            )
        }
    }
}

@Composable
private fun HoldToEscapeContent(
    haptics: PixelHaptics,
    onInteraction: () -> Unit,
    onComplete: () -> Unit
) {
    val targetMillis = 60_000L
    var isHolding by remember { mutableStateOf(false) }
    var elapsedMillis by remember { mutableLongStateOf(0L) }
    var lastSecond by remember { mutableIntStateOf(0) }

    LaunchedEffect(isHolding) {
        if (!isHolding) {
            elapsedMillis = 0L
            lastSecond = 0
            return@LaunchedEffect
        }
        val startMs = System.currentTimeMillis()
        while (isHolding) {
            val elapsed = System.currentTimeMillis() - startMs
            elapsedMillis = elapsed.coerceAtMost(targetMillis)
            val sec = (elapsedMillis / 1000L).toInt()
            if (sec > lastSecond) {
                lastSecond = sec
                onInteraction()
                haptics.wheelTick()
            }
            if (elapsedMillis >= targetMillis) {
                haptics.missionComplete()
                onComplete()
                break
            }
            delay(50L)
        }
    }

    val progress = (elapsedMillis.toFloat() / targetMillis.toFloat()).coerceIn(0f, 1f)
    val remainingSec = ((targetMillis - elapsedMillis + 999L) / 1000L).toInt().coerceIn(0, 60)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Emergency Escape Hatch",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Press and hold continuously for 60 seconds.\nReleasing resets the timer.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(32.dp))

        Text(
            text = "${remainingSec}s",
            style = TextStyle(
                fontSize = 56.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                fontFeatureSettings = "tnum"
            )
        )
        Spacer(modifier = Modifier.height(16.dp))
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(5.dp)),
            trackColor = MaterialTheme.colorScheme.surfaceContainer
        )
        Spacer(modifier = Modifier.height(32.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(72.dp)
                .clip(RoundedCornerShape(36.dp))
                .background(
                    if (isHolding) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh
                )
                .pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        isHolding = true
                        onInteraction()
                        waitForUpOrCancellation()
                        isHolding = false
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (isHolding) "Keep Holding…" else "Hold for 60 Seconds",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (isHolding) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

package com.foss.clock.ui.ringing

import android.Manifest
import android.content.pm.PackageManager
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.foss.clock.domain.mission.MissionConfig
import com.foss.clock.domain.mission.StepTracker
import com.foss.clock.ui.theme.FalarmyMotion
import com.foss.clock.ui.theme.PixelHaptics

@Composable
fun StepMissionScreen(
    config: MissionConfig.StepCount,
    haptics: PixelHaptics,
    onInteraction: () -> Unit,
    onMissionComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val targetSteps = config.targetSteps.coerceIn(1, 200)
    var currentSteps by rememberSaveable(config.targetSteps) { mutableIntStateOf(0) }

    val hasPermission = remember {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACTIVITY_RECOGNITION
        ) == PackageManager.PERMISSION_GRANTED
    }

    val tracker = remember { StepTracker(context) }

    DisposableEffect(config, hasPermission) {
        if (hasPermission && tracker.isSensorAvailable) {
            tracker.start(initialSteps = currentSteps) { count ->
                currentSteps = count
                onInteraction()
                if (count >= targetSteps) {
                    haptics.missionComplete()
                    tracker.stop()
                    onMissionComplete()
                } else {
                    haptics.stepRegistered()
                }
            }
        }
        onDispose {
            tracker.stop()
        }
    }

    val progress by animateFloatAsState(
        targetValue = (currentSteps.toFloat() / targetSteps.toFloat()).coerceIn(0f, 1f),
        animationSpec = FalarmyMotion.SnappyFloatSpring,
        label = "step_progress"
    )
    val accentColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHigh

    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Walk to Dismiss",
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(modifier = Modifier.height(32.dp))

        Box(
            modifier = Modifier.size(260.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidth = 14.dp.toPx()
                drawArc(
                    color = trackColor,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
                drawArc(
                    color = accentColor,
                    startAngle = -90f,
                    sweepAngle = 360f * progress,
                    useCenter = false,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "$currentSteps / $targetSteps",
                    style = TextStyle(
                        fontSize = 44.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontFeatureSettings = "tnum"
                    )
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "steps",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        if (!hasPermission || !tracker.isSensorAvailable) {
            Text(
                text = if (!hasPermission) {
                    "Physical Activity permission required. Use the escape hatch below if needed."
                } else {
                    "Step detector sensor unavailable on this device."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

package com.foss.clock.ui.ringing

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.foss.clock.domain.mission.Difficulty
import com.foss.clock.domain.mission.MathGenerator
import com.foss.clock.domain.mission.MathProblem
import com.foss.clock.domain.mission.MissionConfig
import com.foss.clock.ui.theme.DestructiveRed
import com.foss.clock.ui.theme.FalarmyMotion
import com.foss.clock.ui.theme.PixelHaptics
import com.foss.clock.ui.theme.frostedGlass
import com.foss.clock.ui.theme.snappyPressScale
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun MathMissionScreen(
    config: MissionConfig.Math,
    haptics: PixelHaptics,
    onInteraction: () -> Unit,
    onMissionComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    MathChallengeContent(
        difficulty = config.difficulty,
        totalProblems = config.problemCount.coerceIn(1, 20),
        haptics = haptics,
        onInteraction = onInteraction,
        onComplete = onMissionComplete,
        modifier = modifier
    )
}

/**
 * Shared math challenge + built-in Compose numeric keypad (never invokes system IME).
 * Reused by both [MathMissionScreen] and [EscapeHatchScreen].
 */
@Composable
fun MathChallengeContent(
    difficulty: Difficulty,
    totalProblems: Int,
    haptics: PixelHaptics,
    onInteraction: () -> Unit,
    onComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    var problemIndex by rememberSaveable(difficulty, totalProblems) { mutableIntStateOf(0) }
    var problem by rememberSaveable(difficulty, problemIndex, stateSaver = MathProblemSaver) {
        mutableStateOf(MathGenerator.generate(difficulty))
    }
    var input by rememberSaveable { mutableStateOf("") }
    var consecutiveFailures by rememberSaveable { mutableIntStateOf(0) }
    var isErrorFlash by remember { mutableStateOf(false) }

    val shakeOffset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(isErrorFlash) {
        if (isErrorFlash) {
            delay(350L)
            isErrorFlash = false
        }
    }

    val borderColor by animateColorAsState(
        targetValue = if (isErrorFlash) DestructiveRed else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
        animationSpec = FalarmyMotion.ColorCrossfadeTween,
        label = "math_input_border"
    )

    fun submitAnswer() {
        onInteraction()
        val parsed = input.toIntOrNull()
        if (parsed == problem.answer) {
            haptics.missionComplete()
            input = ""
            consecutiveFailures = 0
            val next = problemIndex + 1
            if (next >= totalProblems) {
                onComplete()
            } else {
                problemIndex = next
            }
        } else {
            haptics.error()
            input = ""
            isErrorFlash = true
            consecutiveFailures += 1
            if (consecutiveFailures >= 3) {
                consecutiveFailures = 0
                problem = MathGenerator.generate(difficulty)
            }
            scope.launch {
                shakeOffset.snapTo(0f)
                val keyframes = listOf(-18f, 18f, -12f, 12f, -6f, 0f)
                for (target in keyframes) {
                    shakeOffset.animateTo(target, animationSpec = tween(35))
                }
            }
        }
    }

    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(top = 16.dp)
        ) {
            Text(
                text = "Problem ${problemIndex + 1} of $totalProblems",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                text = problem.expression,
                style = TextStyle(
                    fontSize = 48.sp,
                    fontWeight = FontWeight.Light,
                    letterSpacing = (-1.2).sp,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontFeatureSettings = "tnum"
                )
            )
            Spacer(modifier = Modifier.height(20.dp))
            Box(
                modifier = Modifier
                    .offset { IntOffset(shakeOffset.value.roundToInt(), 0) }
                    .fillMaxWidth(0.75f)
                    .height(68.dp)
                    .frostedGlass(
                        shape = RoundedCornerShape(22.dp),
                        fillAlpha = 0.56f,
                        shadowElevation = 0.dp
                    )
                    .border(
                        width = if (isErrorFlash) 2.dp else 1.dp,
                        color = borderColor,
                        shape = RoundedCornerShape(22.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = input.ifEmpty { "—" },
                    style = TextStyle(
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Light,
                        color = if (input.isEmpty()) {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        fontFeatureSettings = "tnum"
                    )
                )
            }
        }

        ComposeNumericKeypad(
            onDigit = { digit ->
                onInteraction()
                haptics.buttonClick()
                if (input.length < 6) {
                    input += digit
                }
            },
            onBackspace = {
                onInteraction()
                haptics.buttonClick()
                if (input.isNotEmpty()) {
                    input = input.dropLast(1)
                }
            },
            onSubmit = { submitAnswer() },
            submitEnabled = input.isNotEmpty()
        )
    }
}

@Composable
private fun ComposeNumericKeypad(
    onDigit: (String) -> Unit,
    onBackspace: () -> Unit,
    onSubmit: () -> Unit,
    submitEnabled: Boolean
) {
    val rows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9")
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                row.forEach { digit ->
                    KeypadButton(
                        onClick = { onDigit(digit) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = digit,
                            style = TextStyle(
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Medium,
                                fontFeatureSettings = "tnum"
                            )
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            KeypadButton(
                onClick = onBackspace,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Backspace,
                    contentDescription = "Backspace"
                )
            }

            KeypadButton(
                onClick = { onDigit("0") },
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "0",
                    style = TextStyle(
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Medium,
                        fontFeatureSettings = "tnum"
                    )
                )
            }

            Button(
                onClick = onSubmit,
                enabled = submitEnabled,
                modifier = Modifier
                    .weight(1f)
                    .height(64.dp),
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = "Submit"
                )
            }
        }
    }
}

@Composable
private fun KeypadButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .height(64.dp)
            .snappyPressScale(interaction, pressedScale = 0.90f)
            .frostedGlass(
                shape = RoundedCornerShape(22.dp),
                fillAlpha = 0.56f,
                shadowElevation = 0.dp
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        androidx.compose.material3.LocalContentColor.let {
            androidx.compose.runtime.CompositionLocalProvider(
                it provides MaterialTheme.colorScheme.onSurface
            ) {
                content()
            }
        }
    }
}

private val MathProblemSaver = listSaver<MathProblem, Any>(
    save = { listOf(it.expression, it.answer) },
    restore = { saved ->
        MathProblem(
            expression = saved[0] as String,
            answer = saved[1] as Int
        )
    }
)

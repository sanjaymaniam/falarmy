package com.foss.clock.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset

/**
 * Shared ultra-snappy motion tokens: steep ease-out curves and high-stiffness springs
 * so ~80% of motion completes immediately without floaty tails or lag.
 */
object FalarmyMotion {
    const val ExitDurationMillis = 70
    const val FastDurationMillis = 105
    const val TabDurationMillis = 140

    /** Crisp exponential ease-out: instant launch, silky lock-in. */
    val SnappyEaseOut = CubicBezierEasing(0.16f, 1.0f, 0.3f, 1.0f)

    /** Fast linear-ish exit so outgoing content never smears. */
    val SnappyExitEase = CubicBezierEasing(0.4f, 0.0f, 1.0f, 1.0f)

    val SnappyFloatSpring = spring<Float>(
        dampingRatio = 0.80f,
        stiffness = 1600f
    )

    val SnappyDpSpring = spring<Dp>(
        dampingRatio = 0.84f,
        stiffness = 1500f
    )

    val SnappyOffsetSpring = spring<IntOffset>(
        dampingRatio = 0.86f,
        stiffness = 1400f
    )

    val ColorCrossfadeTween = tween<Color>(
        durationMillis = FastDurationMillis,
        easing = SnappyEaseOut
    )

    val QuickFadeInTween = tween<Float>(
        durationMillis = FastDurationMillis,
        easing = SnappyEaseOut
    )

    val QuickFadeOutTween = tween<Float>(
        durationMillis = ExitDurationMillis,
        easing = SnappyExitEase
    )

    val QuickFadeTween = QuickFadeInTween

    val TabSlideInTween = tween<IntOffset>(
        durationMillis = TabDurationMillis,
        easing = SnappyEaseOut
    )

    val TabSlideOutTween = tween<IntOffset>(
        durationMillis = ExitDurationMillis + 25,
        easing = SnappyExitEase
    )

    val PopScaleSpring = spring<Float>(
        dampingRatio = 0.68f,
        stiffness = 1200f
    )

    val OrbDriftSpring = spring<Float>(
        dampingRatio = 0.90f,
        stiffness = 420f
    )
}

/**
 * Applies an instantaneous, snappy scale-down press response driven by an [InteractionSource].
 */
fun Modifier.snappyPressScale(
    interactionSource: InteractionSource,
    pressedScale: Float = 0.955f
): Modifier = composed {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = FalarmyMotion.SnappyFloatSpring,
        label = "snappyPressScale"
    )
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

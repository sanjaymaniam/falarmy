package com.foss.clock.ui.theme

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset

/**
 * Shared snappy, fluid motion tokens tuned for crisp 60/120Hz responsiveness.
 */
object FalarmyMotion {
    const val FastDurationMillis = 160
    const val TabDurationMillis = 210

    val SnappyFloatSpring = spring<Float>(
        dampingRatio = 0.82f,
        stiffness = 620f
    )

    val SnappyDpSpring = spring<Dp>(
        dampingRatio = 0.84f,
        stiffness = 560f
    )

    val SnappyOffsetSpring = spring<IntOffset>(
        dampingRatio = 0.86f,
        stiffness = 580f
    )

    val QuickFadeTween = tween<Float>(
        durationMillis = FastDurationMillis,
        easing = FastOutSlowInEasing
    )

    val TabSlideTween = tween<IntOffset>(
        durationMillis = TabDurationMillis,
        easing = FastOutSlowInEasing
    )

    val PopScaleSpring = spring<Float>(
        dampingRatio = 0.72f,
        stiffness = Spring.StiffnessMedium
    )
}

/**
 * Applies a subtle, snappy scale-down press response driven by an existing [InteractionSource].
 */
fun Modifier.snappyPressScale(
    interactionSource: InteractionSource,
    pressedScale: Float = 0.965f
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

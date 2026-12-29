package com.foss.clock.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * High-clarity layered frosted-glass surface modifier with translucent fill, diagonal
 * specular inner sheen, and a crisp top-left-to-bottom-right luminous rim border.
 */
fun Modifier.frostedGlass(
    shape: Shape,
    fillAlpha: Float = 0.48f,
    shadowElevation: Dp = 8.dp,
    borderWidth: Dp = 1.dp,
    accentTint: Color? = null
): Modifier = composed {
    val isDark = LocalIsDarkTheme.current
    val baseFill = if (isDark) {
        val tint = accentTint ?: Color(0xFF1D2433)
        tint.copy(alpha = fillAlpha.coerceIn(0.18f, 0.88f))
    } else {
        val tint = accentTint ?: Color(0xFFFFFFFF)
        tint.copy(alpha = (fillAlpha + 0.08f).coerceIn(0.24f, 0.90f))
    }

    val sheenBrush = if (isDark) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.16f),
                Color.White.copy(alpha = 0.05f),
                Color.Transparent,
                Color.White.copy(alpha = 0.04f)
            ),
            start = Offset.Zero,
            end = Offset(720f, 720f)
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.56f),
                Color.White.copy(alpha = 0.18f),
                Color(0xFFDCE6F4).copy(alpha = 0.06f),
                Color.White.copy(alpha = 0.18f)
            ),
            start = Offset.Zero,
            end = Offset(720f, 720f)
        )
    }

    val borderBrush = if (isDark) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.30f),
                Color.White.copy(alpha = 0.12f),
                Color.White.copy(alpha = 0.05f),
                Color.White.copy(alpha = 0.14f)
            ),
            start = Offset.Zero,
            end = Offset(600f, 600f)
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.96f),
                Color.White.copy(alpha = 0.58f),
                Color(0xFFBAC8DC).copy(alpha = 0.42f),
                Color.White.copy(alpha = 0.72f)
            ),
            start = Offset.Zero,
            end = Offset(600f, 600f)
        )
    }

    val shadowColor = if (isDark) {
        Color.Black.copy(alpha = 0.32f)
    } else {
        Color(0xFF3E516B).copy(alpha = 0.12f)
    }

    this
        .then(
            if (shadowElevation > 0.dp) {
                Modifier.shadow(
                    elevation = shadowElevation,
                    shape = shape,
                    ambientColor = shadowColor,
                    spotColor = shadowColor
                )
            } else {
                Modifier
            }
        )
        .clip(shape)
        .background(baseFill)
        .background(sheenBrush)
        .border(width = borderWidth, brush = borderBrush, shape = shape)
}

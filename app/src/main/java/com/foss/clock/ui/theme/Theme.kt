package com.foss.clock.ui.theme

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

val LocalIsDarkTheme = staticCompositionLocalOf { false }

@Composable
fun FalarmyTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    accentPreset: AccentPreset = AccentPreset.OCHRE,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }
    val context = LocalContext.current
    val baseScheme = if (darkTheme) {
        if (accentPreset == AccentPreset.DYNAMIC) {
            dynamicDarkColorScheme(context).copy(
                background = TrueBlack,
                surface = TrueBlack,
                surfaceContainer = SurfaceCard,
                surfaceContainerHigh = SurfaceElevated,
                error = ErrorDark,
                onError = OnErrorDark,
                errorContainer = ErrorContainerDark,
                onErrorContainer = OnErrorContainerDark
            )
        } else {
            darkColorScheme(
                primary = accentPreset.primary,
                onPrimary = Color(0xFF14120A),
                primaryContainer = accentPreset.container,
                onPrimaryContainer = Color(0xFFF6F4EE),
                secondary = accentPreset.primary,
                onSecondary = Color(0xFF14120A),
                secondaryContainer = accentPreset.container,
                onSecondaryContainer = Color(0xFFF6F4EE),
                background = TrueBlack,
                onBackground = Color(0xFFF2F4F7),
                surface = TrueBlack,
                onSurface = Color(0xFFF2F4F7),
                surfaceVariant = SurfaceCard,
                onSurfaceVariant = Color(0xFFA6AEBB),
                surfaceContainer = SurfaceCard,
                surfaceContainerHigh = SurfaceElevated,
                outline = Color(0xFF2E3440),
                outlineVariant = Color(0xFF232833),
                error = ErrorDark,
                onError = OnErrorDark,
                errorContainer = ErrorContainerDark,
                onErrorContainer = OnErrorContainerDark
            )
        }
    } else {
        if (accentPreset == AccentPreset.DYNAMIC) {
            dynamicLightColorScheme(context).copy(
                background = LightBackground,
                surface = LightBackground,
                surfaceContainer = LightSurfaceCard,
                surfaceContainerHigh = LightSurfaceElevated,
                error = ErrorLight,
                onError = OnErrorLight,
                errorContainer = ErrorContainerLight,
                onErrorContainer = OnErrorContainerLight
            )
        } else {
            lightColorScheme(
                primary = accentPreset.lightPrimary,
                onPrimary = Color.White,
                primaryContainer = accentPreset.lightContainer,
                onPrimaryContainer = LightTextPrimary,
                secondary = accentPreset.lightPrimary,
                onSecondary = Color.White,
                secondaryContainer = accentPreset.lightContainer,
                onSecondaryContainer = LightTextPrimary,
                background = LightBackground,
                onBackground = LightTextPrimary,
                surface = LightBackground,
                onSurface = LightTextPrimary,
                surfaceVariant = LightSurfaceCard,
                onSurfaceVariant = LightTextSecondary,
                surfaceContainer = LightSurfaceCard,
                surfaceContainerHigh = LightSurfaceElevated,
                outline = LightOutline,
                outlineVariant = LightOutline,
                error = ErrorLight,
                onError = OnErrorLight,
                errorContainer = ErrorContainerLight,
                onErrorContainer = OnErrorContainerLight
            )
        }
    }

    CompositionLocalProvider(LocalIsDarkTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = baseScheme,
            typography = FalarmyTypography,
            content = content
        )
    }
}

/**
 * Soft atmospheric vertical gradient canvas with subtle luminous tonal orbs behind
 * frosted-glass surfaces. Orbs shift smoothly with [orbShiftProgress] (e.g. active tab).
 */
@Composable
fun AtmosphericBackground(
    modifier: Modifier = Modifier,
    orbShiftProgress: Float = 0f,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val shift by animateFloatAsState(
        targetValue = orbShiftProgress.coerceIn(0f, 1f),
        animationSpec = FalarmyMotion.OrbDriftSpring,
        label = "atmosphericOrbShift"
    )
    val gradient = if (isDark) {
        Brush.verticalGradient(
            colors = listOf(DarkSkyTop, DarkSkyMid, DarkSkyBottom)
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(LightSkyTop, LightSkyMid, LightSkyBottom)
        )
    }
    val accent = MaterialTheme.colorScheme.primary
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(gradient)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Top-right warm sunlight / accent atmospheric bloom
            val warmCenter = Offset(
                x = w * (0.82f - 0.24f * shift),
                y = h * (0.14f + 0.08f * shift)
            )
            val warmRadius = w * 0.80f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = if (isDark) {
                        listOf(
                            accent.copy(alpha = 0.28f),
                            accent.copy(alpha = 0.10f),
                            Color.Transparent
                        )
                    } else {
                        listOf(
                            Color(0xFFFFEAB5).copy(alpha = 0.50f),
                            Color(0xFFF6E7C4).copy(alpha = 0.20f),
                            Color.Transparent
                        )
                    },
                    center = warmCenter,
                    radius = warmRadius
                ),
                center = warmCenter,
                radius = warmRadius
            )

            // Mid-left cool sky-mist bloom
            val coolCenter = Offset(
                x = w * (0.12f + 0.26f * shift),
                y = h * (0.44f - 0.08f * shift)
            )
            val coolRadius = w * 0.86f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = if (isDark) {
                        listOf(
                            Color(0xFF43699B).copy(alpha = 0.30f),
                            Color(0xFF233A5A).copy(alpha = 0.10f),
                            Color.Transparent
                        )
                    } else {
                        listOf(
                            Color(0xFFBDD4F2).copy(alpha = 0.52f),
                            Color(0xFFDCE8F6).copy(alpha = 0.22f),
                            Color.Transparent
                        )
                    },
                    center = coolCenter,
                    radius = coolRadius
                ),
                center = coolCenter,
                radius = coolRadius
            )

            // Bottom subtle accent horizon glow behind the floating bottom bar
            val bottomCenter = Offset(
                x = w * (0.32f + 0.36f * shift),
                y = h * 0.86f
            )
            val bottomRadius = w * 0.82f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = if (isDark) {
                        listOf(
                            accent.copy(alpha = 0.22f),
                            accent.copy(alpha = 0.06f),
                            Color.Transparent
                        )
                    } else {
                        listOf(
                            accent.copy(alpha = 0.18f),
                            accent.copy(alpha = 0.05f),
                            Color.Transparent
                        )
                    },
                    center = bottomCenter,
                    radius = bottomRadius
                ),
                center = bottomCenter,
                radius = bottomRadius
            )
        }
        content()
    }
}

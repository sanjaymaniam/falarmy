package com.foss.clock.ui.theme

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
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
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
                error = DestructiveRed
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
                error = DestructiveRed,
                onError = Color.White
            )
        }
    } else {
        if (accentPreset == AccentPreset.DYNAMIC) {
            dynamicLightColorScheme(context).copy(
                background = LightBackground,
                surface = LightBackground,
                surfaceContainer = LightSurfaceCard,
                surfaceContainerHigh = LightSurfaceElevated,
                error = DestructiveRed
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
                error = DestructiveRed,
                onError = Color.White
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
 * Soft atmospheric vertical gradient canvas matching the airy modern reference style.
 */
@Composable
fun AtmosphericBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val gradient = if (isDark) {
        Brush.verticalGradient(
            colors = listOf(DarkSkyTop, DarkSkyMid, DarkSkyBottom)
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(LightSkyTop, LightSkyMid, LightSkyBottom)
        )
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(gradient),
        content = content
    )
}

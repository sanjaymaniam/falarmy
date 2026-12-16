package com.foss.clock.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

@Composable
fun FalarmyTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    accentPreset: AccentPreset = AccentPreset.LILAC,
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
                onPrimary = TrueBlack,
                primaryContainer = accentPreset.container,
                onPrimaryContainer = Color.White,
                secondary = accentPreset.primary,
                onSecondary = TrueBlack,
                secondaryContainer = accentPreset.container,
                onSecondaryContainer = Color.White,
                background = TrueBlack,
                onBackground = Color.White,
                surface = TrueBlack,
                onSurface = Color.White,
                surfaceVariant = SurfaceCard,
                onSurfaceVariant = Color(0xFFB8B8C2),
                surfaceContainer = SurfaceCard,
                surfaceContainerHigh = SurfaceElevated,
                outline = Color(0xFF3A3A40),
                outlineVariant = Color(0xFF28282E),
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

    MaterialTheme(
        colorScheme = baseScheme,
        content = content
    )
}

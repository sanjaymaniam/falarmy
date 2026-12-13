package com.foss.clock.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

@Composable
fun FalarmyTheme(
    accentPreset: AccentPreset = AccentPreset.DYNAMIC,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val baseScheme = if (accentPreset == AccentPreset.DYNAMIC) {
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
            background = TrueBlack,
            onBackground = Color.White,
            surface = TrueBlack,
            onSurface = Color.White,
            surfaceVariant = SurfaceCard,
            onSurfaceVariant = Color(0xFFB8B8C2),
            surfaceContainer = SurfaceCard,
            surfaceContainerHigh = SurfaceElevated,
            error = DestructiveRed,
            onError = Color.White
        )
    }

    MaterialTheme(
        colorScheme = baseScheme,
        content = content
    )
}

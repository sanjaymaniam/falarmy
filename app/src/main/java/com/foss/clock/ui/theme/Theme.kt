package com.foss.clock.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val FixedOledColorScheme = darkColorScheme(
    primary = LilacAccent,
    onPrimary = TrueBlack,
    primaryContainer = VioletAccent,
    onPrimaryContainer = Color.White,
    secondary = LilacAccent,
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

@Composable
fun FalarmyTheme(
    useDynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val baseScheme = if (useDynamicColor) {
        dynamicDarkColorScheme(context).copy(
            background = TrueBlack,
            surface = TrueBlack,
            surfaceContainer = SurfaceCard,
            surfaceContainerHigh = SurfaceElevated,
            error = DestructiveRed
        )
    } else {
        FixedOledColorScheme
    }

    MaterialTheme(
        colorScheme = baseScheme,
        content = content
    )
}

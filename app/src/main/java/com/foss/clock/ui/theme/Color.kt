package com.foss.clock.ui.theme

import androidx.compose.ui.graphics.Color

val TrueBlack = Color(0xFF0A0D12)
val DarkSkyTop = Color(0xFF131924)
val DarkSkyMid = Color(0xFF0E121A)
val DarkSkyBottom = Color(0xFF0A0D12)
val SurfaceCard = Color(0xFF171B23)
val SurfaceElevated = Color(0xFF232833)
val DimmedDigit = Color(0xFF424854)

val LightBackground = Color(0xFFEEF2F7)
val LightSkyTop = Color(0xFFDFE7F2)
val LightSkyMid = Color(0xFFEDF1F7)
val LightSkyBottom = Color(0xFFF7F8FA)
val LightSurfaceCard = Color(0xFFFCFCFD)
val LightSurfaceElevated = Color(0xFFE0DDD2)
val LightTextPrimary = Color(0xFF24292E)
val LightTextSecondary = Color(0xFF676E77)
val LightOutline = Color(0xFFDADFE6)

val OchreAccent = Color(0xFF9E8A41)
val OchreLightContainer = Color(0xFFECE5CB)
val OchreDarkAccent = Color(0xFFCBB667)
val OchreDarkContainer = Color(0xFF5A4E22)

val LilacAccent = Color(0xFFC49BFF)
val VioletAccent = Color(0xFF6E56CF)
val DestructiveRed = Color(0xFFD94A4A)

val ErrorDark = Color(0xFFF28B82)
val OnErrorDark = Color(0xFF410E0B)
val ErrorContainerDark = Color(0xFF3A1F21)
val OnErrorContainerDark = Color(0xFFF9B8B2)

val ErrorLight = Color(0xFFB3261E)
val OnErrorLight = Color.White
val ErrorContainerLight = Color(0xFFF9E5E3)
val OnErrorContainerLight = Color(0xFF8C1D18)

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark");

    companion object {
        fun fromName(name: String?): ThemeMode =
            entries.firstOrNull { it.name == name } ?: SYSTEM
    }
}

enum class AccentPreset(
    val label: String,
    val primary: Color,
    val container: Color,
    val lightPrimary: Color,
    val lightContainer: Color
) {
    DYNAMIC("Dynamic", OchreDarkAccent, OchreDarkContainer, OchreAccent, OchreLightContainer),
    OCHRE("Ochre", OchreDarkAccent, OchreDarkContainer, OchreAccent, OchreLightContainer),
    LILAC("Lilac", Color(0xFFC49BFF), Color(0xFF6E56CF), Color(0xFF6E56CF), Color(0xFFE9E2FF)),
    SKY("Sky", Color(0xFF7DD3FC), Color(0xFF0284C7), Color(0xFF0284C7), Color(0xFFD8F2FF)),
    MINT("Mint", Color(0xFF6EE7B7), Color(0xFF059669), Color(0xFF059669), Color(0xFFD6F9EB)),
    CORAL("Coral", Color(0xFFFF8A80), Color(0xFFC62828), Color(0xFFC62828), Color(0xFFFFE2E0)),
    AMBER("Amber", Color(0xFFFCD34D), Color(0xFFD97706), Color(0xFFB45309), Color(0xFFFEF0C7));

    companion object {
        fun fromName(name: String?): AccentPreset =
            entries.firstOrNull { it.name == name } ?: OCHRE
    }
}

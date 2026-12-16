package com.foss.clock.ui.theme

import androidx.compose.ui.graphics.Color

val TrueBlack = Color(0xFF000000)
val SurfaceCard = Color(0xFF161618)
val SurfaceElevated = Color(0xFF242428)
val DimmedDigit = Color(0xFF3A3A40)

val LightBackground = Color(0xFFF5F3EE)
val LightSurfaceCard = Color(0xFFFAF9F5)
val LightSurfaceElevated = Color(0xFFEAE6DE)
val LightTextPrimary = Color(0xFF191816)
val LightTextSecondary = Color(0xFF5E5C56)
val LightOutline = Color(0xFFDCD8CE)

val LilacAccent = Color(0xFFC49BFF)
val VioletAccent = Color(0xFF6E56CF)
val DestructiveRed = Color(0xFFD93025)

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
    DYNAMIC("Dynamic", LilacAccent, VioletAccent, VioletAccent, Color(0xFFE9E2FF)),
    LILAC("Lilac", Color(0xFFC49BFF), Color(0xFF6E56CF), Color(0xFF6E56CF), Color(0xFFE9E2FF)),
    SKY("Sky", Color(0xFF7DD3FC), Color(0xFF0284C7), Color(0xFF0284C7), Color(0xFFD8F2FF)),
    MINT("Mint", Color(0xFF6EE7B7), Color(0xFF059669), Color(0xFF059669), Color(0xFFD6F9EB)),
    CORAL("Coral", Color(0xFFFF8A80), Color(0xFFC62828), Color(0xFFC62828), Color(0xFFFFE2E0)),
    AMBER("Amber", Color(0xFFFCD34D), Color(0xFFD97706), Color(0xFFB45309), Color(0xFFFEF0C7));

    companion object {
        fun fromName(name: String?): AccentPreset =
            entries.firstOrNull { it.name == name } ?: LILAC
    }
}

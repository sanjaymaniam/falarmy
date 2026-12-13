package com.foss.clock.ui.theme

import androidx.compose.ui.graphics.Color

val TrueBlack = Color(0xFF000000)
val SurfaceCard = Color(0xFF161618)
val SurfaceElevated = Color(0xFF242428)
val DimmedDigit = Color(0xFF3A3A40)

val LilacAccent = Color(0xFFC49BFF)
val VioletAccent = Color(0xFF6E56CF)
val DestructiveRed = Color(0xFFD93025)

enum class AccentPreset(
    val label: String,
    val primary: Color,
    val container: Color
) {
    DYNAMIC("Dynamic", LilacAccent, VioletAccent),
    LILAC("Lilac", Color(0xFFC49BFF), Color(0xFF6E56CF)),
    SKY("Sky", Color(0xFF7DD3FC), Color(0xFF0284C7)),
    MINT("Mint", Color(0xFF6EE7B7), Color(0xFF059669)),
    CORAL("Coral", Color(0xFFFF8A80), Color(0xFFC62828)),
    AMBER("Amber", Color(0xFFFCD34D), Color(0xFFD97706));

    companion object {
        fun fromName(name: String?): AccentPreset =
            entries.firstOrNull { it.name == name } ?: DYNAMIC
    }
}

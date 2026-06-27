package com.kidsschedule.tracker.ui.theme

import androidx.compose.ui.graphics.Color

data class ChildColorPalette(
    val primary: Color,
    val bg: Color,
    val dark: Color
)

fun getChildColors(colorHex: String): ChildColorPalette {
    val cleanHex = if (colorHex.startsWith("#")) colorHex.uppercase() else "#${colorHex.uppercase()}"
    return when (cleanHex) {
        "#FF8FA3" -> ChildColorPalette(
            primary = Color(0xFFFF8FA3),
            bg = Color(0xFFFFE7EC),
            dark = Color(0xFFE8617C)
        )
        "#4FB6B0" -> ChildColorPalette(
            primary = Color(0xFF4FB6B0),
            bg = Color(0xFFE1F4F2),
            dark = Color(0xFF2F8E89)
        )
        else -> {
            val primary = try {
                Color(android.graphics.Color.parseColor(cleanHex))
            } catch (e: Exception) {
                Color(0xFFFF8FA3)
            }
            ChildColorPalette(
                primary = primary,
                bg = primary.copy(alpha = 0.15f),
                dark = primary
            )
        }
    }
}

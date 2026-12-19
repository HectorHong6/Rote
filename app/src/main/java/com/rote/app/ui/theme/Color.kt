package com.rote.app.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

enum class ThemeId(val key: String, val label: String) {
    PINK("pink", "淡粉"),
    GREEN("green", "淡绿"),
    BLUE("blue", "淡蓝"),
    ORANGE("orange", "淡橙"),
    KHAKI("khaki", "淡卡其");

    companion object {
        fun fromKey(key: String?): ThemeId = entries.firstOrNull { it.key == key } ?: PINK
    }
}

data class RotePalette(
    val id: ThemeId,
    val background: Color,
    val onBackground: Color,
    val accent: Color
) {
    /** Slightly lifted paper tone used by the calendar sheet and popups. */
    val surface: Color = lerp(background, Color.White, 0.42f)
}

val palettes: Map<ThemeId, RotePalette> = mapOf(
    ThemeId.PINK to RotePalette(
        id = ThemeId.PINK,
        background = Color(0xFFF7E4E4),
        onBackground = Color(0xFF4A3B3B),
        accent = Color(0xFFC97983)
    ),
    ThemeId.GREEN to RotePalette(
        id = ThemeId.GREEN,
        background = Color(0xFFE6EFE3),
        onBackground = Color(0xFF39463A),
        accent = Color(0xFF7C9E80)
    ),
    ThemeId.BLUE to RotePalette(
        id = ThemeId.BLUE,
        background = Color(0xFFE3ECF3),
        onBackground = Color(0xFF36424C),
        accent = Color(0xFF7B9AB5)
    ),
    ThemeId.ORANGE to RotePalette(
        id = ThemeId.ORANGE,
        background = Color(0xFFF7EBDD),
        onBackground = Color(0xFF4B4034),
        accent = Color(0xFFC99A66)
    ),
    ThemeId.KHAKI to RotePalette(
        id = ThemeId.KHAKI,
        background = Color(0xFFE9E4D5),
        onBackground = Color(0xFF454036),
        accent = Color(0xFFA29572)
    )
)

fun paletteFor(id: ThemeId): RotePalette = palettes.getValue(id)

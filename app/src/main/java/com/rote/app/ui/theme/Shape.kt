package com.rote.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.dp

/** Unified corner radius scale. */
object RoteShapes {
    val small = 12.dp
    val medium = 20.dp
    val large = 28.dp
}

@Immutable
data class RoteColors(
    val themeId: ThemeId,
    val background: androidx.compose.ui.graphics.Color,
    val surface: androidx.compose.ui.graphics.Color,
    val onBackground: androidx.compose.ui.graphics.Color,
    val accent: androidx.compose.ui.graphics.Color
)

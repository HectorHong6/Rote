package com.rote.app.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

val LocalRoteColors = staticCompositionLocalOf<RoteColors> {
    val p = paletteFor(ThemeId.PINK)
    RoteColors(ThemeId.PINK, p.background, p.surface, p.onBackground, p.accent)
}

@Composable
fun RoteTheme(themeId: ThemeId, fontScale: Float, content: @Composable () -> Unit) {
    val target = remember(themeId) { paletteFor(themeId) }
    val spec = ThemeColorSpec

    val background by animateColorAsState(target.background, spec, label = "background")
    val surface by animateColorAsState(target.surface, spec, label = "surface")
    val onBackground by animateColorAsState(target.onBackground, spec, label = "onBackground")
    val accent by animateColorAsState(target.accent, spec, label = "accent")

    val colors = RoteColors(themeId, background, surface, onBackground, accent)
    val type = remember(fontScale) { roteTypeFor(fontScale) }

    val scheme = lightColorScheme(
        primary = accent,
        onPrimary = background,
        primaryContainer = accent.copy(alpha = 0.35f),
        onPrimaryContainer = onBackground,
        background = background,
        onBackground = onBackground,
        surface = surface,
        onSurface = onBackground,
        surfaceVariant = surface,
        onSurfaceVariant = onBackground,
        outline = accent,
        surfaceTint = Color.Transparent
    )

    CompositionLocalProvider(
        LocalRoteColors provides colors,
        LocalRoteType provides type
    ) {
        MaterialTheme(colorScheme = scheme, typography = RoteTypography, content = content)
    }
}

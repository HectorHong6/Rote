package com.rote.app.ui.theme

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween

/** Bouncy "jelly" spring for interactive controls (slider thumb, swatches, previews). */
val JellySpring = spring<Float>(dampingRatio = 0.58f, stiffness = 380f)

/** Slightly calmer jelly spring for large surfaces (drawer snap). */
val SheetSpring = spring<Float>(dampingRatio = 0.72f, stiffness = 300f)

/** Calendar open spring; one soft overshoot that settles without visibly ringing. */
val CalendarOpenSpring = spring<Float>(dampingRatio = 0.68f, stiffness = 190f)

/** Calendar close spring; one soft undershoot so it lands with a gentle jelly bounce. */
val CalendarCloseSpring = spring<Float>(dampingRatio = 0.68f, stiffness = 170f)

/** Soft, natural colour easing used when the theme changes. */
val ThemeColorSpec = tween<androidx.compose.ui.graphics.Color>(
    durationMillis = 650,
    easing = FastOutSlowInEasing
)

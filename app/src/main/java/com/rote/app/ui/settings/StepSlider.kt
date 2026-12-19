package com.rote.app.ui.settings

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.rote.app.ui.theme.JellySpring
import com.rote.app.ui.theme.LocalRoteColors
import kotlin.math.roundToInt

/**
 * Discrete step slider styled after a chunky rounded track with stop dots and a white thumb.
 */
@Composable
fun StepSlider(
    value: Int,
    steps: Int,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalRoteColors.current
    val accent = colors.accent
    val ink = colors.onBackground
    val current = value.coerceIn(0, steps - 1)
    val stepCount = (steps - 1).coerceAtLeast(1)
    val padPx = with(LocalDensity.current) { 14.dp.toPx() }

    var widthPx by remember { mutableIntStateOf(0) }

    val animatedIndex by animateFloatAsState(
        targetValue = current.toFloat(),
        animationSpec = JellySpring,
        label = "sliderIndex"
    )

    fun indexAt(x: Float): Int {
        val usable = widthPx - 2f * padPx
        if (usable <= 0f) return current
        val fraction = ((x - padPx) / usable).coerceIn(0f, 1f)
        return (fraction * stepCount).roundToInt().coerceIn(0, steps - 1)
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .onSizeChanged { widthPx = it.width }
            .pointerInput(widthPx, steps) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    onValueChange(indexAt(down.position.x))
                    drag(down.id) { change ->
                        change.consume()
                        onValueChange(indexAt(change.position.x))
                    }
                }
            }
    ) {
        val trackHeight = 18.dp.toPx()
        val thumbRadius = 11.dp.toPx()
        val dotRadius = 3.dp.toPx()
        val centerY = size.height / 2f
        val startX = padPx
        val endX = size.width - padPx
        val stepPx = if (stepCount > 0) (endX - startX) / stepCount else 0f
        val thumbX = startX + stepPx * animatedIndex
        val trackTop = centerY - trackHeight / 2f
        val trackCorner = CornerRadius(trackHeight / 2f)

        // Inactive track
        drawRoundRect(
            color = ink.copy(alpha = 0.12f),
            topLeft = Offset(0f, trackTop),
            size = Size(size.width, trackHeight),
            cornerRadius = trackCorner
        )
        // Active track
        if (thumbX > 0f) {
            drawRoundRect(
                color = accent.copy(alpha = 0.9f),
                topLeft = Offset(0f, trackTop),
                size = Size(thumbX.coerceAtMost(size.width), trackHeight),
                cornerRadius = trackCorner
            )
        }
        // Stop dots
        for (i in 0 until steps) {
            val x = startX + stepPx * i
            val onActive = i <= animatedIndex + 0.5f
            drawCircle(
                color = if (onActive) Color.White.copy(alpha = 0.92f) else ink.copy(alpha = 0.35f),
                radius = dotRadius,
                center = Offset(x, centerY)
            )
        }
        // Thumb with a soft shadow
        drawCircle(
            color = Color.Black.copy(alpha = 0.10f),
            radius = thumbRadius + 1.5.dp.toPx(),
            center = Offset(thumbX, centerY + 1.dp.toPx())
        )
        drawCircle(
            color = Color.White,
            radius = thumbRadius,
            center = Offset(thumbX, centerY)
        )
    }
}

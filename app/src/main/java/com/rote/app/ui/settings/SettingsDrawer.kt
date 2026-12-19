package com.rote.app.ui.settings

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.unit.dp
import com.rote.app.ui.theme.FontSizeLevel
import com.rote.app.ui.theme.JellySpring
import com.rote.app.ui.theme.LocalRoteColors
import com.rote.app.ui.theme.LocalRoteType
import com.rote.app.ui.theme.RoteShapes
import com.rote.app.ui.theme.ThemeId
import com.rote.app.ui.theme.paletteFor
import com.rote.app.ui.theme.roteTypeFor
import kotlinx.coroutines.launch
import kotlin.math.abs

val SettingsDrawerWidth = 280.dp
val DrawerSpring = spring<Float>(dampingRatio = 0.68f, stiffness = 320f)

@Composable
fun SettingsDrawer(
    progress: Animatable<Float, AnimationVector1D>,
    drawerWidthPx: Float,
    theme: ThemeId,
    appliedFontSize: FontSizeLevel,
    onPickTheme: (ThemeId) -> Unit,
    onApplyFontSize: (FontSizeLevel) -> Unit,
    onSettle: (target: Float, initialVelocity: Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalRoteColors.current
    val type = LocalRoteType.current
    val scope = rememberCoroutineScope()
    val shape = RoundedCornerShape(RoteShapes.large)

    // Pending font-size choice: only applied to the app when 确定 is pressed.
    var pendingIndex by remember { mutableIntStateOf(appliedFontSize.ordinal) }
    val pending = FontSizeLevel.fromIndex(pendingIndex)

    Surface(
        modifier = modifier
            .shadow(
                elevation = 10.dp,
                shape = shape,
                clip = false,
                ambientColor = colors.onBackground.copy(alpha = 0.10f),
                spotColor = colors.onBackground.copy(alpha = 0.14f)
            )
            .clip(shape)
            .pointerInput(progress, drawerWidthPx, onSettle) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Main)
                    var lastX = down.position.x
                    var lastT = down.uptimeMillis
                    var vxEstimate = 0f
                    var totalDx = 0f
                    var totalDy = 0f
                    var dragging = false
                    var startProgress = progress.value
                    var lastRaw = startProgress
                    var yielded = false
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Main)
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        if (change.isConsumed) {
                            // A child (slider / scroll) owns this gesture.
                            yielded = true
                            break
                        }
                        val dt = change.uptimeMillis - lastT
                        if (dt > 0) {
                            val inst = (change.position.x - lastX) / dt * 1000f
                            vxEstimate = if (vxEstimate == 0f) inst else vxEstimate * 0.5f + inst * 0.5f
                        }
                        lastX = change.position.x
                        lastT = change.uptimeMillis
                        val delta = change.positionChange()
                        totalDx += delta.x
                        totalDy += delta.y
                        if (!dragging) {
                            val slop = viewConfiguration.touchSlop
                            if (abs(totalDy) > slop && abs(totalDy) > abs(totalDx)) {
                                yielded = true
                                break
                            }
                            if (abs(totalDx) > slop && abs(totalDx) > abs(totalDy)) {
                                dragging = true
                                startProgress = progress.value
                                scope.launch { progress.stop() }
                            }
                        }
                        if (dragging) {
                            change.consume()
                            val target = (startProgress + totalDx / drawerWidthPx).coerceIn(0f, 1f)
                            lastRaw = target
                            scope.launch { progress.snapTo(target) }
                        }
                    }
                    if (dragging && !yielded) {
                        val vx = vxEstimate
                        // Use the accumulated drag position, not progress.value: snapTo calls are
                        // launched asynchronously and may not have been applied yet on a fast flick.
                        val current = lastRaw
                        val target = when {
                            vx < -350f -> 0f
                            vx > 350f -> 1f
                            current < 0.8f -> 0f
                            else -> 1f
                        }
                        val rawV = (vx / drawerWidthPx * 0.6f).coerceIn(-6f, 6f)
                        val v0 = if (target == 1f) rawV.coerceAtLeast(0f) else rawV.coerceAtMost(0f)
                        // Settle on the parent's scope: when the panel leaves composition its own
                        // scope is cancelled and the animation would freeze mid-way.
                        onSettle(target, v0)
                    }
                }
            },
        shape = shape,
        color = colors.surface,
        shadowElevation = 0.dp
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp)
        ) {
            Spacer(Modifier.height(24.dp))
            Text(
                text = "设置",
                style = type.title,
                color = colors.onBackground
            )

            Spacer(Modifier.height(26.dp))
            Text(
                text = "主题色",
                style = type.body,
                color = colors.onBackground.copy(alpha = 0.72f)
            )
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth()
            ) {
                ThemeId.entries.forEach { id ->
                    ThemeOption(
                        id = id,
                        selected = id == theme,
                        onClick = { onPickTheme(id) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(colors.onBackground.copy(alpha = 0.08f))
            )
            Spacer(Modifier.height(24.dp))

            // The label itself is scaled to the pending size (GPU transform, no text re-layout)
            // so the user can preview it before confirming.
            val previewScale by animateFloatAsState(
                targetValue = pending.scale,
                animationSpec = JellySpring,
                label = "fontPreview"
            )
            val previewStyle = remember { roteTypeFor(1f).body }
            Box(
                modifier = Modifier.heightIn(min = 32.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = "字体大小 · ${pending.label}",
                    style = previewStyle,
                    color = colors.onBackground,
                    modifier = Modifier.graphicsLayer {
                        transformOrigin = TransformOrigin(0f, 0.5f)
                        scaleX = previewScale
                        scaleY = previewScale
                    }
                )
            }
            Spacer(Modifier.height(12.dp))
            StepSlider(
                value = pendingIndex,
                steps = FontSizeLevel.count,
                onValueChange = { pendingIndex = it }
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "点击「确定」后，全应用文字大小才会生效",
                style = type.small,
                color = colors.onBackground.copy(alpha = 0.5f)
            )
            Spacer(Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                val confirmInteraction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(RoteShapes.medium))
                        .background(colors.accent.copy(alpha = 0.36f))
                        .clickable(
                            interactionSource = confirmInteraction,
                            indication = null
                        ) {
                            onApplyFontSize(pending)
                        }
                        .padding(horizontal = 28.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "确定",
                        style = type.body,
                        color = colors.onBackground
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ThemeOption(
    id: ThemeId,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalRoteColors.current
    val type = LocalRoteType.current
    val palette = paletteFor(id)
    val interaction = remember { MutableInteractionSource() }
    val circleScale by animateFloatAsState(
        targetValue = if (selected) 1f else 0.9f,
        animationSpec = JellySpring,
        label = "swatchScale"
    )
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(RoteShapes.small))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .graphicsLayer {
                    scaleX = circleScale
                    scaleY = circleScale
                }
                .clip(CircleShape)
                .background(palette.background)
                .border(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) colors.accent else colors.onBackground.copy(alpha = 0.18f),
                    shape = CircleShape
                )
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = id.label,
            style = type.small,
            color = colors.onBackground.copy(alpha = if (selected) 0.95f else 0.65f)
        )
    }
}

package com.rote.app.ui.today

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rote.app.R
import com.rote.app.ui.calendar.CalendarCard
import com.rote.app.ui.calendar.formatHeaderFull
import com.rote.app.ui.calendar.formatHeaderShort
import com.rote.app.ui.settings.DrawerSpring
import com.rote.app.ui.settings.SettingsDrawer
import com.rote.app.ui.settings.SettingsDrawerWidth
import com.rote.app.ui.theme.CalendarCloseSpring
import com.rote.app.ui.theme.CalendarOpenSpring
import com.rote.app.ui.theme.FontSizeLevel
import com.rote.app.ui.theme.LocalRoteColors
import com.rote.app.ui.theme.LocalRoteType
import com.rote.app.ui.theme.RoteShapes
import com.rote.app.ui.theme.ThemeId
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.abs

/** Share of the pull distance spent stretching the date pill before the calendar starts to emerge. */
private const val STRETCH_PHASE = 0.4f

/**
 * Visual mappings hold still once the spring is within 3% of either end. That way the spring's
 * tiny settle oscillation never re-engages edge clipping or opens a gap at the screen edge.
 */
private const val CAL_FULL_AT = 0.97f

/** Finger travel past the 0..1 range is reduced to 12% so an edge gives a little instead of stopping dead. */
private fun rubberBandProgress(raw: Float): Float = when {
    raw > 1f -> 1f + (raw - 1f) * 0.12f
    raw < 0f -> raw * 0.12f
    else -> raw
}

@Composable
fun TodayScreen(vm: TodayViewModel) {
    val editor by vm.editor.collectAsStateWithLifecycle()
    val colors = LocalRoteColors.current
    val type = LocalRoteType.current
    val today = vm.today
    val dates = vm.datesWithContent
    val appliedFontSize = vm.fontSize ?: FontSizeLevel.DEFAULT
    val theme = vm.theme ?: ThemeId.PINK
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    var month by remember { mutableStateOf(YearMonth.from(editor.date)) }
    // Pull-down is disabled while the soft keyboard is on screen so text scrolling/selection wins.
    val imeVisible = WindowInsets.ime.getBottom(density) > 0
    // Hiding the keyboard (back press / system hide) also ends editing: focus, cursor and
    // selection go away so root gestures work immediately without a stale editing state.
    LaunchedEffect(imeVisible) {
        if (!imeVisible) {
            focusManager.clearFocus()
        }
    }

    // 0 = closed, 1 = fully open. Driven by the pull-down gesture or by tapping the date pill.
    val calProgress = remember { Animatable(0f) }
    val calRaw = calProgress.value
    val calP = calRaw.coerceIn(0f, 1f)
    val calOver = (calRaw - 1f).coerceAtLeast(0f).coerceAtMost(0.2f)
    val calUnder = (-calRaw).coerceAtLeast(0f).coerceAtMost(0.2f)
    val stretch = (calP / STRETCH_PHASE).coerceIn(0f, 1f)
    val reveal = ((calP - STRETCH_PHASE) / (CAL_FULL_AT - STRETCH_PHASE)).coerceIn(0f, 1f)

    val drawerProgress = remember { Animatable(0f) }
    val drawerWidthPx = with(density) { SettingsDrawerWidth.toPx() }
    val drawerRaw = drawerProgress.value
    val drawerP = drawerRaw.coerceIn(0f, 1f)
    val drawerOver = (drawerRaw - 1f).coerceAtLeast(0f).coerceAtMost(0.2f)

    var rootW by remember { mutableIntStateOf(0) }
    var rootH by remember { mutableIntStateOf(0) }
    var panelW by remember { mutableIntStateOf(0) }
    var panelH by remember { mutableIntStateOf(0) }
    var gearCenter by remember { mutableStateOf(Offset.Zero) }

    val dismissKeyboard = {
        focusManager.clearFocus()
        keyboard?.hide()
    }
    val openDrawer: () -> Unit = {
        dismissKeyboard()
        scope.launch { drawerProgress.animateTo(1f, DrawerSpring) }
    }
    val closeDrawer: () -> Unit = {
        scope.launch { drawerProgress.animateTo(0f, DrawerSpring) }
    }
    val settleDrawer: (Float, Float) -> Unit = { target, v0 ->
        scope.launch { drawerProgress.animateTo(target, DrawerSpring, initialVelocity = v0) }
    }
    val openCalendar: () -> Unit = {
        dismissKeyboard()
        scope.launch { calProgress.animateTo(1f, CalendarOpenSpring) }
    }
    val closeCalendar: () -> Unit = {
        scope.launch { calProgress.animateTo(0f, CalendarCloseSpring) }
    }

    val selectDate: (LocalDate) -> Unit = { date ->
        dismissKeyboard()
        vm.selectDate(date)
        month = YearMonth.from(date)
        closeCalendar()
    }
    val goToday: () -> Unit = {
        val now = LocalDate.now()
        dismissKeyboard()
        vm.selectDate(now)
        month = YearMonth.from(now)
        closeCalendar()
    }

    BackHandler(enabled = calP > 0.01f) { closeCalendar() }
    BackHandler(enabled = drawerProgress.value > 0.5f) { closeDrawer() }

    Box(
        Modifier
            .fillMaxSize()
            .background(colors.background)
            .onSizeChanged { rootW = it.width; rootH = it.height }
            .pointerInput(imeVisible) {
                // Swipe right -> settings drawer (calendar closed).
                // Swipe down (calendar closed) -> pull the calendar out; swipe up / down while the
                // calendar is open or animating -> push it back / pull it further. The gesture is
                // claimed in the Initial pass only after the direction is clear, so taps and text
                // editing keep working. Any new vertical drag immediately takes over from the
                // current progress instead of waiting for a running animation to finish.
                val pullRangePx = 300.dp.toPx()
                val flingVelocityPx = 600f
                val drawerFlingPx = 350f
                val velocityScale = 0.5f
                val maxProgressVelocity = 4f
                val slop = viewConfiguration.touchSlop
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    if (drawerProgress.value > 0.001f) return@awaitEachGesture
                    val calActive = calProgress.value > 0.01f
                    var mode = 0 // 0 undecided, 1 drawer drag, 2 calendar drag, -1 ignore
                    var totalDx = 0f
                    var totalDy = 0f
                    var startP = 0f
                    var lastRaw = 0f
                    var direction = 0 // +1 dragging down (opens), -1 dragging up (closes)
                    var lastX = down.position.x
                    var lastY = down.position.y
                    var lastT = down.uptimeMillis
                    var vxEstimate = 0f
                    var vyEstimate = 0f
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        val pressed = change.pressed
                        if (pressed) {
                            val dt = change.uptimeMillis - lastT
                            if (dt > 0) {
                                val instX = (change.position.x - lastX) / dt * 1000f
                                val instY = (change.position.y - lastY) / dt * 1000f
                                vxEstimate = if (vxEstimate == 0f) instX else vxEstimate * 0.5f + instX * 0.5f
                                vyEstimate = if (vyEstimate == 0f) instY else vyEstimate * 0.5f + instY * 0.5f
                            }
                            lastX = change.position.x
                            lastY = change.position.y
                            lastT = change.uptimeMillis
                        }
                        val delta = change.positionChange()
                        if (mode == 0) {
                            totalDx += delta.x
                            totalDy += delta.y
                            if (abs(totalDx) > slop || abs(totalDy) > slop) {
                                val horizontal = abs(totalDx) > abs(totalDy)
                                mode = when {
                                    horizontal && totalDx > slop && !calActive -> 1
                                    !horizontal && totalDy > slop && !imeVisible -> 2
                                    !horizontal && totalDy < -slop && calActive && !imeVisible -> 2
                                    else -> -1
                                }
                                when (mode) {
                                    1 -> {
                                        startP = drawerProgress.value
                                        change.consume()
                                        val raw = startP + (totalDx - slop) / drawerWidthPx
                                        lastRaw = rubberBandProgress(raw)
                                        scope.launch { drawerProgress.snapTo(lastRaw) }
                                    }
                                    2 -> {
                                        direction = if (totalDy > 0f) 1 else -1
                                        startP = calProgress.value
                                        if (direction > 0) {
                                            month = YearMonth.from(vm.editor.value.date)
                                        }
                                        change.consume()
                                        val raw = startP + (totalDy - direction * slop) / pullRangePx
                                        lastRaw = rubberBandProgress(raw)
                                        scope.launch { calProgress.snapTo(lastRaw) }
                                    }
                                    else -> return@awaitEachGesture
                                }
                            }
                            if (!pressed) break
                        } else if (mode == 1) {
                            if (!pressed) break
                            change.consume()
                            totalDx += delta.x
                            val raw = startP + (totalDx - slop) / drawerWidthPx
                            lastRaw = rubberBandProgress(raw)
                            scope.launch { drawerProgress.snapTo(lastRaw) }
                        } else if (mode == 2) {
                            if (!pressed) break
                            change.consume()
                            totalDy += delta.y
                            val raw = startP + (totalDy - direction * slop) / pullRangePx
                            lastRaw = rubberBandProgress(raw)
                            scope.launch { calProgress.snapTo(lastRaw) }
                        }
                    }
                    if (mode == 1) {
                        val vx = vxEstimate
                        val current = lastRaw.coerceIn(0f, 1f)
                        val open = when {
                            vx > drawerFlingPx -> true
                            vx < -drawerFlingPx -> false
                            else -> current > 0.35f
                        }
                        val rawV = (vx / drawerWidthPx * velocityScale)
                            .coerceIn(-maxProgressVelocity, maxProgressVelocity)
                        val v0 = if (open) rawV.coerceAtLeast(0f) else rawV.coerceAtMost(0f)
                        scope.launch {
                            drawerProgress.animateTo(
                                targetValue = if (open) 1f else 0f,
                                animationSpec = DrawerSpring,
                                initialVelocity = v0
                            )
                        }
                    } else if (mode == 2) {
                        val vy = vyEstimate
                        val current = lastRaw.coerceIn(0f, 1f)
                        val open = when {
                            vy > flingVelocityPx -> true
                            vy < -flingVelocityPx -> false
                            else -> current > 0.32f
                        }
                        // Carry the finger's release velocity into the settle animation, scaled down
                        // and clamped, and only when it points toward the target.
                        val rawV = (vy / pullRangePx * velocityScale)
                            .coerceIn(-maxProgressVelocity, maxProgressVelocity)
                        val v0 = if (open) rawV.coerceAtLeast(0f) else rawV.coerceAtMost(0f)
                        scope.launch {
                            calProgress.animateTo(
                                targetValue = if (open) 1f else 0f,
                                animationSpec = if (open) CalendarOpenSpring else CalendarCloseSpring,
                                initialVelocity = v0
                            )
                        }
                    }
                }
            }
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .imePadding()
        ) {
            HeaderRow(
                editor = editor,
                today = today,
                stretch = stretch,
                reveal = reveal,
                pillSquash = (calUnder * 1.2f).coerceIn(0f, 0.14f),
                settingsProgress = drawerP,
                onGearPositioned = { gearCenter = it },
                onOpenSettings = openDrawer,
                onOpenCalendar = {
                    month = YearMonth.from(vm.editor.value.date)
                    openCalendar()
                },
                onGoToday = goToday
            )

            EditorArea(
                editor = editor,
                today = today,
                onTextChange = vm::onContentChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            )
        }

        // Calendar scrim + card, revealed from the bottom edge of the date pill as the pull grows.
        if (calP > 0.001f) {
            val scrimInteraction = remember { MutableInteractionSource() }
            Box(
                Modifier
                    .fillMaxSize()
                    .background(colors.onBackground.copy(alpha = 0.08f * reveal))
                    .clickable(
                        interactionSource = scrimInteraction,
                        indication = null
                    ) { closeCalendar() }
            )
        }
        if (calP > 0.001f) {
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .systemBarsPadding()
                    .padding(top = 64.dp, start = 20.dp, end = 20.dp)
                    .graphicsLayer {
                        val r = reveal
                        val bounce = calOver.coerceAtMost(0.08f)
                        translationY = (1f - r) * 14.dp.toPx() - bounce * 16.dp.toPx()
                        val baseScale = 0.96f + 0.04f * r + bounce * 0.6f
                        scaleX = baseScale
                        scaleY = baseScale
                        transformOrigin = TransformOrigin(0.5f, 0f)
                    }
                    .drawWithContent {
                        if (reveal >= 0.999f) {
                            drawContent()
                        } else {
                            clipRect(top = 0f, bottom = size.height * reveal) {
                                this@drawWithContent.drawContent()
                            }
                        }
                    }
            ) {
                CalendarCard(
                    month = month,
                    selectedDate = editor.date,
                    today = today,
                    datesWithContent = dates,
                    onMonthChange = { month = it },
                    onSelectDate = selectDate,
                    shadowElevation = 8.dp * reveal
                )
            }
        }

        // Settings panel: grows out of the gear button (scaling up around the gear's centre) into a
        // centred card. The main page dims, and the gear / date pill fade as the panel takes over.
        if (drawerRaw > 0.001f) {
            val scrimInteraction = remember { MutableInteractionSource() }
            Box(
                Modifier
                    .fillMaxSize()
                    .background(colors.onBackground.copy(alpha = 0.30f * drawerP))
                    .clickable(
                        interactionSource = scrimInteraction,
                        indication = null,
                        onClick = closeDrawer
                    )
            )
            Box(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = 20.dp)
            ) {
                Box(
                    modifier = Modifier
                        .onSizeChanged { panelW = it.width; panelH = it.height }
                        .graphicsLayer {
                            val pw = panelW.toFloat()
                            val ph = panelH.toFloat()
                            if (pw <= 0f || ph <= 0f) {
                                alpha = 0f
                            } else {
                                val panelLeft = (rootW - pw) / 2f
                                val panelTop = (rootH - ph) / 2f
                                val pivotX = gearCenter.x - panelLeft
                                val pivotY = gearCenter.y - panelTop
                                transformOrigin = TransformOrigin(pivotX / pw, pivotY / ph)
                                val gearPx = 44.dp.toPx()
                                val startSx = (gearPx / pw).coerceAtMost(1f)
                                val startSy = (gearPx / ph).coerceAtMost(1f)
                                val pop = 1f + drawerOver * 0.6f
                                scaleX = (startSx + (1f - startSx) * drawerP) * pop
                                scaleY = (startSy + (1f - startSy) * drawerP) * pop
                                alpha = (drawerP * 1.8f).coerceIn(0f, 1f)
                            }
                        }
                ) {
                    SettingsDrawer(
                        progress = drawerProgress,
                        drawerWidthPx = drawerWidthPx,
                        theme = theme,
                        appliedFontSize = appliedFontSize,
                        onPickTheme = vm::pickTheme,
                        onApplyFontSize = vm::applyFontSize,
                        onSettle = settleDrawer,
                        modifier = Modifier
                            .widthIn(max = 340.dp)
                            .fillMaxWidth()
                    )
                }
            }
        }
    }
}

/**
 * Top bar: settings gear (left), "today" chip and the floating date pill (right).
 * [stretch] 0..1 expands the date pill across the whole row while the gear and chip shrink and
 * fade out; [reveal] 0..1 slides the date text down out of the pill as the calendar is pulled out.
 */
@Composable
private fun HeaderRow(
    editor: EditorState,
    today: LocalDate,
    stretch: Float,
    reveal: Float,
    pillSquash: Float,
    settingsProgress: Float,
    onGearPositioned: (Offset) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenCalendar: () -> Unit,
    onGoToday: () -> Unit
) {
    val colors = LocalRoteColors.current
    val type = LocalRoteType.current
    val density = LocalDensity.current

    var rowWidthPx by remember { mutableIntStateOf(0) }
    var baseBoxPx by remember { mutableIntStateOf(0) }
    var baseBoxHeightPx by remember { mutableIntStateOf(0) }
    var chipPx by remember { mutableIntStateOf(0) }

    val gearFullPx = with(density) { 44.dp.toPx() }
    val spacingFullPx = with(density) { 8.dp.toPx() }
    val gearAnimatedPx = gearFullPx * (1f - stretch)
    val chipAnimatedPx = if (editor.date != today) chipPx * (1f - stretch) else 0f
    val spacingAnimatedPx = spacingFullPx * (1f - stretch)
    val expandedBoxPx = (rowWidthPx - gearAnimatedPx - chipAnimatedPx - spacingAnimatedPx)
        .coerceAtLeast(baseBoxPx.toFloat())
    val boxWidthPx = baseBoxPx + (expandedBoxPx - baseBoxPx) * stretch

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 10.dp)
            .onSizeChanged { rowWidthPx = it.width },
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Settings button (top-left): narrowed + faded while the date pill stretches.
        Box(
            modifier = Modifier
                .width(with(density) { gearAnimatedPx.toDp() })
                .clipToBounds()
        ) {
            Box(
                modifier = Modifier
                    .requiredSize(44.dp)
                    .onGloballyPositioned {
                        onGearPositioned(
                            it.positionInRoot() + Offset(it.size.width / 2f, it.size.height / 2f)
                        )
                    }
                    .graphicsLayer {
                        alpha = ((1f - stretch) * (1f - settingsProgress)).coerceIn(0f, 1f)
                        translationX = -stretch * 12.dp.toPx()
                    }
                    .shadow(
                        elevation = 1.dp,
                        shape = RoundedCornerShape(16.dp),
                        clip = false,
                        ambientColor = colors.onBackground.copy(alpha = 0.08f),
                        spotColor = colors.onBackground.copy(alpha = 0.12f)
                    )
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.surface)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onOpenSettings
                    ),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_settings),
                    contentDescription = "设置",
                    modifier = Modifier.size(22.dp),
                    colorFilter = ColorFilter.tint(colors.onBackground.copy(alpha = 0.72f))
                )
            }
        }

        Spacer(Modifier.weight(1f))

        if (editor.date != today) {
            Box(
                modifier = Modifier
                    .width(with(density) { chipAnimatedPx.toDp() })
                    .clipToBounds()
            ) {
                TodayChip(
                    onClick = onGoToday,
                    modifier = Modifier
                        .wrapContentWidth(unbounded = true, align = Alignment.Start)
                        .onSizeChanged { chipPx = it.width }
                        .graphicsLayer {
                            alpha = ((1f - stretch) * (1f - settingsProgress)).coerceIn(0f, 1f)
                        }
                )
            }
            Spacer(Modifier.width(with(density) { spacingAnimatedPx.toDp() }))
        }

        // Floating date pill (top-right). At rest it wraps its text; while pulling it stretches
        // across the row and its text slides down out of the pill.
        Box(
            modifier = Modifier
                .then(
                    if (stretch > 0f && baseBoxPx > 0) {
                        Modifier.width(with(density) { boxWidthPx.toDp() })
                    } else {
                        Modifier
                    }
                )
                .graphicsLayer {
                    alpha = ((1f - reveal) * (1f - settingsProgress)).coerceIn(0f, 1f)
                    scaleX = 1f + pillSquash * 0.6f
                    scaleY = 1f - pillSquash
                    transformOrigin = TransformOrigin(0.5f, 0.5f)
                }
                .shadow(
                    elevation = 1.dp,
                    shape = RoundedCornerShape(16.dp),
                    clip = false,
                    ambientColor = colors.onBackground.copy(alpha = 0.08f),
                    spotColor = colors.onBackground.copy(alpha = 0.12f)
                )
                .clip(RoundedCornerShape(16.dp))
                .background(colors.surface)
                .onSizeChanged {
                    if (stretch <= 0f) {
                        baseBoxPx = it.width
                        baseBoxHeightPx = it.height
                    }
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onOpenCalendar
                )
                .padding(horizontal = 14.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            val dateText = if (editor.date == today) {
                formatHeaderShort(editor.date)
            } else {
                formatHeaderFull(editor.date)
            }
            // Invisible placeholder reserves the pill's size; the visible text is drawn on a Canvas
            // so it can be clipped to the pill bounds while sliding down.
            Text(
                text = dateText,
                style = type.dateTitle,
                color = Color.Transparent
            )
            val measurer = rememberTextMeasurer()
            val layout = remember(dateText, type.dateTitle) {
                measurer.measure(AnnotatedString(dateText), style = type.dateTitle)
            }
            Canvas(Modifier.matchParentSize()) {
                val x = (size.width - layout.size.width) / 2f
                val y = (size.height - layout.size.height) / 2f
                clipRect(left = 0f, top = 0f, right = size.width, bottom = size.height) {
                    translate(top = baseBoxHeightPx * reveal) {
                        drawText(
                            textLayoutResult = layout,
                            color = colors.onBackground.copy(
                                alpha = (1f - reveal * 1.15f).coerceIn(0f, 1f)
                            ),
                            topLeft = Offset(x, y)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TodayChip(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = LocalRoteColors.current
    val type = LocalRoteType.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(colors.accent.copy(alpha = 0.32f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            text = "今天",
            style = type.chip,
            color = colors.onBackground
        )
    }
}

@Composable
private fun EditorArea(
    editor: EditorState,
    today: LocalDate,
    onTextChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalRoteColors.current
    val type = LocalRoteType.current

    var fieldValue by remember(editor.date) { mutableStateOf(TextFieldValue(editor.text)) }
    LaunchedEffect(editor.date, editor.revision) {
        if (fieldValue.text != editor.text) {
            fieldValue = TextFieldValue(editor.text, selection = TextRange(editor.text.length))
        }
    }

    val style = type.editor.copy(color = colors.onBackground)
    val placeholder = if (editor.date == today) "今天想写点什么？" else "这一天，想写点什么？"

    Box(modifier) {
        BasicTextField(
            value = fieldValue,
            onValueChange = { newValue ->
                fieldValue = newValue
                onTextChange(newValue.text)
            },
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 14.dp),
            textStyle = style,
            cursorBrush = SolidColor(colors.accent),
            decorationBox = { innerTextField ->
                Box(Modifier.fillMaxSize()) {
                    if (fieldValue.text.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = style.copy(color = colors.onBackground.copy(alpha = 0.32f)),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    innerTextField()
                }
            }
        )
    }
}

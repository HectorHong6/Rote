package com.rote.app.ui.calendar

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.rote.app.R
import com.rote.app.ui.theme.LocalRoteColors
import com.rote.app.ui.theme.LocalRoteType
import com.rote.app.ui.theme.RoteShapes
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth

private val WeekdayLabels = listOf("一", "二", "三", "四", "五", "六", "日")

fun weekdayZh(dayOfWeek: DayOfWeek): String = when (dayOfWeek) {
    DayOfWeek.MONDAY -> "周一"
    DayOfWeek.TUESDAY -> "周二"
    DayOfWeek.WEDNESDAY -> "周三"
    DayOfWeek.THURSDAY -> "周四"
    DayOfWeek.FRIDAY -> "周五"
    DayOfWeek.SATURDAY -> "周六"
    DayOfWeek.SUNDAY -> "周日"
}

/** "12月19日 周六" */
fun formatHeaderShort(date: LocalDate): String =
    "${date.monthValue}月${date.dayOfMonth}日 ${weekdayZh(date.dayOfWeek)}"

/** "2026年12月18日 周五" */
fun formatHeaderFull(date: LocalDate): String =
    "${date.year}年${date.monthValue}月${date.dayOfMonth}日 ${weekdayZh(date.dayOfWeek)}"

/** "2026年12月" */
fun formatMonthTitle(month: YearMonth): String = "${month.year}年${month.monthValue}月"

/**
 * Floating full-month calendar card. Tap a day to pick it; swipe up or tap outside to dismiss
 * (the swipe is handled by TodayScreen's shared gesture so it can hand velocity to the animation).
 */
@Composable
fun CalendarCard(
    month: YearMonth,
    selectedDate: LocalDate,
    today: LocalDate,
    datesWithContent: Set<String>,
    onMonthChange: (YearMonth) -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    shadowElevation: Dp = 8.dp
) {
    val colors = LocalRoteColors.current
    val type = LocalRoteType.current
    val shape = RoundedCornerShape(RoteShapes.large)

    Surface(
        modifier = modifier
            .widthIn(max = 400.dp)
            .fillMaxWidth()
            .shadow(
                elevation = shadowElevation,
                shape = shape,
                clip = false,
                ambientColor = colors.onBackground.copy(alpha = 0.10f),
                spotColor = colors.onBackground.copy(alpha = 0.14f)
            )
            .clip(shape),
        shape = shape,
        color = colors.surface,
        shadowElevation = 0.dp
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                NavButton(
                    iconRes = R.drawable.ic_chevron_left,
                    description = "上一月"
                ) { onMonthChange(month.minusMonths(1)) }
                Text(
                    text = formatMonthTitle(month),
                    style = type.monthTitle,
                    color = colors.onBackground,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f)
                )
                NavButton(
                    iconRes = R.drawable.ic_chevron_right,
                    description = "下一月"
                ) { onMonthChange(month.plusMonths(1)) }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .height(26.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                WeekdayLabels.forEach { label ->
                    Text(
                        text = label,
                        modifier = Modifier.weight(1f),
                        style = type.weekday,
                        color = colors.onBackground.copy(alpha = 0.5f),
                        textAlign = TextAlign.Center
                    )
                }
            }

            AnimatedContent(
                targetState = month,
                transitionSpec = {
                    val dir = if (targetState > initialState) 1 else -1
                    (slideInHorizontally(
                        animationSpec = spring(dampingRatio = 0.6f, stiffness = 320f)
                    ) { full -> full * dir / 2 } + fadeIn(tween(150))).togetherWith(
                        slideOutHorizontally(animationSpec = tween(170)) { full -> -full * dir / 3 } + fadeOut(tween(120))
                    )
                },
                label = "monthGrid"
            ) { shownMonth ->
                MonthGrid(
                    month = shownMonth,
                    selectedDate = selectedDate,
                    today = today,
                    datesWithContent = datesWithContent,
                    onSelectDate = onSelectDate
                )
            }
        }
    }
}

@Composable
private fun NavButton(
    iconRes: Int,
    description: String,
    onClick: () -> Unit
) {
    val colors = LocalRoteColors.current
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .clickable(
                enabled = true,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(iconRes),
            contentDescription = description,
            modifier = Modifier.size(22.dp),
            colorFilter = ColorFilter.tint(colors.onBackground.copy(alpha = 0.7f))
        )
    }
}

@Composable
private fun MonthGrid(
    month: YearMonth,
    selectedDate: LocalDate,
    today: LocalDate,
    datesWithContent: Set<String>,
    onSelectDate: (LocalDate) -> Unit
) {
    val leading = month.atDay(1).dayOfWeek.value - 1 // Monday-first
    val daysInMonth = month.lengthOfMonth()
    Column(
        Modifier
            .fillMaxWidth()
            .height(264.dp) // always 6 rows so switching months does not jump
    ) {
        for (row in 0 until 6) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(44.dp)
            ) {
                for (col in 0 until 7) {
                    val day = row * 7 + col - leading + 1
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center
                    ) {
                        if (day in 1..daysInMonth) {
                            val date = month.atDay(day)
                            DayCell(
                                dayNumber = day,
                                selected = date == selectedDate,
                                isToday = date == today,
                                hasContent = date.toString() in datesWithContent,
                                onClick = { onSelectDate(date) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCell(
    dayNumber: Int,
    selected: Boolean,
    isToday: Boolean,
    hasContent: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalRoteColors.current
    val type = LocalRoteType.current
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            Modifier
                .matchParentSize()
                .padding(2.dp)
        ) {
            val radius = size.minDimension / 2f
            if (hasContent) {
                drawCircle(color = colors.accent.copy(alpha = 0.35f), radius = radius)
            }
            when {
                selected -> drawCircle(
                    color = colors.accent,
                    radius = radius - 0.8.dp.toPx(),
                    style = Stroke(width = 1.6.dp.toPx())
                )
                isToday -> drawCircle(
                    color = colors.accent.copy(alpha = 0.85f),
                    radius = radius - 0.55.dp.toPx(),
                    style = Stroke(width = 1.1.dp.toPx())
                )
            }
        }
        Text(
            text = dayNumber.toString(),
            style = type.dayNumber,
            fontWeight = if (selected || isToday) FontWeight.Medium else FontWeight.Normal,
            color = colors.onBackground.copy(alpha = if (selected) 1f else 0.86f)
        )
    }
}

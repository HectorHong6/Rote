package com.rote.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp
import com.rote.app.R

/** Five discrete font-size stops; everything scales by [scale]. */
enum class FontSizeLevel(val key: String, val label: String, val scale: Float) {
    SMALL("small", "小", 0.86f),
    MEDIUM_SMALL("medium_small", "偏小", 0.93f),
    DEFAULT("default", "默认", 1.0f),
    MEDIUM_LARGE("medium_large", "偏大", 1.08f),
    LARGE("large", "大", 1.18f);

    companion object {
        val count: Int get() = entries.size

        fun fromKey(key: String?): FontSizeLevel = entries.firstOrNull { it.key == key } ?: DEFAULT

        fun fromIndex(index: Int): FontSizeLevel = entries[index.coerceIn(0, entries.lastIndex)]
    }
}

val RoteSerif = FontFamily(
    Font(R.font.noto_serif_sc_regular, FontWeight.Normal),
    Font(R.font.noto_serif_sc_medium, FontWeight.Medium)
)

val RoteTypography = Typography()

@Immutable
data class RoteType(
    val editor: TextStyle,
    val quote: TextStyle,
    val quoteSource: TextStyle,
    val dateTitle: TextStyle,
    val monthTitle: TextStyle,
    val weekday: TextStyle,
    val dayNumber: TextStyle,
    val chip: TextStyle,
    val title: TextStyle,
    val body: TextStyle,
    val small: TextStyle
)

private fun TextStyle.scaledBy(scale: Float): TextStyle = copy(
    fontSize = if (fontSize.isSpecified) fontSize * scale else fontSize,
    lineHeight = if (lineHeight.isSpecified) lineHeight * scale else lineHeight
)

private val BaseType = RoteType(
    editor = TextStyle(
        fontFamily = RoteSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 19.sp,
        lineHeight = 32.sp,
        letterSpacing = 0.2.sp
    ),
    quote = TextStyle(
        fontFamily = RoteSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 23.sp,
        lineHeight = 38.sp,
        letterSpacing = 0.6.sp
    ),
    quoteSource = TextStyle(
        fontFamily = RoteSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.4.sp
    ),
    dateTitle = TextStyle(
        fontFamily = RoteSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 17.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.3.sp
    ),
    monthTitle = TextStyle(
        fontFamily = RoteSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.4.sp
    ),
    weekday = TextStyle(
        fontFamily = RoteSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.5.sp
    ),
    dayNumber = TextStyle(
        fontFamily = RoteSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    chip = TextStyle(
        fontFamily = RoteSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.3.sp
    ),
    title = TextStyle(
        fontFamily = RoteSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 20.sp,
        lineHeight = 28.sp,
        letterSpacing = 0.5.sp
    ),
    body = TextStyle(
        fontFamily = RoteSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.3.sp
    ),
    small = TextStyle(
        fontFamily = RoteSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.3.sp
    )
)

fun roteTypeFor(scale: Float): RoteType {
    if (scale == 1f) return BaseType
    return RoteType(
        editor = BaseType.editor.scaledBy(scale),
        quote = BaseType.quote.scaledBy(scale),
        quoteSource = BaseType.quoteSource.scaledBy(scale),
        dateTitle = BaseType.dateTitle.scaledBy(scale),
        monthTitle = BaseType.monthTitle.scaledBy(scale),
        weekday = BaseType.weekday.scaledBy(scale),
        dayNumber = BaseType.dayNumber.scaledBy(scale),
        chip = BaseType.chip.scaledBy(scale),
        title = BaseType.title.scaledBy(scale),
        body = BaseType.body.scaledBy(scale),
        small = BaseType.small.scaledBy(scale)
    )
}

val LocalRoteType = staticCompositionLocalOf { BaseType }

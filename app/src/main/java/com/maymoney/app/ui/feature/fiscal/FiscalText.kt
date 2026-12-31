package com.maymoney.app.ui.feature.fiscal

import com.maymoney.app.ui.components.PROPORTIONAL_DIGITS
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.maymoney.app.ui.components.WebText
import com.maymoney.app.ui.components.webLineBox
import com.maymoney.app.ui.theme.Vazirmatn

/*
 * ابزار مشترک متن و جعبهٔ صفحه‌های «سال مالی و دوره‌ها». اندازه‌ها px وب‌اند (rem برنامه = ۱۵px؛ CSS px = dp). مرجع این صفحه‌ها
 * موبایل و بی‌hinting گرفته شده، پس متن با `WebText.Motion` (advanceهای خطی مثل WebView) رسم می‌شود؛ `font-mono` WebView =
 * وزیرمتن + `tnum`.
 */

internal fun fiscalStyle(
    size: Float,
    color: Color,
    weight: FontWeight,
    lineHeight: Float,
    mono: Boolean = false,
    tracking: Float = 0f,
    align: TextAlign = TextAlign.Start,
) = TextStyle(
    fontFamily = Vazirmatn,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    letterSpacing = if (tracking != 0f) tracking.em else TextStyle.Default.letterSpacing,
    color = color,
    fontFeatureSettings = PROPORTIONAL_DIGITS,
    textDirection = TextDirection.Rtl,
    textAlign = align,
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
    textMotion = WebText.Motion,
)

/** متن یک‌خطی (پیش‌فرض) یا چندخطی با اندازه/ارتفاع خط px وب؛ ارتفاع دقیقاً جعبهٔ سطر CSS ([webLineBox]). */
@Composable
internal fun FT(
    text: String,
    size: Float,
    color: Color,
    weight: FontWeight = FontWeight.Normal,
    lineHeight: Float = size * 1.5f,
    mono: Boolean = false,
    modifier: Modifier = Modifier,
    maxLines: Int = 1,
    tracking: Float = 0f,
    align: TextAlign = TextAlign.Start,
) {
    // UI-M7: «ریال» کوچک‌تر/کم‌رنگ‌تر و صفر کم‌رنگ مثل مبلغ مشترک (WebText خانه).
    val (amountText, amountColor) = com.maymoney.app.ui.feature.home.amountStyled(text, size, color)
    Text(
        text = amountText,
        modifier = modifier.webLineBox(size, lineHeight),
        maxLines = maxLines,
        softWrap = maxLines > 1,
        overflow = if (maxLines > 1) TextOverflow.Ellipsis else TextOverflow.Clip,
        style = fiscalStyle(size, amountColor, weight, lineHeight, mono, tracking, align),
    )
}

@Composable
internal fun Modifier.fiscalTap(onClick: () -> Unit): Modifier =
    this.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)

/** جعبه با پس‌زمینه و حاشیهٔ ۱dp (حاشیهٔ Compose روی محتوا کشیده می‌شود؛ پدینگ جعبه‌های حاشیه‌دار ۱dp بیشتر از CSS است). */
internal fun Modifier.fiscalBox(bg: Color?, border: Color?, shape: Shape): Modifier {
    var m = this.clip(shape)
    if (bg != null) m = m.background(bg)
    if (border != null) m = m.border(1.dp, border, shape)
    return m
}

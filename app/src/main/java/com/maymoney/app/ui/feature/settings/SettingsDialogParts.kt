package com.maymoney.app.ui.feature.settings

import com.maymoney.app.ui.components.appButtonSurface
import com.maymoney.app.ui.feature.home.softCard
import com.maymoney.app.ui.components.PROPORTIONAL_DIGITS
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LucideIcon
import com.maymoney.app.ui.components.WebText
import com.maymoney.app.ui.components.webLineBox
import com.maymoney.app.ui.theme.Vazirmatn

/*
 * قطعه‌های مشترک پنجره‌های نوشتنی «تنظیمات پایه» (فاز C، C-8؛ `Rq`/`Oq` در 067). اندازه‌ها px CSS با ریشهٔ ۱۵px (`p-5` = ۱۸٫۷۵،
 * `text-xs` = ۱۱٫۲۵/۱۵، `rounded-3xl` = ۲۲٫۵). حاشیهٔ ۱px CSS درون جعبه است، پس پدینگ Compose = پدینگ CSS + ۱.
 */

@Composable
internal fun Modifier.settingsTap(enabled: Boolean = true, onClick: () -> Unit): Modifier =
    this.clickable(enabled = enabled, interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)

internal fun Modifier.settingsBox(bg: Color?, border: Color?, radius: Dp): Modifier {
    val shape = RoundedCornerShape(radius)
    var m = this.clip(shape)
    if (bg != null) m = m.background(bg)
    if (border != null) m = m.border(1.dp, border, shape)
    return m
}

internal fun settingsStyle(size: Float, lineHeight: Float, color: Color, weight: FontWeight, mono: Boolean, align: TextAlign) = TextStyle(
    fontFamily = Vazirmatn,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    color = color,
    fontFeatureSettings = PROPORTIONAL_DIGITS,
    textDirection = TextDirection.Rtl,
    textAlign = align,
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
    textMotion = WebText.Motion,
)

/** متن یک‌سطری با جعبهٔ سطر CSS (`webLineBox`)؛ [mono] = `font-mono` (ارقام `tnum`). */
@Composable
internal fun ST(
    text: String,
    size: Float,
    color: Color,
    weight: FontWeight = FontWeight.Normal,
    lineHeight: Float = size * 1.5f,
    mono: Boolean = false,
    align: TextAlign = TextAlign.Start,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        modifier = modifier.webLineBox(size, lineHeight),
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Clip,
        style = settingsStyle(size, lineHeight, color, weight, mono, align),
    )
}

/**
 * لایهٔ پنجره: [fullPage] ⇒ لایهٔ تمام‌صفحهٔ 210 (کارت تمام عرض و ارتفاع، بی حاشیه و گوشه، پدینگ ۱۸٫۷۵، اسکرول)؛ وگرنه پرده
 * (`p-4`) و کارت `max-w-sm` (۳۶۰) وسط صفحه با حاشیهٔ ۱، گوشهٔ ۲۲٫۵ و سایهٔ `shadow-2xl`. لمس پرده چیزی را نمی‌بندد (WebView
 * کلیک بیرون ندارد) و با `pointerInput` به صفحهٔ زیرین نمی‌رسد. [bottomGap] فاصلهٔ پایانی اضافه (مثلاً ۱۵ از `space-y-4` روی
 * دکمه‌ای که عنصر پنهان پس از آن دارد).
 */
@Composable
internal fun SettingsDialogFrame(
    p: SettingsDialogPalette,
    fullPage: Boolean,
    modifier: Modifier = Modifier,
    bottomGap: Dp = 0.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        // UI-M7: پالت خانهٔ همین تم (رنگ صفر/«ریال» مبلغ‌ها؛ پیش‌فرض تیره بود).
        com.maymoney.app.ui.feature.home.LocalHomePalette provides com.maymoney.app.ui.feature.home.homePaletteFor(p.isLight),
        LocalDensity provides Density(density.density, fontScale = 1f),
    ) {
        if (fullPage) {
            Column(
                modifier = modifier.fillMaxSize().background(p.Card).pointerInput(Unit) { detectTapGestures { } }
                    .verticalScroll(rememberScrollState()).padding(18.75.dp),
            ) {
                content()
                Spacer(Modifier.height(bottomGap))
            }
        } else {
            Box(
                modifier = modifier.fillMaxSize().background(p.Scrim).pointerInput(Unit) { detectTapGestures { } }.padding(15.dp),
                contentAlignment = Alignment.Center,
            ) {
                val shape = RoundedCornerShape(22.5.dp)
                Column(
                    modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth()
                        .shadow(25.dp, shape, ambientColor = Color(0x40000000), spotColor = Color(0x40000000))
                        .softCard(p.isLight, RoundedCornerShape(22.5.dp), p.Card).padding(19.75.dp),
                ) {
                    content()
                    Spacer(Modifier.height(bottomGap))
                }
            }
        }
    }
}

/** سربرگ: جعبهٔ آیکون ۳۰ (گوشهٔ ۱۱٫۲۵، آیکون ۱۸)، فاصلهٔ ۷٫۵ و عنوان ۱۳٫۱۲۵/۹۰۰؛ «×» ۲۷٫۳ (آیکون ۱۶)؛ `pb-3` و خط پایین ۱px، سپس ۱۵. */
@Composable
internal fun SettingsDialogHeader(title: String, icon: Lucide, boxBg: Color, iconColor: Color, p: SettingsDialogPalette, onClose: () -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().height(30.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(30.dp).settingsBox(boxBg, null, 11.25.dp), contentAlignment = Alignment.Center) {
                LucideIcon(icon, 18.dp, iconColor)
            }
            Spacer(Modifier.width(7.5.dp))
            ST(title, 13.125f, p.Title, FontWeight.Black, lineHeight = 18.75f)
            Spacer(Modifier.weight(1f))
            Box(
                Modifier.size(27.25.dp).settingsBox(p.CloseBg, null, 7.5.dp).settingsTap(onClick = onClose)
                    .semantics { contentDescription = "بستن" },
                contentAlignment = Alignment.Center,
            ) {
                LucideIcon(Lucide.X, 16.dp, p.CloseIcon)
            }
        }
        Spacer(Modifier.height(11.25.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(p.HeaderBorder))
    }
    Spacer(Modifier.height(15.dp))
}

/**
 * کادر تیک بومی Chromium ۱۵×۱۵ با `accent-*`: روشن = پر با رنگ [accent] و تیک سفید؛ خاموش = زمینهٔ [p].CheckOffBg با حاشیهٔ ۱؛
 * [enabled] نادرست ⇒ `disabled:opacity-50`. گوشهٔ ۲.
 */
@Composable
internal fun SettingsCheckbox(checked: Boolean, accent: Color, p: SettingsDialogPalette, enabled: Boolean = true) {
    val shape = RoundedCornerShape(2.dp)
    Box(
        Modifier.size(15.dp).alpha(if (enabled) 1f else 0.5f)
            .then(if (checked) Modifier.clip(shape).background(accent) else Modifier.settingsBox(p.CheckOffBg, p.CheckOffBorder, 2.dp)),
    ) {
        if (checked) {
            Canvas(Modifier.fillMaxSize()) {
                val s = size.width / 15f
                val path = Path().apply {
                    moveTo(3.4f * s, 7.6f * s)
                    lineTo(6.1f * s, 10.3f * s)
                    lineTo(11.6f * s, 4.6f * s)
                }
                drawPath(path, Color.White, style = Stroke(width = 2.1f * s, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
    }
}

/**
 * ردیف کلید (`label` با `p-3`، حاشیه، گوشهٔ ۱۵): عنوان ۱۱٫۲۵/۷۰۰ و زیرنویس ۱۱ (سطر ۱۵٫۷ خط اسپن درون‌خطی)، کادر تیک در چپ.
 * [dimmed] = `opacity-70` (اثر انگشت بی PIN آماده).
 */
@Composable
internal fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    accent: Color,
    p: SettingsDialogPalette,
    enabled: Boolean = true,
    dimmed: Boolean = false,
    onToggle: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().alpha(if (dimmed) 0.7f else 1f).settingsBox(p.RowBg, p.RowBorder, 15.dp)
            .settingsTap(enabled) { onToggle(!checked) }
            .semantics {
                role = Role.Checkbox
                stateDescription = if (checked) "on" else "off"
            }
            .padding(12.25.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            ST(title, 11.25f, p.RowTitle, FontWeight.Bold, lineHeight = 15f)
            ST(subtitle, 11f, p.RowSubtitle, lineHeight = 15.7f)
        }
        Spacer(Modifier.width(8.dp))
        SettingsCheckbox(checked, accent, p, enabled)
    }
}

/** جعبهٔ فیلد (`p-3 rounded-2xl` با حاشیه و `space-y-2`). */
@Composable
internal fun SettingsFieldBox(p: SettingsDialogPalette, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().settingsBox(p.RowBg, p.RowBorder, 15.dp).padding(12.25.dp),
        verticalArrangement = Arrangement.spacedBy(7.5.dp),
        content = content,
    )
}

/** دکمهٔ پهن `py-2.5 rounded-xl` (۳۳٫۸) با متن ۱۱٫۲۵/۷۰۰. */
@Composable
internal fun SettingsWideButton(text: String, bg: Color, fg: Color, onClick: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().height(33.75.dp).appButtonSurface(bg, RoundedCornerShape(11.25.dp)).settingsTap(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        ST(text, 11.25f, fg, FontWeight.Bold, lineHeight = 15f)
    }
}

/** آیکون چشم سفارشی 067 (`hnPinVisibilityControl`، `absolute left-3`؛ در RTL انتها): چشم Lucide و خط مورب وقتی رمز دیده می‌شود. */
@Composable
internal fun BoxScope.SettingsEye(visible: Boolean, color: Color, label: String, onClick: () -> Unit) {
    Box(
        Modifier.align(Alignment.CenterEnd).padding(end = 12.25.dp).size(26.25.dp).clip(RoundedCornerShape(7.5.dp))
            .settingsTap(onClick = onClick).semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        LucideIcon(Lucide.Eye, 18.75.dp, color)
        if (visible) {
            Canvas(Modifier.size(18.75.dp)) {
                val f = size.width / 24f
                drawLine(color, Offset(3f * f, 3f * f), Offset(21f * f, 21f * f), strokeWidth = 2f * f, cap = StrokeCap.Round)
            }
        }
    }
}

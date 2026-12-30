package com.maymoney.app.ui.feature.home

import com.maymoney.app.ui.motion.pressScale
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.LinearGradientShader
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LucideIcon
import com.maymoney.app.ui.components.WebText as WebMetrics
import com.maymoney.app.ui.components.webLineBox
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * کارت‌های ثابت «چک‌ها» و «پیامبانک» (اسکریپت `090-hesabno-fixed-dashboard`) و نوار «طلب و بدهی اشخاص»
 * (ویجت `receivablesPayables`)، با اندازه‌های computed صفحهٔ WebView در ۳۹۳dp.
 *
 * در CSS، padding داخل border است؛ برای همین هرجا border یک‌پیکسلی هست، padding یک dp بیشتر گذاشته شده.
 */
@Composable
internal fun FixedDashboardCards(cards: HomeCardsUi, onAction: (HomeAction) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(11.25.dp)) {
        FixedCard(
            title = "چک‌ها",
            rows = listOf("چک سررسید نزدیک" to cards.checkNear, "پرداختی پیش‌رو" to cards.checkOutgoing, "چک‌های دریافتنی" to cards.checkReceived),
            modifier = Modifier.weight(1f),
        ) { onAction(HomeAction.Checks) }
        FixedCard(
            title = "پیامبانک",
            rows = listOf("صندوق پیامک‌ها" to cards.smsInbox, "نیازمند ثبت" to cards.smsPending, "ثبت‌شده‌ها" to cards.smsRegistered),
            modifier = Modifier.weight(1f),
        ) { onAction(HomeAction.PayamBank) }
    }
}

@Composable
@ReadOnlyComposable
private fun badgeColors(index: Int): Pair<Color, Color> = when (index) {
    0 -> HomeColors.BadgeRoseBg to HomeColors.BadgeRoseText
    1 -> HomeColors.BadgeAmberBg to HomeColors.BadgeAmberText
    else -> HomeColors.BadgeGreenBg to HomeColors.BadgeGreenText
}

@Composable
private fun FixedCard(title: String, rows: List<Pair<String, String>>, modifier: Modifier, onClick: () -> Unit) {
    // نمونهٔ طراحی: گوشهٔ کارت ۱۶dp (پیش‌تر ۱۸٫۷۵).
    val shape = com.maymoney.app.ui.components.AppButtonDefaults.CardShape
    val source = com.maymoney.app.ui.motion.rememberPressSource()
    Column(
        modifier = modifier
            .then(Modifier.pressScale(source))
            .clip(shape)
            .background(CssAngleGradient(145f, listOf(HomeColors.FixedCardStart, HomeColors.FixedCardEnd)))
            .border(1.dp, HomeColors.FixedCardBorder, shape)
            .clickable(interactionSource = source, indication = null, onClick = onClick)
            .padding(horizontal = 14.5.dp, vertical = 13.75.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.25.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            WebText(title, 12.3f, HomeColors.FixedCardTitle, HomeColors.FixedCardTitleWeight, lineHeight = 18.45f)
            WebText("‹", 18.75f, HomeColors.FixedCardArrow, HomeColors.FixedCardTitleWeight, lineHeight = 18.75f)
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(HomeColors.FixedCardHeaderLine))
        rows.forEachIndexed { index, (label, count) ->
            val (badgeBg, badgeText) = badgeColors(index)
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 9.3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.25.dp),
            ) {
                WebText(label, 10.8f, HomeColors.FixedCardLabel, HomeColors.FixedCardLabelWeight, lineHeight = 16.2f, modifier = Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 23.25.dp)
                        .height(23.25.dp)
                        .clip(RoundedCornerShape(50))
                        .background(badgeBg)
                        .padding(horizontal = 5.25.dp),
                    contentAlignment = Alignment.Center,
                ) { WebText(count, 10.8f, badgeText, HomeColors.FixedCardTitleWeight, lineHeight = 16.2f) }
            }
        }
    }
}

/**
 * پوستهٔ مشترک ویجت‌ها (`Ji`): دکمهٔ «…» در گوشهٔ چپ، آیکون و عنوان (و نشان) در راست، دکمهٔ عنوان در چپ، سپس بدنه.
 * [compact] همان `hesabno-compact-widget-header` اسکریپت 127 (عنوان چندخطی با line-height ۱٫۴، تراز بالا، فاصلهٔ ۶).
 */
/** قلم نشان عنوان ویجت (`text-[10px]`)، همه‌جا، حتی وقتی نشان در عنوان فشرده به سطر دوم می‌رود. */
internal const val WIDGET_BADGE_FONT_PX = 10f

/**
 * اشکال WebView (فقط سند؛ گذر میانی): اسکریپت 240 (`numeric-text-auto-fit`) پهنای در دسترس هر `.font-mono` را «پهنای والد flex منهای
 * پهنای خواهرها» می‌گیرد و `flex-wrap` را نمی‌بیند؛ نشان «۱ وام فعال» کارت وام‌ها که زیر عنوان به سطر دوم رفته و جا دارد، تا کف
 * ۷px کوچک می‌شود (مرجع موبایل `home-*.txt`: `text-[10px]` با computed ۷px). Native همان ۱۰px را نگه می‌دارد.
 */
internal const val WEBVIEW_WRAPPED_BADGE_FONT_PX = 7f

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun WidgetCard(
    /** کلید `hesabno:homeWidgets` برای منوی «…» (فاز C، C-8b). */
    menuKey: String,
    title: String,
    icon: Lucide,
    iconTint: Color,
    onHeaderClick: (() -> Unit)?,
    badge: String? = null,
    action: WidgetHeaderAction? = null,
    compact: Boolean = false,
    badgeStyle: WidgetBadgeStyle = WidgetBadgeStyle.Plain,
    iconContent: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    // نمونهٔ طراحی (مالک ۲۰۲۶-۱۲-۳۰): گوشهٔ کارت ۱۶dp (پیش‌تر ۲۲٫۵).
    val shape = com.maymoney.app.ui.components.AppButtonDefaults.CardShape
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(HomeColors.WidgetSurface)
            .border(1.dp, HomeColors.Border, shape),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (onHeaderClick != null) Modifier.clickable(onClick = onHeaderClick) else Modifier)
                    .padding(end = 30.dp, bottom = 11.25.dp),
                verticalAlignment = if (compact) Alignment.Top else Alignment.CenterVertically,
                horizontalArrangement = if (compact) Arrangement.spacedBy(6.dp) else Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = if (compact) Modifier.weight(1f) else Modifier.weight(1f, fill = false),
                    verticalAlignment = if (compact) Alignment.Top else Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.375.dp),
                ) {
                    IconBox(30.dp, HomeColors.Chip, HomeColors.WidgetIconBorder) { iconContent?.invoke() ?: LucideIcon(icon, 16.dp, iconTint) }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(7.5.dp),
                        verticalArrangement = Arrangement.spacedBy(7.5.dp),
                    ) {
                        if (compact) {
                            Text(
                                title,
                                modifier = Modifier.webLineBox(13.125f, 18.375f),
                                style = TextStyle(
                                    fontSize = 13.125.sp,
                                    lineHeight = 18.375.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = HomeColors.TextPrimary,
                                    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
                                    textMotion = WebMetrics.Motion,
                                ),
                            )
                        } else {
                            WebText(title, 13.125f, HomeColors.TextPrimary, FontWeight.Bold, lineHeight = 18.75f,
                                modifier = Modifier.align(Alignment.CenterVertically))
                        }
                        if (badge != null) {
                            Box(
                                modifier = Modifier
                                    .then(if (compact) Modifier else Modifier.align(Alignment.CenterVertically))
                                    .clip(RoundedCornerShape(50))
                                    .background(badgeStyle.background())
                                    .padding(horizontal = 5.625.dp),
                            ) {
                                WebText(badge, WIDGET_BADGE_FONT_PX, badgeStyle.text(), if (badgeStyle.bold) FontWeight.Bold else FontWeight.Normal, lineHeight = 15f)
                            }
                        }
                    }
                }
                if (action != null) WidgetActionButton(action, compact)
            }
            content()
        }
        // absolute left-2.5 top-2.5 (نسبت به لبهٔ داخلی border).
        WidgetMenuButton(menuKey, Modifier.align(Alignment.TopEnd).padding(top = 10.375.dp, end = 10.375.dp))
    }
}

/** دکمهٔ عنوان ویجت («تنظیم میانبرها»، «مشاهده سررسیدها»…)؛ فشرده با CSS اسکریپت 127. */
@Composable
private fun WidgetActionButton(action: WidgetHeaderAction, compact: Boolean) {
    val shape = RoundedCornerShape(11.25.dp)
    Row(
        modifier = Modifier
            .clip(shape)
            .background(action.background ?: HomeColors.WidgetActionBg)
            .then(if (action.background == null) Modifier.border(1.dp, HomeColors.WidgetActionBorder, shape) else Modifier)
            .clickable(onClick = action.onClick)
            .padding(
                horizontal = if (compact) 8.dp else 10.375.dp,
                vertical = if (compact) 4.dp else 4.75.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 1.875.dp),
    ) {
        // دکمهٔ خاکستری: برچسب در span بی‌کلاس است (تم روشن ۵۰۰ و رنگ اصلاح‌شدهٔ کنتراست)؛ دکمهٔ رنگی وزن خودش را دارد.
        val labelWeight = if (action.background == null) HomeColors.WidgetActionWeight else FontWeight.Bold
        val labelColor = action.labelColor ?: action.color
        if (compact) {
            WebText(action.label, 10f, labelColor, labelWeight, lineHeight = 12.5f)
            if (action.background == null) LucideIcon(Lucide.ChevronLeft, 11.dp, action.color)
        } else {
            WebText(action.label, 11.25f, labelColor, labelWeight, lineHeight = 15f)
            LucideIcon(Lucide.ChevronLeft, 13.dp, action.color)
        }
    }
}

/** نوار «طلب و بدهی اشخاص». */
@Composable
internal fun ReceivablesPayablesWidget(cards: HomeCardsUi, onAction: (HomeAction) -> Unit) {
    val open = { onAction(HomeAction.Accounts) }
    WidgetCard(menuKey = "receivablesPayables", title = "طلب و بدهی اشخاص", icon = Lucide.Users, iconTint = HomeColors.EmeraldStrong, onHeaderClick = open) {
        val shape = RoundedCornerShape(15.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(HomeColors.WidgetSurface)
                .border(1.dp, HomeColors.Border, shape)
                .clickable(onClick = open)
                .padding(12.25.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            PeopleAmount(Lucide.Users, HomeColors.Emerald, "طلب از اشخاص", cards.receivablesText, HomeColors.PeopleReceivable,
                Modifier.weight(1f, fill = false))
            Box(Modifier.padding(horizontal = 7.5.dp).width(1.dp).height(22.5.dp).background(HomeColors.PeopleDivider))
            PeopleAmount(Lucide.CreditCard, HomeColors.Rose, "بدهی و اقساط", cards.payablesText, HomeColors.PeoplePayable,
                Modifier.weight(1f, fill = false))
            LucideIcon(Lucide.ChevronLeft, 16.dp, HomeColors.RowChevron, modifier = Modifier.padding(start = 3.75.dp))
        }
    }
}

@Composable
private fun PeopleAmount(icon: Lucide, tone: HomeTone, label: String, value: String, valueColor: Color, modifier: Modifier) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.375.dp)) {
        IconBox(30.dp, tone.soft(0.15f), null) { LucideIcon(icon, 16.dp, tone.icon) }
        Column {
            WebText(label, 10f, HomeColors.TextMuted, HomeColors.InheritedWeight, lineHeight = 13.33f)
            WebText(value, 11.25f, valueColor, FontWeight.Bold, lineHeight = 15f)
        }
    }
}

@Composable
internal fun IconBox(size: Dp, background: Color, border: Color?, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(11.25.dp)
    Box(
        modifier = Modifier
            .size(size)
            .clip(shape)
            .background(background)
            .then(if (border != null) Modifier.border(1.dp, border, shape) else Modifier),
        contentAlignment = Alignment.Center,
    ) { content() }
}

/** `linear-gradient(<angle>deg, …)` با همان طول خط گرادیان CSS (مستقل از جهت متن). */
private class CssAngleGradient(private val angleDeg: Float, private val colors: List<Color>) : ShaderBrush() {
    override fun createShader(size: Size): Shader {
        val rad = Math.toRadians(angleDeg.toDouble())
        val dx = sin(rad).toFloat()
        val dy = -cos(rad).toFloat()
        val half = ((abs(size.width * sin(rad)) + abs(size.height * cos(rad))) / 2).toFloat()
        val cx = size.width / 2
        val cy = size.height / 2
        return LinearGradientShader(Offset(cx - dx * half, cy - dy * half), Offset(cx + dx * half, cy + dy * half), colors)
    }

    override fun equals(other: Any?) = other is CssAngleGradient && other.angleDeg == angleDeg && other.colors == colors
    override fun hashCode() = 31 * angleDeg.hashCode() + colors.hashCode()
}

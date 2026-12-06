package com.maymoney.app.ui.feature.home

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

private val badgeColors = listOf(
    HomeColors.BadgeRoseBg to HomeColors.BadgeRoseText,
    HomeColors.BadgeAmberBg to HomeColors.BadgeAmberText,
    HomeColors.BadgeGreenBg to HomeColors.BadgeGreenText,
)

@Composable
private fun FixedCard(title: String, rows: List<Pair<String, String>>, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.75.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(CssAngleGradient(145f, listOf(HomeColors.FixedCardStart, HomeColors.FixedCardEnd)))
            .border(1.dp, HomeColors.FixedCardBorder, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.5.dp, vertical = 13.75.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.25.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            WebText(title, 12.3f, HomeColors.FixedCardTitle, FontWeight.Black, lineHeight = 18.45f)
            WebText("‹", 18.75f, HomeColors.FixedCardArrow, FontWeight.Black, lineHeight = 18.75f)
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(HomeColors.FixedCardHeaderLine))
        rows.forEachIndexed { index, (label, count) ->
            val (badgeBg, badgeText) = badgeColors[index]
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 9.3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.25.dp),
            ) {
                WebText(label, 10.8f, HomeColors.FixedCardLabel, FontWeight.Bold, lineHeight = 16.2f, modifier = Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 23.25.dp)
                        .height(23.25.dp)
                        .clip(RoundedCornerShape(50))
                        .background(badgeBg)
                        .padding(horizontal = 5.25.dp),
                    contentAlignment = Alignment.Center,
                ) { WebText(count, 10.8f, badgeText, FontWeight.Black, lineHeight = 16.2f) }
            }
        }
    }
}

/** پوستهٔ مشترک ویجت‌ها (`Ji`): دکمهٔ «…» در گوشهٔ چپ، آیکون و عنوان در راست، سپس بدنه. */
@Composable
internal fun WidgetCard(
    title: String,
    icon: Lucide,
    iconTint: Color,
    onHeaderClick: (() -> Unit)?,
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(22.5.dp)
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
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.375.dp),
            ) {
                IconBox(30.dp, HomeColors.Chip, HomeColors.WidgetIconBorder) { LucideIcon(icon, 16.dp, iconTint) }
                WebText(title, 13.125f, HomeColors.TextPrimary, FontWeight.Bold, lineHeight = 18.75f)
            }
            content()
        }
        // absolute left-2.5 top-2.5 (نسبت به لبهٔ داخلی border).
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(start = 0.dp, top = 10.375.dp, end = 10.375.dp)
                .size(29.25.dp)
                .clip(RoundedCornerShape(11.25.dp))
                .background(HomeColors.WidgetMenuButton),
            contentAlignment = Alignment.Center,
        ) { LucideIcon(Lucide.Ellipsis, 18.dp, HomeColors.TextMuted) }
    }
}

/** نوار «طلب و بدهی اشخاص». */
@Composable
internal fun ReceivablesPayablesWidget(cards: HomeCardsUi, onAction: (HomeAction) -> Unit) {
    val open = { onAction(HomeAction.Accounts) }
    WidgetCard(title = "طلب و بدهی اشخاص", icon = Lucide.Users, iconTint = HomeColors.Emerald400, onHeaderClick = open) {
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
            PeopleAmount(Lucide.Users, HomeColors.Emerald500, HomeColors.Emerald400, "طلب از اشخاص", cards.receivablesText, HomeColors.Emerald300,
                Modifier.weight(1f, fill = false))
            Box(Modifier.padding(horizontal = 7.5.dp).width(1.dp).height(22.5.dp).background(HomeColors.WidgetMenuButton))
            PeopleAmount(Lucide.CreditCard, HomeColors.Rose500, HomeColors.Rose400, "بدهی و اقساط", cards.payablesText, HomeColors.Rose300,
                Modifier.weight(1f, fill = false))
            LucideIcon(Lucide.ChevronLeft, 16.dp, HomeColors.TextFaint, modifier = Modifier.padding(start = 3.75.dp))
        }
    }
}

@Composable
private fun PeopleAmount(icon: Lucide, base: Color, tint: Color, label: String, value: String, valueColor: Color, modifier: Modifier) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.375.dp)) {
        IconBox(30.dp, base.copy(alpha = 0.15f), null) { LucideIcon(icon, 16.dp, tint) }
        Column {
            WebText(label, 10f, HomeColors.TextMuted, lineHeight = 13.33f)
            WebText(value, 11.25f, valueColor, FontWeight.Bold, lineHeight = 15f)
        }
    }
}

@Composable
private fun IconBox(size: Dp, background: Color, border: Color?, content: @Composable () -> Unit) {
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

package com.maymoney.app.ui.feature.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maymoney.app.domain.model.CategoryPeriod
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LucideIcon

/**
 * «نمودار افقی سرفصل‌ها» (`j9`) با ظاهر پس از اسکریپت 159 و CSS 070 (بخش فشرده: padding ۱۲، آیکون ۲۸، زبانهٔ
 * «امروز (ساعتی)» پنهان)، با ابعاد computed صفحهٔ WebView در ۳۹۳dp. padding هرجا border هست یک dp بیشتر است.
 */
@Composable
internal fun CategoryBarsWidget(ui: CategoryBarsUi, onPeriod: (CategoryPeriod) -> Unit, onMode: (Boolean) -> Unit) {
    // نمونهٔ طراحی (مالک ۲۰۲۶-۱۲-۳۰): گوشهٔ کارت ۱۶dp (پیش‌تر ۲۲٫۵).
    val shape = com.maymoney.app.ui.components.AppButtonDefaults.CardShape
    // نمونهٔ طراحی ۲ (D2): سطح سفید با سایهٔ نرم به‌جای حاشیه.
    Box(modifier = Modifier.fillMaxWidth().homeCard(shape)) {
        Column(modifier = Modifier.fillMaxWidth().padding(start = 12.25.dp, end = 12.25.dp, top = 12.25.dp + 7.5.dp, bottom = 12.25.dp)) {
            // سرستون: آیکون و عنوان، سپس زبانه‌های بازه در انتها (چپ).
            Column(
                modifier = Modifier.fillMaxWidth().padding(end = 30.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.375.dp)) {
                    // D6: چیپ یک‌دست (پیش‌تر ۲۶٫۲۵ با حاشیه).
                    HomeIconChip(Lucide.ChartColumn, HomeColors.BarsHeaderIcon)
                    WebText("نمودار افقی سرفصل‌ها", 13.125f, HomeColors.TextPrimary, FontWeight.Bold, lineHeight = 18.75f)
                }
                ChartPeriodTabs(ui.period, onPeriod, Modifier.align(Alignment.End), includeToday = false)
            }
            Box(Modifier.height(7.5.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(HomeColors.Border))
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 3.75.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                ChartModeTabs(ui.expense, onMode, "سرفصل‌های هزینه", "سرفصل‌های درآمد", horizontalPadding = 7.5.dp)
                Column(horizontalAlignment = Alignment.End) {
                    WebText(ui.totalLabel, 10f, HomeColors.TextMuted, HomeColors.InheritedWeight, lineHeight = 15f)
                    WebText(ui.totalText, 11.25f, HomeColors.TextPrimary, FontWeight.Black, lineHeight = 15f, modifier = Modifier.padding(top = 3.5.dp, bottom = 4.dp))
                }
            }
            Box(Modifier.height(7.5.dp))
            // pr-0.5 فیزیکی راست است، یعنی شروع در RTL.
            Column(modifier = Modifier.fillMaxWidth().padding(start = 1.875.dp), verticalArrangement = Arrangement.spacedBy(7.5.dp)) {
                val empty = ui.emptyText
                if (empty != null) EmptyDashed(empty) else ui.rows.forEach { BarRow(it, ui.expense) }
            }
        }
        WidgetMenuButton("chartCategoryBars", Modifier.align(Alignment.TopEnd).padding(top = 10.375.dp, end = 10.375.dp))
    }
}

@Composable
internal fun EmptyDashed(text: String, icon: Lucide = Lucide.ChartColumn) {
    // نمونهٔ طراحی ۲ (D4): حالت خالی نمودار با آیکون کوچک به‌جای جعبهٔ خط‌چین ساده (بی پیوند: بازهٔ خالی، نه «اولین» ثبت).
    HomeEmptyState(icon, text, HomeColors.EmptyIcon)
}

@Composable
private fun BarRow(row: CategoryBarRowUi, expense: Boolean) {
    val tone = if (expense) HomeColors.Rose else HomeColors.Emerald
    val shape = RoundedCornerShape(11.25.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .homeInset(shape)
            .padding(8.5.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(18.75.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.weight(1f, fill = false),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.5.dp),
            ) {
                Box(
                    modifier = Modifier.size(18.75.dp).clip(RoundedCornerShape(5.625.dp)).background(HomeColors.Chip),
                    contentAlignment = Alignment.Center,
                ) {
                    when {
                        row.loanLogo -> LoanLogo(Modifier.size(18.75.dp))
                        row.icon != null -> Text(
                            row.icon,
                            maxLines = 1,
                            style = TextStyle(
                                fontSize = (if (row.indexIcon) 10 else 14).sp,
                                lineHeight = (if (row.indexIcon) 15 else 14).sp,
                                color = HomeColors.TextSecondary,
                                textAlign = TextAlign.Center,
                                fontFamily = if (row.indexIcon) com.maymoney.app.ui.theme.Vazirmatn else null,
                                lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
                            ),
                        )
                    }
                }
                WebText(row.name, 11.25f, HomeColors.CategoryName, FontWeight.Bold, lineHeight = 15f, overflow = TextOverflow.Ellipsis)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                WebText(row.amountText, 11f, HomeColors.TextPrimary, FontWeight.Black, lineHeight = 14.6667f)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(5.625.dp))
                        .background(tone.soft(0.2f))
                        .padding(horizontal = 5.625.dp, vertical = 2.7.dp),
                ) { WebText(row.percentText, 10f, tone.text, FontWeight.Bold, lineHeight = 13.3333f) }
            }
        }
        Box(Modifier.height(5.625.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(7.5.dp)
                .clip(RoundedCornerShape(50))
                .background(tone.soft(0.1f)),
        ) {
            // در RTL، شروع (راست) میله.
            Box(Modifier.fillMaxWidth(row.fraction).fillMaxHeight().clip(RoundedCornerShape(50)).background(tone.solid))
        }
    }
}

private val loanPaths = listOf(
    Triple("M7 21 29 8a5 5 0 0 1 5 0l23 13v6H7Z", Color(0xFFDCEFE9), Color(0xFF167C72) to 3f),
    Triple("M9 30h46M10 53h44M14 49V32M24 49V32M34 49V32M44 49V32", null, Color(0xFF167C72) to 3.5f),
    Triple("M33 44a13 13 0 1 0 26 0a13 13 0 1 0 -26 0", Color(0xFFF3C45E), Color(0xFFA46F18) to 2.5f),
    Triple("M46 38v12M41 43h10", null, Color(0xFF765014) to 3f),
)

/** لوگوی «وام» (`068-hesabno-loan-logo-asset`، viewBox ۶۴). */
@Composable
internal fun LoanLogo(modifier: Modifier) {
    val paths = androidx.compose.runtime.remember { loanPaths.map { (d, fill, stroke) -> Triple(PathParser().parsePathString(d).toPath(), fill, stroke) } }
    Canvas(modifier = modifier) {
        val factor = size.minDimension / 64f
        scale(factor, factor, pivot = Offset.Zero) {
            paths.forEach { (path, fill, stroke) ->
                if (fill != null) drawPath(path, fill)
                drawPath(path, stroke.first, style = Stroke(width = stroke.second, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
    }
}

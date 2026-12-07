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
    val shape = RoundedCornerShape(22.5.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(HomeColors.WidgetSurface)
            .border(1.dp, HomeColors.Border, shape),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(start = 12.25.dp, end = 12.25.dp, top = 12.25.dp + 7.5.dp, bottom = 12.25.dp)) {
            // سرستون: آیکون و عنوان، سپس زبانه‌های بازه در انتها (چپ).
            Column(
                modifier = Modifier.fillMaxWidth().padding(end = 30.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.375.dp)) {
                    Box(
                        modifier = Modifier
                            .size(26.25.dp)
                            .clip(RoundedCornerShape(11.25.dp))
                            .background(HomeColors.Amber500.copy(alpha = 0.15f))
                            .border(1.dp, HomeColors.Amber500.copy(alpha = 0.25f), RoundedCornerShape(11.25.dp)),
                        contentAlignment = Alignment.Center,
                    ) { LucideIcon(Lucide.ChartColumn, 16.dp, HomeColors.Amber300) }
                    WebText("نمودار افقی سرفصل‌ها", 13.125f, HomeColors.TextPrimary, FontWeight.Bold, lineHeight = 18.75f)
                }
                PeriodTabs(ui.period, onPeriod, Modifier.align(Alignment.End))
            }
            Box(Modifier.height(7.5.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(HomeColors.Border))
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 3.75.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                ModeTabs(ui.expense, onMode)
                Column(horizontalAlignment = Alignment.End) {
                    WebText(ui.totalLabel, 10f, HomeColors.TextMuted, lineHeight = 15f)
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
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 10.375.dp, end = 10.375.dp)
                .size(29.25.dp)
                .clip(RoundedCornerShape(11.25.dp))
                .background(HomeColors.WidgetMenuButton),
            contentAlignment = Alignment.Center,
        ) { LucideIcon(Lucide.Ellipsis, 18.dp, HomeColors.TextMuted) }
    }
}

private val periodLabels = listOf(CategoryPeriod.Days7 to "۷ روزه", CategoryPeriod.Days14 to "۱۴ روزه", CategoryPeriod.Days30 to "یک ماهه")

@Composable
private fun PeriodTabs(selected: CategoryPeriod, onPeriod: (CategoryPeriod) -> Unit, modifier: Modifier) {
    val shape = RoundedCornerShape(11.25.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(HomeColors.WidgetSurface)
            .border(1.dp, HomeColors.Border, shape)
            .padding(2.875.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        periodLabels.forEach { (period, label) ->
            val active = period == selected
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(7.5.dp))
                    .then(if (active) Modifier.background(HomeColors.Purple600) else Modifier)
                    .clickable { onPeriod(period) }
                    .padding(horizontal = 7.5.dp, vertical = 1.875.dp),
            ) {
                WebText(
                    label, 10f, if (active) HomeColors.White else HomeColors.TextMuted,
                    if (active) FontWeight.Black else FontWeight.Bold, lineHeight = 15f,
                )
            }
        }
    }
}

@Composable
private fun ModeTabs(expense: Boolean, onMode: (Boolean) -> Unit) {
    val shape = RoundedCornerShape(11.25.dp)
    Row(
        modifier = Modifier
            .clip(shape)
            .background(HomeColors.WidgetSurface)
            .border(1.dp, HomeColors.Border, shape)
            .padding(2.875.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ModeTab("سرفصل‌های هزینه", HomeColors.Rose500, HomeColors.Rose300, active = expense) { onMode(true) }
        ModeTab("سرفصل‌های درآمد", HomeColors.Emerald500, HomeColors.Emerald300, active = !expense) { onMode(false) }
    }
}

@Composable
private fun ModeTab(label: String, base: Color, activeText: Color, active: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(7.5.dp)
    Row(
        modifier = Modifier
            .clip(shape)
            .then(if (active) Modifier.background(base.copy(alpha = 0.2f)).border(1.dp, base.copy(alpha = 0.3f), shape) else Modifier)
            .clickable(onClick = onClick)
            .padding(horizontal = if (active) 8.5.dp else 7.5.dp, vertical = if (active) 4.75.dp else 3.75.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.625.dp),
    ) {
        Box(Modifier.size(7.5.dp).clip(RoundedCornerShape(50)).background(base))
        WebText(label, 11.25f, if (active) activeText else HomeColors.TextMuted, if (active) FontWeight.Black else FontWeight.Bold, lineHeight = 15f)
    }
}

@Composable
private fun EmptyDashed(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(15.dp))
            .background(HomeColors.WidgetSurface)
            .drawBehind {
                val stroke = 1.dp.toPx()
                drawRoundRect(
                    color = HomeColors.Border,
                    topLeft = Offset(stroke / 2, stroke / 2),
                    size = Size(size.width - stroke, size.height - stroke),
                    cornerRadius = CornerRadius(15.dp.toPx() - stroke / 2),
                    style = Stroke(width = stroke, pathEffect = PathEffect.dashPathEffect(floatArrayOf(3 * stroke, 3 * stroke))),
                )
            }
            .padding(vertical = 31.dp),
        contentAlignment = Alignment.Center,
    ) { WebText(text, 11.25f, HomeColors.TextMuted, lineHeight = 15f) }
}

@Composable
private fun BarRow(row: CategoryBarRowUi, expense: Boolean) {
    val base = if (expense) HomeColors.Rose500 else HomeColors.Emerald500
    val light = if (expense) HomeColors.Rose300 else HomeColors.Emerald300
    val shape = RoundedCornerShape(11.25.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(HomeColors.WidgetSurface)
            .border(1.dp, HomeColors.Border, shape)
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
                        .background(base.copy(alpha = 0.2f))
                        .padding(horizontal = 5.625.dp, vertical = 2.7.dp),
                ) { WebText(row.percentText, 10f, light, FontWeight.Bold, lineHeight = 13.3333f) }
            }
        }
        Box(Modifier.height(5.625.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(7.5.dp)
                .clip(RoundedCornerShape(50))
                .background(base.copy(alpha = 0.1f)),
        ) {
            // در RTL، شروع (راست) میله.
            Box(Modifier.fillMaxWidth(row.fraction).fillMaxHeight().clip(RoundedCornerShape(50)).background(base))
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
private fun LoanLogo(modifier: Modifier) {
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

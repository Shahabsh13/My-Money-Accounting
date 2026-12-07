package com.maymoney.app.ui.feature.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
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
 * «نمودار دایره‌ای دسته‌ها» (`N9` + آیکون‌های 191) با ابعاد computed صفحهٔ WebView در ۳۹۳dp (بخش غیرفشرده،
 * padding ۱۵). دایره همان SVG با viewBox ۱۴۰ در ۱۵۰dp: شعاع ۵۲، ضخامت ۱۵ (برش انتخاب‌شده ۱۹)، شروع از بالا و ساعتگرد.
 */
@Composable
internal fun CategoryDonutWidget(
    ui: CategoryDonutUi,
    onPeriod: (CategoryPeriod) -> Unit,
    onMode: (Boolean) -> Unit,
    onSelect: (Int) -> Unit,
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
            Column(
                modifier = Modifier.fillMaxWidth().padding(end = 30.dp),
                verticalArrangement = Arrangement.spacedBy(9.375.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.375.dp)) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(11.25.dp))
                            .background(HomeColors.Cyan.soft(0.15f))
                            .border(1.dp, HomeColors.Cyan.softBorder(0.25f), RoundedCornerShape(11.25.dp)),
                        contentAlignment = Alignment.Center,
                    ) { LucideIcon(Lucide.ChartPie, 16.dp, HomeColors.Cyan.icon) }
                    WebText("نمودار دایره‌ای دسته‌ها", 13.125f, HomeColors.TextPrimary, FontWeight.Bold, lineHeight = 18.75f)
                }
                ChartPeriodTabs(ui.period, onPeriod, Modifier.align(Alignment.End), includeToday = true)
            }
            Box(Modifier.height(11.25.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(HomeColors.Border))
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 3.75.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                ChartModeTabs(ui.expense, onMode, "توزیع هزینه‌ها", "توزیع درآمدها", horizontalPadding = 11.25.dp)
                Column(horizontalAlignment = Alignment.End) {
                    WebText("جمع کل", 10f, HomeColors.TextMuted, HomeColors.InheritedWeight, lineHeight = 15f)
                    WebText(ui.totalText, 11.25f, HomeColors.TextPrimary, FontWeight.Black, lineHeight = 15f, modifier = Modifier.padding(top = 3.5.dp, bottom = 4.dp))
                }
            }
            Box(Modifier.height(11.25.dp + 3.75.dp))
            val empty = ui.emptyText
            if (empty != null) {
                EmptyDashed(empty)
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(15.dp),
                ) {
                    Donut(ui, Modifier.size(150.dp))
                    // max-h-48 با پیمایش؛ pr-1 فیزیکی راست یعنی شروع در RTL.
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 180.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(start = 3.75.dp),
                        verticalArrangement = Arrangement.spacedBy(5.625.dp),
                    ) {
                        ui.slices.forEachIndexed { index, slice -> SliceRow(slice, index == ui.selected) { onSelect(index) } }
                    }
                }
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

@Composable
private fun Donut(ui: CategoryDonutUi, modifier: Modifier) {
    val trackColor = HomeColors.DonutTrack
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val unit = size.minDimension / 140f
            val radius = 52f * unit
            val topLeft = Offset(center.x - radius, center.y - radius)
            val arcSize = Size(radius * 2, radius * 2)
            drawCircle(trackColor, radius, style = Stroke(width = 15f * unit))
            ui.slices.forEachIndexed { index, slice ->
                val width = (if (index == ui.selected) 19f else 15f) * unit
                val sweep = slice.sweep
                if (sweep == null) {
                    drawCircle(slice.color, radius, style = Stroke(width = width))
                } else if (sweep > 0f) {
                    drawArc(
                        color = slice.color,
                        startAngle = -90f + slice.start * 360f,
                        sweepAngle = minOf(sweep, 1f) * 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = width),
                    )
                }
            }
        }
        Column(
            modifier = Modifier.widthIn(max = 105.dp).padding(7.5.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val selected = ui.selected?.let { ui.slices.getOrNull(it) }
            if (selected != null) {
                WebText(selected.name, 10f, HomeColors.CategoryName, FontWeight.Bold, lineHeight = 15f, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 86.dp))
                WebText(selected.percentText, 11.25f, HomeColors.DonutSelectedPercent, FontWeight.Black, lineHeight = 14.0625f, modifier = Modifier.padding(top = 1.875.dp))
                WebText(selected.centerAmountText, 9f, HomeColors.TextMuted, lineHeight = 13.5f, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 1.875.dp).widthIn(max = 86.dp))
            } else {
                WebText(ui.centerLabel, 9f, HomeColors.TextMuted, FontWeight.Medium, lineHeight = 13.5f)
                WebText(ui.centerAmount, 10f, HomeColors.TextPrimary, FontWeight.Black, lineHeight = 12.5f, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 1.875.dp).widthIn(max = 86.dp))
                WebText(ui.centerCount, 8f, HomeColors.DonutCount, FontWeight.Bold, lineHeight = 12f, modifier = Modifier.padding(top = 1.875.dp))
            }
        }
    }
}

@Composable
private fun SliceRow(slice: DonutSliceUi, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(11.25.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(26.25.dp)
            .clip(shape)
            .background(if (selected) HomeColors.DonutSelectedRow else HomeColors.DonutRow)
            .then(if (selected) Modifier.border(1.dp, HomeColors.Border, shape) else Modifier)
            .clickable(onClick = onClick)
            .padding(horizontal = 5.625.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.5.dp),
        ) {
            Box(Modifier.size(11.25.dp).clip(RoundedCornerShape(50)).background(slice.color))
            Box(Modifier.size(15.dp), contentAlignment = Alignment.Center) {
                when {
                    slice.loanLogo -> LoanLogo(Modifier.size(15.dp))
                    slice.icon != null -> Text(
                        slice.icon,
                        maxLines = 1,
                        style = TextStyle(
                            fontSize = 14.sp,
                            lineHeight = 14.sp,
                            color = HomeColors.TextPrimary,
                            textAlign = TextAlign.Center,
                            lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
                        ),
                    )
                }
            }
            WebText(slice.name, 11f, HomeColors.CategoryName, FontWeight.Medium, lineHeight = 14.6667f, overflow = TextOverflow.Ellipsis)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.5.dp)) {
            WebText(slice.amountText, 10f, HomeColors.TextMuted, HomeColors.InheritedWeight, lineHeight = 13.3333f)
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(3.75.dp))
                    .background(HomeColors.WidgetSurface)
                    .border(1.dp, HomeColors.Border, RoundedCornerShape(3.75.dp))
                    .padding(horizontal = 4.75.dp, vertical = 2.875.dp),
            ) { WebText(slice.percentText, 10f, HomeColors.CategoryName, FontWeight.Bold, lineHeight = 13.3333f) }
        }
    }
}

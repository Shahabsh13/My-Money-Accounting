package com.maymoney.app.ui.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LucideIcon
import com.maymoney.app.ui.theme.Vazirmatn

/**
 * «هزینه‌های امروز» و «درآمدهای امروز» (کامپوننت `w9`) با ظاهر نهایی پس از اسکریپت 150 (پنهان شدن شمارهٔ سند،
 * سرفصل، پیکان و تاریخ؛ «از »/«به » پیش از حساب؛ شکلک سرفصل) و CSS 235 (ردیف فشرده)، با اندازه‌های computed
 * صفحهٔ WebView در ۳۹۳dp. padding هرجا border یک‌پیکسلی هست یک dp بیشتر است (padding داخل border در CSS).
 */
@Composable
internal fun TodayTransactionsWidget(today: HomeTodayUi, onOpenTransaction: (Int) -> Unit) {
    // space-y-4 بین دو بخش.
    Column(verticalArrangement = Arrangement.spacedBy(15.dp)) {
        today.expenses?.let {
            TodaySection("هزینه‌های امروز", "هیچ هزینه‌ای برای امروز ثبت نشده است.", it, expense = true, onOpenTransaction)
        }
        today.incomes?.let {
            TodaySection("درآمدهای امروز", "هیچ درآمدی برای امروز ثبت نشده است.", it, expense = false, onOpenTransaction)
        }
    }
}

@Composable
private fun TodaySection(title: String, emptyText: String, section: TodaySectionUi, expense: Boolean, onOpen: (Int) -> Unit) {
    val base = if (expense) HomeColors.Rose500 else HomeColors.Emerald500
    val tint = if (expense) HomeColors.Rose400 else HomeColors.Emerald400
    val light = if (expense) HomeColors.Rose300 else HomeColors.Emerald300
    val icon = if (expense) Lucide.ArrowUpLeft else Lucide.ArrowDownRight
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
                modifier = Modifier.fillMaxWidth().padding(end = 30.dp, bottom = 3.75.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.375.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(11.25.dp))
                        .background(base.copy(alpha = 0.15f))
                        .border(1.dp, base.copy(alpha = 0.25f), RoundedCornerShape(11.25.dp)),
                    contentAlignment = Alignment.Center,
                ) { LucideIcon(icon, 16.dp, tint) }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.625.dp)) {
                    WebText(title, 13.125f, HomeColors.TextPrimary, FontWeight.Bold, lineHeight = 18.75f)
                    section.badge?.let { CountBadge(it, base, light) }
                }
            }
            Box(Modifier.height(11.25.dp))
            when (section.empty) {
                TodayEmpty.Compact -> EmptyBox(emptyText, RoundedCornerShape(14.dp), horizontal = 13f, vertical = 10f)
                TodayEmpty.Filtered -> EmptyBox(emptyText, RoundedCornerShape(15.dp), horizontal = 16f, vertical = 16f)
                null -> RowsList(section.rows, expense, base, tint, onOpen)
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
private fun CountBadge(text: String, base: Color, color: Color) {
    val shape = RoundedCornerShape(50)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(base.copy(alpha = 0.15f))
            .border(1.dp, base.copy(alpha = 0.25f), shape)
            .padding(horizontal = 6.625.dp, vertical = 1.dp),
        contentAlignment = Alignment.Center,
    ) { WebText(text, 10f, color, FontWeight.Bold, lineHeight = 14.2857f) }
}

@Composable
private fun EmptyBox(text: String, shape: RoundedCornerShape, horizontal: Float, vertical: Float) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(HomeColors.Chip)
            .border(1.dp, HomeColors.Border, shape)
            .padding(horizontal = horizontal.dp, vertical = vertical.dp),
        contentAlignment = Alignment.Center,
    ) { WebText(text, 11.25f, HomeColors.TextMuted, lineHeight = 15f) }
}

@Composable
private fun RowsList(rows: List<TodayRowUi>, expense: Boolean, base: Color, tint: Color, onOpen: (Int) -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(HomeColors.WidgetSurface)
            .border(1.dp, HomeColors.Border, shape)
            .padding(1.dp),
    ) {
        rows.forEach { row -> TodayRow(row, expense, base, tint, onOpen) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TodayRow(row: TodayRowUi, expense: Boolean, base: Color, tint: Color, onOpen: (Int) -> Unit) {
    Column(modifier = Modifier.fillMaxWidth().background(HomeColors.WidgetMenuButton).clickable { onOpen(row.position) }) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val iconShape = RoundedCornerShape(10.dp)
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(iconShape)
                    .background(base.copy(alpha = 0.15f))
                    .border(1.dp, base.copy(alpha = 0.3f), iconShape),
                contentAlignment = Alignment.Center,
            ) {
                if (row.picture != null) {
                    Text(row.picture, style = TextStyle(fontSize = 18.sp, lineHeight = 18.sp, textAlign = TextAlign.Center))
                } else {
                    LucideIcon(if (expense) Lucide.ArrowUpLeft else Lucide.ArrowDownRight, 16.dp, tint)
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(5.625.dp),
                    verticalArrangement = Arrangement.spacedBy(5.625.dp),
                ) {
                    if (row.title.isEmpty()) {
                        // <p> خالی ارتفاع ندارد ولی هنوز آیتم flex است (فاصلهٔ gap پیش از نشان‌ها می‌ماند).
                        Box(Modifier.size(0.dp))
                    } else {
                        WebText(
                            row.title, 11.25f, HomeColors.TextPrimary, FontWeight.Bold, lineHeight = 15f,
                            modifier = Modifier.align(Alignment.CenterVertically), overflow = TextOverflow.Ellipsis,
                        )
                    }
                    row.reversalNumber?.let { number ->
                        RowBadge(HomeColors.Amber500, HomeColors.Amber300, Lucide.RotateCcw, "عطف به #", number, Modifier.align(Alignment.CenterVertically))
                    }
                    if (row.corrected) {
                        RowBadge(HomeColors.Rose500, HomeColors.Rose300, Lucide.CircleAlert, "اصلاح‌شده", null, Modifier.align(Alignment.CenterVertically))
                    }
                }
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = HomeColors.TextMuted, fontWeight = FontWeight.Normal)) {
                            append(if (expense) "از " else "به ")
                        }
                        withStyle(SpanStyle(color = HomeColors.TextSecondary, fontWeight = FontWeight.Medium)) { append(row.account) }
                    },
                    modifier = Modifier.padding(top = 1.dp),
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(
                        fontFamily = Vazirmatn,
                        fontSize = 10.sp,
                        lineHeight = 12.5.sp,
                        textDirection = TextDirection.Rtl,
                        lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
                    ),
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                WebText(row.amountText, 11.25f, tint, FontWeight.Black, lineHeight = 15f)
                row.feeText?.let { WebText(it, 10f, HomeColors.Amber, lineHeight = 15f) }
            }
        }
        if (row.divider) Box(Modifier.fillMaxWidth().height(1.dp).background(HomeColors.TodayDivider))
    }
}

@Composable
internal fun RowBadge(base: Color, color: Color, icon: Lucide, label: String, number: String?, modifier: Modifier) {
    val shape = RoundedCornerShape(5.625.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(base.copy(alpha = 0.15f))
            .border(1.dp, base.copy(alpha = 0.3f), shape)
            .padding(horizontal = 6.625.dp, vertical = 1.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(1.875.dp),
    ) {
        LucideIcon(icon, 9.dp, color)
        WebText(label, 9f, color, FontWeight.Bold, lineHeight = 13.5f)
        // شماره در WebView یک span جدا با dir=ltr است.
        number?.let { WebText(it, 9f, color, FontWeight.Bold, lineHeight = 13.5f, ltr = true) }
    }
}

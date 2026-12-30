package com.maymoney.app.ui.feature.reports

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.maymoney.app.domain.model.ReportChartMode
import com.maymoney.app.ui.components.Lucide
import com.maymoney.app.ui.components.LucideIcon
import com.maymoney.app.ui.feature.home.WebText

/** توضیح دسترسی نشان ⚠ مبلغ غیرعددی (تصمیم ۷ بند ۹). */
internal const val INVALID_AMOUNT_LABEL = "مبلغ نامعتبر"

/**
 * صفحهٔ فقط-خواندنی «ریز سرفصل» (`sq`) در ۳۹۳dp با ابعاد computed style WebView (`docs/references/item9/reports-drill*`):
 * سربرگ «گزارش‌ها» با نشان و نام ردیف در وسط و «بازگشت»، دورهٔ قبل/بعد و برچسب دوره (برگهٔ «چطور اطلاعات را نمایش بدیم؟»)،
 * عنوان «هزینه/درآمد + دوره» (اصلاح B13)، جمع، اختلاف یا میانگین، کارت نمودار مشترک با گزارش ساده (با حباب ستون) و فهرست
 * «تراکنش‌های «X»» به سبک لایه‌های 121/139/235: سرگروه تاریخ با خط، جعبهٔ ردیف با نشان حساب، نام حساب، مبلغ، «‹» و توضیح.
 *
 * - **اصلاح B15:** جمع صفحه مثل گزارش ساده ۲۲٫۵/۹۰۰ رسم می‌شود؛ اسکریپت 240 در WebView پهنای خواهر‌های ستونی (عنوان و سطر
 *   اختلاف) را از جای افقی کم می‌کند و آن را بی‌دلیل تا ≈۱۴px کوچک می‌کند.
 * - مبلغ غیرعددی: ⚠ کهربایی پیش از مبلغ با توضیح «مبلغ نامعتبر»؛ مبلغ ۰ (تصمیم ۷).
 * - لمس ردیف سند فقط [onDocument] را می‌دهد (WebView فرم ویرایش را باز می‌کند؛ فاز C).
 */
@Composable
fun ReportDrillDownScreen(
    drill: ReportDrillDownUiState,
    palette: ReportsPalette,
    extras: ReportsExtrasPalette,
    onBack: () -> Unit = {},
    onPrevious: () -> Unit = {},
    onNext: () -> Unit = {},
    onOpenSheet: () -> Unit = {},
    onChartMode: (ReportChartMode) -> Unit = {},
    onDay: (String) -> Unit = {},
    onDocument: (Int) -> Unit = {},
) {
    val chart = drill.chart
    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .verticalScroll(rememberScrollState())
            .padding(start = 15.dp, end = 15.dp, top = 15.dp, bottom = 105.dp),
    ) {
        DrillHeader(drill, palette, extras, onBack)
        Spacer(Modifier.height(15.dp))
        PeriodRow(chart, palette, onPrevious, onNext, onOpenSheet)
        Spacer(Modifier.height(15.dp))
        DrillSummary(chart, palette)
        Spacer(Modifier.height(15.dp))
        ChartCard(chart, palette, extras, onChartMode, onDay, onPrevious, onNext)
        Spacer(Modifier.height(15.dp))
        DocumentsCard(drill, palette, extras, onDocument)
    }
}

@Composable
private fun DrillHeader(drill: ReportDrillDownUiState, palette: ReportsPalette, extras: ReportsExtrasPalette, onBack: () -> Unit) {
    Box(Modifier.fillMaxWidth().padding(bottom = 3.75.dp).height(26.25.dp)) {
        WebText(
            "گزارش‌ها", 18.75f, palette.Title, FontWeight.Black, lineHeight = 26.25f,
            modifier = Modifier.align(Alignment.CenterStart).tap(onBack),
        )
        Row(
            Modifier.align(Alignment.Center).requiredHeight(37.5.dp),
            horizontalArrangement = Arrangement.spacedBy(9.375.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(37.5.dp).box(extras.DrillIconBox, extras.DrillIconBorder, 15.dp), contentAlignment = Alignment.Center) {
                when {
                    drill.emoji != null -> WebText(drill.emoji, 15f, extras.DrillName, FontWeight.Normal, lineHeight = 15f)
                    drill.icon != null -> LucideIcon(drill.icon, 26.dp, drill.iconColor, strokeWidth = 2.2f)
                }
            }
            WebText(
                drill.name, 13.125f, extras.DrillName, FontWeight.Black, lineHeight = 18.75f,
                modifier = Modifier.widthIn(max = 200.dp), overflow = TextOverflow.Ellipsis,
            )
        }
        Row(
            Modifier.align(Alignment.CenterEnd).height(17.dp).box(extras.BackBg, extras.BackBorder, 15.dp).tap(onBack)
                .padding(horizontal = 11.25.dp + 1.dp),
            horizontalArrangement = Arrangement.spacedBy(3.75.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            WebText("بازگشت", 11.25f, extras.BackText, extras.BackWeight, lineHeight = 15f)
            LucideIcon(Lucide.ChevronLeft, 15.dp, extras.BackChevron)
        }
    }
}

/** `pt-1 flex-col items-center space-y-0.5`: عنوان، جمع (B15: ۲۲٫۵/۳۰) و سطر اختلاف/میانگین. */
@Composable
private fun DrillSummary(state: ReportsUiState, palette: ReportsPalette) {
    Column(Modifier.fillMaxWidth().padding(top = 3.75.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        WebText(state.caption, 11.25f, palette.Caption, FontWeight.Medium, lineHeight = 15f)
        Spacer(Modifier.height(1.875.dp))
        WebText(state.valueText, 22.5f, palette.Value, FontWeight.Black, lineHeight = 30f, letterSpacingPx = TRACKING_TIGHT * 22.5f)
        Spacer(Modifier.height(1.875.dp))
        Row(
            Modifier.padding(top = 3.75.dp).height(15.dp),
            horizontalArrangement = Arrangement.spacedBy(5.625.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            when (state.summaryKind) {
                "fiscal" -> WebText(state.summaryText, 11.25f, palette.Amber.copy(alpha = 0.9f), FontWeight.Medium, lineHeight = 15f)
                "average" -> {
                    WebText(state.summaryText, 11.25f, palette.DiffText, palette.DiffWeight, lineHeight = 15f)
                    WebText(state.summaryAmount, 11.25f, palette.AverageAmount, FontWeight.Bold, lineHeight = 15f)
                }
                else -> {
                    val iconColor = when (state.diffIconRole) {
                        "amber" -> palette.AmberIcon
                        "emerald" -> palette.EmeraldIcon
                        else -> palette.NeutralIcon
                    }
                    LucideIcon(state.diffIcon, if (state.diffIconRole == "neutral") 13.dp else 15.dp, iconColor)
                    WebText(state.summaryText, 11.25f, palette.DiffText, palette.DiffWeight, lineHeight = 15f)
                    WebText(state.summaryAmount, 11.25f, roleColor(state.diffAmountRole, palette), FontWeight.Black, lineHeight = 15f)
                }
            }
        }
    }
}

/** کارت «تراکنش‌های «X»» (`rounded-3xl p-4` که 235 آن را `12px 14px` و شعاع ۲۴ می‌کند). */
@Composable
private fun DocumentsCard(drill: ReportDrillDownUiState, palette: ReportsPalette, extras: ReportsExtrasPalette, onDocument: (Int) -> Unit) {
    Column(Modifier.fillMaxWidth().box(extras.ListCard, extras.ListCardBorder, 24.dp).padding(horizontal = 14.dp + 1.dp, vertical = 12.dp + 1.dp)) {
        Row(Modifier.fillMaxWidth().height(24.5.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            WebText(drill.title, 15f, extras.ListTitle, FontWeight.Black, lineHeight = 22.5f)
            Box(Modifier.box(extras.CountBg, extras.CountBorder, 50.dp).padding(horizontal = 9.375.dp + 1.dp, vertical = 3.75.dp + 1.dp)) {
                WebText(drill.countText, 11.25f, extras.CountText, FontWeight.Bold, lineHeight = 15f)
            }
        }
        Spacer(Modifier.height(15.dp))
        if (drill.rows.isEmpty()) {
            EmptyBox(drill.emptyText, palette)
        } else {
            Column(Modifier.fillMaxWidth()) {
                drill.rows.forEach { row -> DocumentRow(row, extras) { onDocument(row.position) } }
            }
        }
    }
}

/**
 * یک ردیف (121): سرگروه تاریخ ۲۴٫۵ (`7px 4px 1px`، خط ۱px تا ۶px پیش از متن) + ۳ + فاصلهٔ ۲، جعبهٔ ردیف با حاشیهٔ ۲ بالا و پایین.
 */
@Composable
private fun DocumentRow(row: ReportDrillDownRowUi, extras: ReportsExtrasPalette, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().background(extras.ListRow).tap(onClick)) {
        val heading = row.dateHeading
        if (heading != null) {
            // `.hesabno-simple-report-date-group` جعبهٔ flex با `gap: 6px` است: هر واژه (و span ارقام 238) یک آیتم جداست.
            Row(
                Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 7.dp, bottom = 1.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                heading.split(' ').filter { it.isNotEmpty() }.forEach { word ->
                    WebText(word, 11f, extras.DateText, FontWeight.Black, lineHeight = 16.5f)
                }
                Box(Modifier.weight(1f).height(1.dp).background(extras.DateLine))
            }
            Spacer(Modifier.height(3.dp + 2.dp))
        }
        Spacer(Modifier.height(2.dp))
        Column(Modifier.fillMaxWidth().box(extras.RowBox, extras.RowBoxBorder, 14.dp).padding(horizontal = 8.dp + 1.dp, vertical = 7.dp + 1.dp)) {
            Row(
                Modifier.fillMaxWidth().height(18.8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(Modifier.weight(1f, fill = false), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    AccountMark(row, extras)
                    WebText(row.bank, 11f, extras.Bank, FontWeight.Black, lineHeight = 14.85f, overflow = TextOverflow.Ellipsis)
                }
                Spacer(Modifier.size(7.5.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(5.625.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (row.invalidAmount) {
                        WebText(
                            "⚠", 10f, extras.InvalidBadge, FontWeight.Black, lineHeight = 13.5f,
                            modifier = Modifier.semantics { contentDescription = INVALID_AMOUNT_LABEL },
                        )
                    }
                    WebText(row.amountText, 10f, extras.Amount, FontWeight.Black, lineHeight = 13.5f)
                    WebText("‹", 13.125f, extras.Arrow, extras.ArrowWeight, lineHeight = 18.75f)
                }
            }
            if (row.description.isNotEmpty()) {
                Spacer(Modifier.height(2.dp + 1.dp))
                WebText(
                    row.description, 9f, extras.Description, FontWeight.Normal, lineHeight = 12.15f,
                    modifier = Modifier.padding(horizontal = 4.dp), overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.height(2.dp))
    }
}

/** نشان حساب 139: جعبهٔ ۱۸dp با حاشیهٔ ۱ و شعاع ۶؛ لوگوی بانک ۱۲dp (img ۱۶ با padding ۲) یا شکلک ۱۲px. */
@Composable
private fun AccountMark(row: ReportDrillDownRowUi, extras: ReportsExtrasPalette) {
    val logo = row.logo
    val bitmap = remember(logo) { logo?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() } }
    val shape = RoundedCornerShape(6.dp)
    Box(
        Modifier.size(18.dp).clip(shape).background(extras.MarkBg).border(1.dp, extras.MarkBorder, shape),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(bitmap, row.bank, Modifier.padding(3.dp).fillMaxSize(), contentScale = ContentScale.Fit)
        } else {
            WebText(row.glyph, 12f, extras.Bank, FontWeight.Normal, lineHeight = 12f)
        }
    }
}

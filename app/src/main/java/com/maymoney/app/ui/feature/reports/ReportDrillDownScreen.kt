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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.shape.RoundedCornerShape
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
    val days = remember(drill.rows, chart.side) { drillDays(drill.rows, chart.side) }
    // UI-M4 (نمونهٔ طراحی ۴، تأیید مالک ۲۰۲۶-۱۲-۳۱): صفحه یک `LazyColumn` است تا سربرگ روزهای فهرست «تراکنش‌های «X»» مثل صورتحساب‌ها
    // چسبان باشد؛ سربرگ، دوره، جمع و نمودار بالای فهرست همان قبل‌اند.
    LazyColumn(
        modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars).testTag(DRILL_LIST_TAG),
        contentPadding = PaddingValues(bottom = 105.dp),
    ) {
        item(key = "drill-top") {
            Column(Modifier.padding(start = 15.dp, end = 15.dp, top = 15.dp)) {
                DrillHeader(drill, palette, extras, onBack)
                Spacer(Modifier.height(15.dp))
                PeriodRow(chart, palette, onPrevious, onNext, onOpenSheet)
                Spacer(Modifier.height(15.dp))
                DrillSummary(chart, palette)
                Spacer(Modifier.height(15.dp))
                ChartCard(chart, palette, extras, onChartMode, onDay, onPrevious, onNext)
                Spacer(Modifier.height(15.dp))
                DocumentsTitle(drill, extras)
            }
        }
        if (drill.rows.isEmpty()) {
            item(key = "drill-empty") { Box(Modifier.padding(horizontal = 15.dp, vertical = 6.dp)) { EmptyBox(drill.emptyText, palette) } }
        } else {
            statementDays(days, chart.themeRaw, palette.Page, 15.dp, onDocument, keyPrefix = "drill", notesToggle = false)
        }
    }
}

/** برچسب آزمون فهرست ریز سرفصل. */
internal const val DRILL_LIST_TAG = "drill-list"

/**
 * UI-M4: ردیف‌های «تراکنش‌های «X»» به قالب صورتحساب — هر سرگروه تاریخ (۱۰۵، «دوشنبه، ۱۷ آذر ۱۴۰۵») یک روز؛ نام حساب سطر ۱،
 * توضیح سطر ۲ خاکستری، مبلغ با رنگ سمت گزارش (هزینه قرمز، درآمد سبز)، ⚠ مبلغ نامعتبر همان؛ بی ماندهٔ لحظه‌ای.
 */
internal fun drillDays(rows: List<ReportDrillDownRowUi>, side: com.maymoney.app.domain.model.ReportSide): List<StatementDay> {
    var heading = ""
    val tone = if (side == com.maymoney.app.domain.model.ReportSide.INCOME) "emerald" else "rose"
    val mapped = rows.mapIndexed { i, r ->
        r.dateHeading?.let { heading = it }
        StatementRowUi(
            key = "drill-${r.position}-$i", position = r.position, dateText = heading, amountText = r.amountText, amountTone = tone,
            runningText = "", natureText = null, natureTone = "", partyIcon = r.glyph, partyLogo = r.logo, partyName = r.bank,
            notes = r.description.takeIf { it.isNotEmpty() }, chips = emptyList(), reversal = false, invalidAmount = r.invalidAmount,
        )
    }
    return StatementDays.group(mapped)
}

/** عنوان «تراکنش‌های «X»» و شمار اسناد بالای روزها. */
@Composable
private fun DocumentsTitle(drill: ReportDrillDownUiState, extras: ReportsExtrasPalette) {
    Row(Modifier.fillMaxWidth().height(24.5.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        WebText(drill.title, 15f, extras.ListTitle, FontWeight.Black, lineHeight = 22.5f)
        Box(Modifier.box(extras.CountBg, extras.CountBorder, 50.dp).padding(horizontal = 9.375.dp + 1.dp, vertical = 3.75.dp + 1.dp)) {
            WebText(drill.countText, 11.25f, extras.CountText, FontWeight.Bold, lineHeight = 15f)
        }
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

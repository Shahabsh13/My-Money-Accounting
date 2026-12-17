package com.maymoney.app.ui.feature.reports

import com.maymoney.app.domain.model.AdvancedReportEntry
import com.maymoney.app.domain.model.ReportBreakdownView
import com.maymoney.app.domain.model.ReportChartMode
import com.maymoney.app.domain.model.ReportPeriodType
import com.maymoney.app.domain.model.ReportSide
import com.maymoney.app.ui.components.Lucide

/**
 * وضعیت صفحهٔ سادهٔ «گزارش‌ها» (۵h-2). همهٔ متن‌ها از [ReportsFormatter]؛ Composable منطق مالی ندارد.
 * [summaryKind]: `diff` (اختلاف با دورهٔ قبل)، `fiscal` (سال مالی) یا `average` (میانگین).
 */
data class ReportsUiState(
    val loaded: Boolean = false,
    val themeRaw: String? = null,
    val periodType: ReportPeriodType = ReportPeriodType.MONTHLY,
    val side: ReportSide = ReportSide.EXPENSE,
    val chartMode: ReportChartMode = ReportChartMode.COMPARE,
    val breakdownView: ReportBreakdownView = ReportBreakdownView.LIST,
    val periodLabel: String = "",
    val caption: String = "",
    val valueText: String = "",
    val summaryKind: String = "diff",
    val summaryText: String = "",
    val summaryAmount: String = "",
    val diffIcon: Lucide = Lucide.ArrowLeftRight,
    /** نقش رنگ آیکون و مبلغ اختلاف: `amber`، `emerald`، `rose` یا `neutral`. */
    val diffIconRole: String = "neutral",
    val diffAmountRole: String = "emerald",
    val expenseShare: Float = 50f,
    val incomeShare: Float = 50f,
    val yearly: Boolean = false,
    /** ستون‌های مقایسه (درصد ارتفاع؛ null یعنی جای خالی). */
    val previousHeight: Float? = null,
    val currentHeight: Float = 12f,
    val nextHeight: Float? = null,
    /** اولین برچسب دیدنی محور «مقایسه» (اثر CSS WebView: فقط سطر اول دیده می‌شود) و اینکه برچسب وسط است. */
    val compareAxisLabel: String = "",
    val compareAxisIsCenter: Boolean = false,
    val days: List<ReportDayUi> = emptyList(),
    val dailyAxis: List<String> = emptyList(),
    val dailyToggleLabel: String = "روزانه",
    val dailyDisabled: Boolean = false,
    val breakdownTitle: String = "پولم کجا خرج شده؟",
    val rows: List<ReportRowUi> = emptyList(),
    val slices: List<ReportSliceUi> = emptyList(),
    val emptyText: String = "",
    val sheetOpen: Boolean = false,
    /** بند ۹-۲: حالت «پیشرفته» (فقط در حافظه؛ از `hesabno:reportsMode` خوانده می‌شود و هرگز نوشته نمی‌شود). */
    val advanced: Boolean = false,
    /** ردیف‌های منوی پیشرفته (`AdvancedReportMenuRules.entries`، از ViewModel؛ لایهٔ ui به use case وابسته نیست). */
    val menu: List<AdvancedReportEntry> = emptyList(),
    /** حباب ستون انتخاب‌شدهٔ نمودار روزانه/ماهانه (فقط در حالت «روزانه/ماهانه»). */
    val tooltip: ReportTooltipUi? = null,
    /** صفحهٔ «ریز سرفصل» باز (null یعنی گزارش ساده). */
    val drill: ReportDrillDownUiState? = null,
    /** برگهٔ دورهٔ «ریز سرفصل» باز است. */
    val drillSheetOpen: Boolean = false,
    /** انتخابگر «بازه زمانی دلخواه» باز (null یعنی بسته). */
    val picker: ReportRangePickerUi? = null,
    /** گزارش پیشرفتهٔ باز (`summary` = «خلاصه گزارش مالی»، بند 9-3)؛ null یعنی منو یا گزارش ساده. */
    val advancedReport: String? = null,
)

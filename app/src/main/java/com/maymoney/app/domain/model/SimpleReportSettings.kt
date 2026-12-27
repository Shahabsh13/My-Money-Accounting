package com.maymoney.app.domain.model

/**
 * وضعیت انتخاب گزارش ساده (state‌های `rq`): نوع دوره، سال/ماه (`U`/`V`)، تاریخ جاری روزانه/هفتگی (`B`)،
 * بازهٔ دلخواه (`C`)، زبانه، حالت نمودار و نمای تفکیک. از فاز C (C-8b3) مثل WebView در `hesabno:simpleReports_*` (فقط `stored_values`
 * پیش‌نمایش) به‌یاد می‌ماند.
 */
data class SimpleReportSettings(
    val periodType: ReportPeriodType,
    val year: Int,
    val month: Int,
    val currentDate: String,
    val custom: ReportDateRange,
    val side: ReportSide,
    val chartMode: ReportChartMode,
    val breakdownView: ReportBreakdownView,
)

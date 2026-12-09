package com.maymoney.app.domain.model

/**
 * وضعیت انتخاب گزارش ساده (state‌های `rq`): نوع دوره، سال/ماه (`U`/`V`)، تاریخ جاری روزانه/هفتگی (`B`)،
 * بازهٔ دلخواه (`C`)، زبانه، حالت نمودار و نمای تفکیک. Native این وضعیت را فقط می‌خواند و هرگز ذخیره نمی‌کند.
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

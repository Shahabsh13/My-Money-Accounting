package com.maymoney.app.domain.model

/**
 * گزارش سادهٔ فقط-خواندنی صفحهٔ «گزارش‌ها» برای یک [settings]: جمع بازهٔ جاری/قبل/بعد، مقدار زبانه ([value] = `ie`)،
 * قبل ([previousValue] = `J`) و بعد ([nextValue] = `R`)، اختلاف (`Y`)، سهم هزینه/درآمد (`Fe`/`Te`)، ستون‌های نمودار
 * روزانه، میانگین و ردیف‌های تفکیک.
 *
 * @property sharesVisible درصد ردیف‌ها و نمودار دایره‌ای فقط وقتی جمع تفکیک مثبت است (تصمیم صاحب پروژه ۱۴۰۵/۰۹/۲۰، سؤال ۷،
 * مثل خانه)؛ WebView با جمع ≤ ۰ «%۱۰۰.۰» با مبلغ منفی و دایرهٔ کامل نشان می‌داد.
 */
data class SimpleReport(
    val settings: SimpleReportSettings,
    val period: ReportPeriod,
    val current: ReportTotals,
    val previous: ReportTotals,
    val next: ReportTotals,
    val value: Long,
    val previousValue: Long,
    val nextValue: Long,
    val difference: Long,
    val expenseShare: Double,
    val incomeShare: Double,
    val days: List<ReportDayAmount>,
    val maxDayAmount: Long,
    val average: Long,
    val categories: List<ReportCategory>,
    val sharesVisible: Boolean = true,
)

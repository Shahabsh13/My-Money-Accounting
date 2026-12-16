package com.maymoney.app.domain.model

/**
 * بازهٔ «خلاصه گزارش مالی» و بازهٔ مقایسهٔ آن. [label] برچسب گزینه («این ماه»)، [previousLabel] «ماه قبل»/«دیروز»/…،
 * [daysCount] مخرج «متوسط … روزانه». زیرعنوان: [monthYear] («آذر ۱۴۰۵»، «سال ۱۴۰۵») یا تاریخ‌های [subFrom]/[subTo]
 * (کلید `yyyy/MM/dd`؛ [subTo] null با [subFrom] یعنی «… تا امروز»؛ [subFrom] null با [subTo] یعنی فقط یک روز) که ViewModel با
 * برچسب تاریخ اسکریپت 105 («امروز، …»، «روز هفته، …») می‌سازد.
 */
data class FinancialSummaryPeriod(
    val kind: FinancialSummaryPeriodKind,
    val start: String,
    val end: String,
    val label: String,
    val monthYear: String?,
    val subFrom: String?,
    val subTo: String?,
    val previousStart: String,
    val previousEnd: String,
    val previousLabel: String,
    val daysCount: Int,
)

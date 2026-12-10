package com.maymoney.app.domain.model

/** نمای کامل صفحهٔ «بودجه‌بندی هوشمند» برای دورهٔ فعال (ماه امروز). */
data class BudgetPageView(
    /** سال دوره به همان شکل رشتهٔ `Rt` (مثلاً `1405`). */
    val year: String,
    /** ماه دوره به همان شکل دو رقمی `Rt` (مثلاً `09`). */
    val month: String,
    /** نام ماه (`ci[parseInt(month) - 1]`). */
    val monthName: String,
    val overview: BudgetOverview,
    /** کارت‌های بودجهٔ دوره به ترتیب اصلی؛ خالی یعنی جعبهٔ «هیچ بودجه‌ای برای این ماه تعریف نشده است». */
    val cards: List<BudgetCard>,
)

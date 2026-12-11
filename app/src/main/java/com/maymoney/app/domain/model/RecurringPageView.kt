package com.maymoney.app.domain.model

/**
 * نمای صفحهٔ «تراکنش‌های دوره‌ای» (`Aq`) برای یک فیلتر.
 *
 * @property monthlyExpense جمع ماهانه‌شدهٔ قواعد فعال هزینه (`S`؛ اعشاری، رابط با `F0` گرد می‌کند).
 * @property monthlyIncome همان برای درآمد (`_`).
 * @property dueCount شمار قواعد فعال سررسیدشده (`z`)؛ بنر فقط وقتی > ۰.
 * @property allCount شمار کل (`همه (N)`)؛ هر شمارندهٔ دیگر برابر اندازهٔ فهرست همان فیلتر.
 * @property cards کارت‌های فیلتر به ترتیب اصلی؛ خالی یعنی جعبهٔ «هیچ تراکنش دوره‌ای در این فیلتر یافت نشد».
 */
data class RecurringPageView(
    val filter: RecurringFilter,
    val monthlyExpense: Double,
    val monthlyIncome: Double,
    val dueCount: Int,
    val allCount: Int,
    val expenseCount: Int,
    val incomeCount: Int,
    val transferCount: Int,
    val pausedCount: Int,
    val cards: List<RecurringCard>,
)

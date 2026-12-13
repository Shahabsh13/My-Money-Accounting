package com.maymoney.app.domain.model

/**
 * `summary` یک سال بستهٔ مالی (نوشتهٔ `G4` هنگام بستن). مبلغ null یعنی نبود یا عدد صحیح نبود.
 *
 * @property invalidAmount true یعنی یکی از مبالغ (یا مانده‌ای در [permanentAccounts]) مقدار غیرعددی داشت؛ Native آن را
 * صفر می‌شمارد و پرچم می‌زند (تصمیم ۴ صاحب پروژه).
 */
data class FiscalYearSummary(
    val totalIncome: Long?,
    val totalExpense: Long?,
    val netProfitLoss: Long?,
    val profitDestinationAccount: String?,
    val permanentAccounts: List<FiscalSummaryAccount>,
    val invalidAmount: Boolean,
)

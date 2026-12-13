package com.maymoney.app.domain.model

/**
 * پیش‌نمایش بستن سال مالی فعال (`yS` در `067-inline.js`): جمع درآمد/هزینه، سود یا زیان، حساب‌های موقت و دائم و پیش‌فرض‌های
 * سال بعد. فقط خواندنی؛ هیچ سندی صادر نمی‌شود.
 */
data class FiscalYearPreview(
    val totalIncome: Long,
    val totalExpense: Long,
    val netProfitLoss: Long,
    val temporaryAccounts: List<FiscalAccountLine>,
    val permanentAccounts: List<FiscalAccountLine>,
    val profitDestinationAccount: String,
    val closingDate: String,
    val newFiscalYearTitle: String,
    val newFiscalYearStartDate: String,
    val newFiscalYearEndDate: String,
    val invalidAmount: Boolean,
)

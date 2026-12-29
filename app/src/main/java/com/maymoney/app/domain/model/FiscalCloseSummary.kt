package com.maymoney.app.domain.model

/**
 * شیء `summary` سال بسته (`B` در `G4`؛ فاز C، C-9 بخش ۲). جمع‌ها از ماندهٔ «خودِ» هر سرفصل موقت (B131/B133/B134)؛ [totalPermanentTransferred]
 * همان جمع مانده‌های مثبت دائم WebView (فقط نمایشی).
 */
data class FiscalCloseSummary(
    val totalIncome: Long,
    val totalExpense: Long,
    val netProfitLoss: Long,
    val profitDestinationAccount: String,
    val totalPermanentTransferred: Long,
    val permanentAccounts: List<FiscalCloseLine>,
    val temporaryAccounts: List<FiscalCloseLine>,
    val closingDate: String,
)

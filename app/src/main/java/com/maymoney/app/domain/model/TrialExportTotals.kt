package com.maymoney.app.domain.model

/** جمع‌های «ترازنامه آزمایشی» در خروجی (`{totalDebitFlow, totalCreditFlow, totalDebitBalance, totalCreditBalance}` در `tq`). */
data class TrialExportTotals(
    val debitFlow: Long,
    val creditFlow: Long,
    val debitBalance: Long,
    val creditBalance: Long,
)

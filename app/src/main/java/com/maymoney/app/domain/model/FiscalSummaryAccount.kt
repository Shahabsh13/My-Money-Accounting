package com.maymoney.app.domain.model

/** یک حساب دائم منتقل‌شده در `summary.permanentAccounts` سال بسته؛ [endingBalance] null یعنی نبود یا غیرعددی. */
data class FiscalSummaryAccount(
    val accountId: LegacyId?,
    val accountName: String?,
    val endingBalance: Long?,
    val invalidAmount: Boolean,
)

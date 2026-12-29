package com.maymoney.app.domain.model

/**
 * یک ردیف `summary.temporaryAccounts`/`summary.permanentAccounts` سال بسته (`yS`؛ فاز C، C-9 بخش ۲). موقت: [endingBalance] = [closedAmount]
 * = ماندهٔ علامت‌دار (B131؛ WebView `Math.abs`). دائم: [openingBalance] = [endingBalance] و [nature] «debit»/«credit».
 */
data class FiscalCloseLine(
    val accountId: LegacyId?,
    val accountName: String?,
    val accountCode: String?,
    val group: String?,
    val endingBalance: Long,
    val closedAmount: Long? = null,
    val openingBalance: Long? = null,
    val nature: String? = null,
)

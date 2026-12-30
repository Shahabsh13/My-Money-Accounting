package com.maymoney.app.data.local.query

/** سطر خروجی جمع ردیف‌های سند مرکب ([LedgerSql.BALANCE_LEG_SUMS] و [LedgerSql.SPLIT_LEG_SUMS]). */
data class LegSumRow(
    val account: String?,
    val side: String,
    val reversalFlag: Boolean,
    val amountSum: Long?,
    val missingAmountCount: Long,
    val date: String?,
    val hasCheck: Boolean,
    val checkStatus: String?,
    val checkDebtCanceled: Boolean?,
    val accountId: String? = null,
)

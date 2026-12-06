package com.maymoney.app.data.local.query

/** سطر خروجی [LedgerSql.BALANCE_BUCKETS]: امضای سندهای ساده و جمع مبالغشان. */
data class BalanceBucketRow(
    val account: String?,
    val category: String?,
    val destinationAccount: String?,
    val feeAccount: String?,
    val type: String?,
    val method: String?,
    val hasCheck: Boolean,
    val checkStatus: String?,
    val checkLinkedBank: String?,
    val checkDebtCanceled: Boolean?,
    val reversalFlag: Boolean,
    val amountSum: Long?,
    val missingAmountCount: Long,
    val feeSum: Long,
    val documentCount: Long,
)

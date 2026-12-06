package com.maymoney.app.data.local.query

/** سطر خروجی [LedgerSql.COMPOUND_SIGNATURES]. */
data class CompoundSignatureRow(
    val legAccounts: String?,
    val reversalFlag: Boolean,
    val feeAccountRef: String,
    val positiveFeeSum: Long,
    val documentCount: Long,
)

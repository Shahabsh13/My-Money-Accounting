package com.maymoney.app.data.local.query

/** سطر خروجی [LedgerSql.SPLIT_BUCKETS]: امضای تفکیک درآمد/هزینه با تاریخ. */
data class SplitBucketRow(
    val date: String?,
    val type: String?,
    val category: String?,
    val compoundFlag: Boolean,
    val reversalFlag: Boolean,
    val hasCheck: Boolean,
    val checkStatus: String?,
    val checkDebtCanceled: Boolean?,
    val refundFlag: Boolean,
    val refundCategoryGroup: String?,
    val reversalOfDocNumber: String?,
    val reversalOfDocNumberIsNumber: Boolean?,
    val amountSum: Long?,
    val missingAmountCount: Long,
    val feeSum: Long,
    val documentCount: Long,
    val categoryId: String? = null,
)

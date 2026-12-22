package com.maymoney.app.data.local.query

/** ستون‌های فیلتر پیشرفتهٔ فهرست تراکنش‌ها (فاز C، C-1c؛ [com.maymoney.app.data.local.dao.TransactionDao.getFilterFields]). */
data class TransactionFilterRow(
    val position: Int,
    val type: String?,
    val method: String?,
    val hasCheck: Boolean,
    val account: String?,
    val destinationAccount: String?,
    val category: String?,
    val date: String?,
    val amount: Long?,
    val title: String?,
    val description: String?,
    val project: String?,
    val familyMember: String?,
    val attachment: String?,
    val extraJson: String?,
)

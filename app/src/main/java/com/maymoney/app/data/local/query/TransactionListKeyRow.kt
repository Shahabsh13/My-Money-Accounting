package com.maymoney.app.data.local.query

/** ستون‌های سبک سند برای فهرست تراکنش‌ها ([com.maymoney.app.data.local.dao.TransactionDao.getListKeys]). */
data class TransactionListKeyRow(
    val position: Int,
    val jsId: String?,
    val jsIdIsNumber: Boolean?,
    val documentNumber: String?,
    val documentNumberIsNumber: Boolean?,
    val date: String?,
    val time: String?,
    val type: String?,
    val amount: Long?,
    val feeAmount: Long?,
    val method: String?,
    val isReversal: Boolean?,
    val hasCheck: Boolean,
    val checkStatus: String?,
    val checkDebtCanceled: Boolean?,
)

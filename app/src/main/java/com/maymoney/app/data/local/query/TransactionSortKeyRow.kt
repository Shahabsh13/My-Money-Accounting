package com.maymoney.app.data.local.query

/** ستون‌های مرتب‌سازی سند ([com.maymoney.app.data.local.dao.TransactionDao.getSortKeys]). */
data class TransactionSortKeyRow(
    val position: Int,
    val jsId: String?,
    val jsIdIsNumber: Boolean?,
    val documentNumber: String?,
    val documentNumberIsNumber: Boolean?,
    val date: String?,
    val time: String?,
)

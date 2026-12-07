package com.maymoney.app.domain.model

/** فیلدهایی که `Qr` برای مرتب‌سازی اسناد می‌خواند؛ برای «آخرین تراکنش‌ها» بدون خواندن کل اسناد. */
data class TransactionSortKey(
    val position: Int,
    val id: LegacyId?,
    val documentNumber: LegacyId?,
    val date: String?,
    val time: String?,
)

package com.maymoney.app.domain.model

/**
 * ستون‌های سبک یک سند برای فهرست «دفتر تراکنش‌ها و اسناد»: مرتب‌سازی `Qr`، فیلتر زبانه‌ها، گروه روز و
 * جمع خالص روز (با اصلاح چک‌های برگشتی اسکریپت 101)، بدون خواندن متن‌ها و JSON سند.
 */
data class TransactionListKey(
    val position: Int,
    val id: LegacyId?,
    val documentNumber: LegacyId?,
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

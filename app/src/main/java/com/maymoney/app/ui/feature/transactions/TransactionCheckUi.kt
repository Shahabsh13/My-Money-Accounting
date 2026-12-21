package com.maymoney.app.ui.feature.transactions

/**
 * بخش «مشخصات چک صیادی» کارت بازشده (فقط نمایش؛ دکمه‌های وضعیت چک در برش C-4 وصل می‌شوند).
 *
 * @property passLabel «وصول چک به حساب» / «پاس‌شدن چک و کسر از حساب» (null وقتی وصول/پاس شده است).
 */
data class TransactionCheckUi(
    val status: String?,
    val statusLabel: String,
    val number: String,
    val dueDate: String,
    val bank: String,
    val linkedLabel: String,
    val linked: String,
    val sayadi: String?,
    val passLabel: String?,
    val canBounce: Boolean,
    val canReset: Boolean,
)

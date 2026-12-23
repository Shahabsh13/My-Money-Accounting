package com.maymoney.app.ui.feature.transactions

/**
 * بخش «مشخصات چک صیادی» کارت بازشده؛ دکمه‌های وضعیت چک از فاز C (برش C-4) به [TransactionCardActions] وصل‌اند.
 *
 * @property passLabel «وصول چک به حساب» / «پاس‌شدن چک و کسر از حساب» (null وقتی وصول/پاس شده است، و برای چک پرداختی
 *   برگشت‌خورده/مسترد شده: اسکریپت 135 + CSS 235 `[data-hesabno-check-terminal] [data-hesabno-check-pass]`).
 * @property resetLabel «تغییر وضعیت به در جریان»، یا «برگشت به در جریان» برای چک برگشت‌خورده/مسترد شده (135).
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
    val resetLabel: String = "تغییر وضعیت به در جریان",
)

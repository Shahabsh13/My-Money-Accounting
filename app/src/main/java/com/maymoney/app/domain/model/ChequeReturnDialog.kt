package com.maymoney.app.domain.model

/**
 * پنجرهٔ «پیگیری برگشت چک» (`open` در `144-hesabno-check-return-confirm.js`) برای چک [position].
 *
 * @property amountText مبلغ چک «۸٬۰۰۰٬۰۰۰ ریال» (`(Number(amount) || 0).toLocaleString("fa-IR") + " ریال"`).
 * @property numberText شمارهٔ چک با ارقام فارسی (`te(check.number)`) یا «—».
 * @property settled `stillDue <= 0`: هر دو گزینه غیرفعال‌اند.
 * @property note متن پایین پنجره (`p:last-child`).
 */
data class ChequeReturnDialog(
    val position: Int,
    val amountText: String,
    val numberText: String,
    val settled: Boolean,
    val note: String,
)

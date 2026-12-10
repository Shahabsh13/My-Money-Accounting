package com.maymoney.app.domain.model

/**
 * کارت یک پیامک در صندوق «پیامبانک هوشمند» (`article` در `zq`).
 *
 * @property receivedLabel `receivedAt || "پیامک بانکی"` پس از برچسب تاریخ اسکریپت 105.
 * @property isIncome `type === "income"` (رنگ سبز و «+»)؛ در غیر این صورت قرمز و «-».
 * @property incomeSelected / [expenseSelected] دکمهٔ فعال «واریز»/«پرداخت» (نوع ناشناخته: هیچ‌کدام).
 * @property amountText علامت و `Ot(String(amount))` بدون برچسب ارز.
 * @property balanceText «مانده: …» یا null وقتی `balance` نیست.
 * @property accountName نام تنها حساب بانکی منطبق (`_0`) یا null.
 */
data class BankSmsCard(
    val key: String,
    val bankName: String,
    val receivedLabel: String,
    val isIncome: Boolean,
    val incomeSelected: Boolean,
    val expenseSelected: Boolean,
    val amountText: String,
    val balanceText: String?,
    val rawText: String,
    val registered: Boolean,
    val accountName: String?,
) {
    /** متن دکمهٔ وضعیت. */
    val statusLabel: String get() = if (registered) "ثبت شده ✓" else "در انتظار ثبت"

    /** متن دکمهٔ ثبت. */
    val actionLabel: String get() = if (registered) "ثبت مجدد سند" else "ثبت تراکنش"
}

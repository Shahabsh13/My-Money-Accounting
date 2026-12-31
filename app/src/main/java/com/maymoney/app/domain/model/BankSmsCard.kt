package com.maymoney.app.domain.model

/**
 * کارت یک پیامک در صندوق «پیامبانک هوشمند» (`article` در `zq`).
 *
 * @property receivedLabel `receivedAt || "پیامک بانکی"` پس از برچسب تاریخ اسکریپت 105.
 * @property isIncome `type === "income"` (رنگ سبز و «+»)؛ `expense` قرمز و «-».
 * @property neutral نوع نه `income` نه `expense` (مثلاً `transfer`): کارت خنثی خاکستری بی‌علامت (اصلاح Native؛ WebView آن را
 *   قرمز و «-» مثل برداشت نشان می‌دهد در حالی که هیچ دکمهٔ نوعی فعال نیست).
 * @property incomeSelected / [expenseSelected] دکمهٔ فعال «واریز»/«پرداخت» (نوع ناشناخته: هیچ‌کدام).
 * @property amountText علامت و ارقام مبلغ بدون برچسب ارز (اصلاح Native: اعشار گرد و مبلغ منفی با قدرمطلق، نه `Ot` WebView).
 * @property balanceText «مانده: …» یا null وقتی `balance` نیست یا رقمی ندارد (اصلاح Native: WebView «مانده:» خالی می‌نوشت).
 * @property accountName نام تنها حساب بانکی منطبق (`_0`) یا null.
 * @property position جایگاه پیامک در صندوق (`position`)؛ نوشتن‌های فاز C فقط همان پیامک را تغییر می‌دهند (B88).
 * @property accountChip N29: بانک پیامک با بیش از یک حساب می‌خورد و چیزی آموخته نشده ⇒ متن تراشهٔ «کدوم حساب؟ (…پسوند)»؛ وگرنه null.
 * @property accountLearned N29: حساب از پسوند آموخته‌شده آمد.
 */
data class BankSmsCard(
    val key: String,
    val bankName: String,
    val receivedLabel: String,
    val isIncome: Boolean,
    val neutral: Boolean,
    val incomeSelected: Boolean,
    val expenseSelected: Boolean,
    val amountText: String,
    val balanceText: String?,
    val rawText: String,
    val registered: Boolean,
    val accountName: String?,
    val position: Int = -1,
    val accountChip: String? = null,
    val accountLearned: Boolean = false,
) {
    /** متن دکمهٔ وضعیت. */
    val statusLabel: String get() = if (registered) "ثبت شده ✓" else "در انتظار ثبت"

    /** متن دکمهٔ ثبت. */
    val actionLabel: String get() = if (registered) "ثبت مجدد سند" else "ثبت تراکنش"
}

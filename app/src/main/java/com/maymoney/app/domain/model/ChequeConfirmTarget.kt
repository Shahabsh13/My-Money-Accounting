package com.maymoney.app.domain.model

/**
 * چک در انتظار برای «تایید وصول به حساب» / «تایید پاس‌شدن و کسر از حساب» (`S(he)` در `B9`): دریافتی ⇒ انتخابگر حساب `Mr`،
 * پرداختی ⇒ پنجرهٔ تأیید پاس‌شدن.
 *
 * @property amount مبلغ چک برای `Ze(amount)`.
 * @property numberText `te(check.number || "")`.
 * @property bankText `check.linkedBank || account || "حساب بانکی مرتبط"` (ردیف «حساب بانکی دسته‌چک:»).
 * @property chosen حسابی که دکمهٔ «تایید و کسر از حساب» می‌فرستد (`linkedBank || account`).
 * @property minDate سررسید نرمال‌شده (کمینهٔ «تاریخ واقعی وصول / پاس‌شدن»، اسکریپت 142) یا null.
 * @property defaultDate تاریخ پیش‌فرض وصول: امروز، نه پیش از سررسید.
 */
data class ChequeConfirmTarget(
    val position: Int,
    val income: Boolean,
    val amount: Long?,
    val numberText: String,
    val bankText: String,
    val chosen: String?,
    val minDate: String?,
    val defaultDate: String,
)

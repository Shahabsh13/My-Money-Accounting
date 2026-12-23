package com.maymoney.app.domain.model

/**
 * فرم «ثبت پرداخت جایگزین» (`showAccounts` در 144) برای چک [position].
 *
 * @property accounts حساب‌های فعال بانک/صندوق به ترتیب اصلی (`group === "bank" || "cash"`، `active !== false`).
 * @property defaultAccount نام نخستین بانک، وگرنه نخستین حساب؛ null بی حساب.
 * @property amountDigits مبلغ پیش‌فرض (= مانده) با ارقام لاتین بی جداکننده؛ خالی برای صفر.
 * @property remaining ماندهٔ بدهی (`max(0, |amount| − paid)`).
 * @property remainingText «پرداخت‌شده: X · مانده: Y ریال» یا «این بدهی قبلاً کامل تسویه شده است.».
 * @property intro متن نخست («فقط مبلغ واقعاً پرداخت‌شده …» یا «حساب بانکی یا صندوق فعال برای انتخاب پیدا نشد.»).
 * @property canSave `accounts` ناتهی و `remaining > 0`.
 * @property minDate تاریخ سند چک (کمینهٔ تاریخ پرداخت؛ «yyyy/MM/dd» لاتین) یا null.
 */
data class ChequePaymentForm(
    val position: Int,
    val accounts: List<Account>,
    val defaultAccount: String?,
    val amountDigits: String,
    val remaining: Long,
    val remainingText: String,
    val intro: String,
    val canSave: Boolean,
    val minDate: String?,
)

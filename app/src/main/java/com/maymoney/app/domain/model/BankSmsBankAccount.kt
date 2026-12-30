package com.maymoney.app.domain.model

/**
 * سرفصلی از `accounts_v5` با فیلدهایی که تطبیق بانک پیامک (`_0`) می‌خواند: نام، گروه و `bankName`.
 *
 * دریافت پیامک با برنامهٔ بسته (B175–B180، ۲۰۲۶-۱۲-۳۰؛ رفتار تازهٔ تأییدشدهٔ مالک، بیرون از هم‌ارزی WebView) شناسه ([id])، فعال بودن
 * ([active]) و شمارهٔ کارت/حساب ([cardNumber]/[accountNumber]) را هم برای پیدا کردن حساب همان بانک و چهار رقم آخر کارت می‌خواند.
 */
data class BankSmsBankAccount(
    val name: String?,
    val group: String?,
    val bankName: String?,
    val id: String? = null,
    val active: Boolean? = null,
    val cardNumber: String? = null,
    val accountNumber: String? = null,
)

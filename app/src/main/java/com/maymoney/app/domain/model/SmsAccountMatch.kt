package com.maymoney.app.domain.model

/**
 * N29 (یادگیری حساب پیامک، تأیید مالک ۲۰۲۶-۱۲-۳۱): حساب بانکی یک پیامک.
 * - [Resolved] یک حساب پیدا شد (آموخته‌شده، شمارهٔ کارت/حساب برابر، تنها حساب آن بانک یا حساب به خاطر سپرده)؛
 * - [Ambiguous] بانک پیامک با بیش از یک حساب کاربر می‌خورد و هنوز چیزی آموخته نشده ⇒ تراشهٔ «کدوم حساب؟ (…[suffix])»؛
 * - [Ignored] کاربر پیامک‌های این پسوند یا کل این بانک را نادیده گرفته است؛
 * - [None] هیچ حسابی (بانک ناشناخته یا بی حساب).
 */
sealed interface SmsAccountMatch {
    data class Resolved(val account: BankSmsBankAccount, val learned: Boolean = false) : SmsAccountMatch

    data class Ambiguous(val bankKey: String, val suffix: String?, val candidates: List<BankSmsBankAccount>) : SmsAccountMatch

    data object Ignored : SmsAccountMatch

    data object None : SmsAccountMatch
}

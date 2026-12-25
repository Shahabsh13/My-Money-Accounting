package com.maymoney.app.domain.model

/**
 * نتیجهٔ «ثبت تراکنش»/«ثبت مجدد سند»/«ثبت مستقیم تراکنش» (`xe` در `zq`): فرم ثبت سند با [template] باز می‌شود و پس از ثبت
 * موفق پیامک [key] در جایگاه [position] «ثبت شده» می‌شود ([position] = -1 برای پیامکی که هنوز در صندوق نیست، زبانهٔ تحلیل)؛
 * یا [toast] وقتی حساب بانکی منطبق یکتا پیدا نشد (فرم باز نمی‌شود).
 */
sealed interface BankSmsRegistration {
    data class Open(val type: String, val template: TransactionTemplate, val key: String, val position: Int, val toast: String) : BankSmsRegistration

    data class NoAccount(val toast: String) : BankSmsRegistration
}

package com.maymoney.app.domain.model

/** نتیجهٔ «ثبت نوبت جاری» (`U` در `Aq`، فاز C، C-7). */
sealed class RecurringRegisterResult {
    /** سند [document] در ابتدای اسناد و قاعدهٔ بعدی [rule] در یک تراکنش نوشته شد؛ [toast] پیام WebView. */
    data class Registered(val document: Transaction, val rule: RecurringRule, val toast: String) : RecurringRegisterResult()

    /** هیچ چیز نوشته نشد و [message] نشان داده می‌شود (B99 تاریخ بیرون سال مالی، B101 مبلغ نامعتبر). */
    data class Refused(val message: String) : RecurringRegisterResult()

    /** قاعده دیگر نیست یا ثبت‌پذیر نیست (متوقف/تکمیل‌شده). */
    data object Missing : RecurringRegisterResult()
}

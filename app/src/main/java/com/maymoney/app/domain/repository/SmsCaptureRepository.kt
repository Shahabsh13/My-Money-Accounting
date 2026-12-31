package com.maymoney.app.domain.repository

import com.maymoney.app.domain.model.SmsIgnoreState
import com.maymoney.app.domain.model.SmsLearnedAccount
import com.maymoney.app.domain.model.SuspiciousSms

/**
 * حالت «دریافت پیامک بانکی با برنامهٔ بسته» (B175–B180، ۲۰۲۶-۱۲-۳۰؛ رفتار تازهٔ تأییدشدهٔ مالک) روی همین دستگاه (جدول
 * `device_preferences`؛ هرگز در پشتیبان JSON نیست و بازیابی/ریست به آن دست نمی‌زند):
 * - حسابی که کاربر برای یک بانک (و چهار رقم آخر کارت/حساب) یک بار انتخاب کرد ([rememberedAccount]/[rememberAccount])؛
 * - شماره‌فرستنده‌هایی که کاربر برای بانک‌ها گذاشت ([senders]: فرستندهٔ نرمال‌شده ⇒ شناسهٔ بانک کتابخانه)؛
 * - پیامک‌های «نامفهوم» در انتظار نمونه ([suspicious]).
 * فراخوانی‌ها هم‌زمان‌اند (مثل [DevicePreferenceRepository]).
 */
interface SmsCaptureRepository {
    /** مرجع حساب به خاطر سپرده برای کلید [key] (`id:<شناسه>` یا `name:<نام>`)، یا null. */
    fun rememberedAccount(key: String): String?

    /** همان مرجع [ref] برای همهٔ [keys]. */
    fun rememberAccount(keys: Collection<String>, ref: String)

    fun senders(): Map<String, String>

    fun setSender(sender: String, bankId: String)

    fun suspicious(): List<SuspiciousSms>

    fun saveSuspicious(items: List<SuspiciousSms>)

    /** N29: پسوندهای آموخته‌شده (پسوند حساب/کارت پیامک ⇒ حساب)؛ همین گوشی، بیرون از پشتیبان. */
    fun learned(): List<SmsLearnedAccount> = emptyList()

    fun saveLearned(items: List<SmsLearnedAccount>) = Unit

    /** N29: پسوندها و بانک‌های نادیده. */
    fun ignored(): SmsIgnoreState = SmsIgnoreState()

    fun saveIgnored(state: SmsIgnoreState) = Unit
}

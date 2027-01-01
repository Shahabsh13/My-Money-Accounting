package com.maymoney.app.domain.repository

import com.maymoney.app.domain.model.SmsQuickProfile

/**
 * B233: [SmsQuickProfile] و کلیدهای پیامک‌هایی که «اعلان اول» گرفتند — در فایل‌های کوچک همین گوشی (بی Room، بی پشتیبان)، تا گیرندهٔ
 * پیامک با فرایند تازه در چند میلی‌ثانیه اعلان بدهد. خطای خواندن ⇒ null/خالی؛ خطای نوشتن بی‌صدا.
 */
interface SmsQuickProfileRepository {
    fun profile(): SmsQuickProfile?

    fun save(profile: SmsQuickProfile)

    /** اعلان اول (یا اعلان سادهٔ مهلت) برای پیامک [key] روی گوشی نشان داده شد. */
    fun markShown(key: String)

    fun wasShown(key: String): Boolean
}

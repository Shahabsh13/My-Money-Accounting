package com.maymoney.app.domain.repository

import com.maymoney.app.domain.model.UserProfile

/**
 * نوشتن «ذخیره و تأیید» پروفایل (فاز C، C-8c) **فقط** در جدول `user_profile` پایگاه پیش‌نمایش Native؛ هرگز `kv_store`
 * (`hesabno:user_profile`) و هرگز `hesabno:currency`.
 */
interface ProfileWriteRepository {
    /** سطر یکتای `user_profile` همین حالا (پایهٔ برنامهٔ ذخیره). */
    suspend fun profile(): UserProfile?

    /**
     * جایگزینی سطر با [profile] که فقط [changedKeys] آن نسبت به سطر ذخیره‌شده عوض شده‌اند؛ همان کلیدها از `extraJson` (مثلاً
     * null صریح قدیمی) برداشته می‌شوند تا خروجی JSON کلید تکراری نداشته باشد.
     */
    suspend fun save(profile: UserProfile, changedKeys: List<String>)
}

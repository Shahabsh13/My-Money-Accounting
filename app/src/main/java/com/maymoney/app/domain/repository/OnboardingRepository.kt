package com.maymoney.app.domain.repository

import com.maymoney.app.domain.model.OnboardingSource
import com.maymoney.app.domain.model.UserProfile

/**
 * ذخیرهٔ اجرای اول نسخهٔ نصبی (217 WebView) فقط در `stored_values` و `user_profile` پایگاه Native؛ هرگز `kv_store` و هرگز
 * `hesabno:currency`.
 */
interface OnboardingRepository {
    suspend fun source(): OnboardingSource

    /** نوشتن کلیدهای `stored_values` به همین ترتیب. */
    suspend fun write(values: List<Pair<String, String>>)

    /** حذف یک کلید `stored_values` (`localStorage.removeItem`). */
    suspend fun remove(key: String)

    suspend fun profile(): UserProfile?

    suspend fun saveProfile(profile: UserProfile)
}

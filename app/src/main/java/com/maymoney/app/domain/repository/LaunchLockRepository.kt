package com.maymoney.app.domain.repository

import com.maymoney.app.domain.model.LaunchLockSource

/**
 * قفل شروع در `stored_values` پایگاه Native (نسخهٔ نصبی: `maymoney.db`؛ پیش‌نمایش debug: پایگاه پیش‌نمایش). فقط خواندن سه کلید
 * قفل و، برای PIN نامعتبر، نوشتن `hesabno:lock`/`hesabno:biometric` (مثل 067)؛ هرگز `kv_store` و هرگز `hesabno:currency`.
 */
interface LaunchLockRepository {
    suspend fun source(): LaunchLockSource

    /** نوشتن کلیدهای `stored_values` به همین ترتیب (فقط `hesabno:lock` و `hesabno:biometric`). */
    suspend fun write(values: List<Pair<String, String>>)
}

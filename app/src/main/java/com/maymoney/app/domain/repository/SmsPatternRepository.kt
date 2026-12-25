package com.maymoney.app.domain.repository

import com.maymoney.app.domain.model.SmsPattern

/** الگوهای پیامک سفارشی (`hesabno:payambank:custom_patterns`)؛ Native فقط در `stored_values` پایگاه پیش‌نمایش می‌نویسد. */
interface SmsPatternRepository {
    /** همهٔ الگوهای ذخیره‌شده به ترتیب (آرایهٔ نامعتبر یا نبود کلید ⇒ خالی، مثل `vk`). */
    suspend fun getAll(): List<SmsPattern>

    /** جایگزینی کل فهرست (`S9`). */
    suspend fun saveAll(patterns: List<SmsPattern>)
}

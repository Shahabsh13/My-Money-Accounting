package com.maymoney.app.domain.model

/** خطای اعتبارسنجی یک فیلد: حلقهٔ صورتی روی [field] و پیام کوتاه پایین صفحه [message]. */
data class ProfileFieldError(
    val field: ProfileField,
    val message: String,
)

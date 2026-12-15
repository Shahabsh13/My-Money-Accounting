package com.maymoney.app.ui.feature.profile

/**
 * دکمه‌های نوشتنی «ویرایش پروفایل» که در فاز A فقط ظاهرند: «ذخیره و تأیید» با فرم معتبر (تصمیم ۳ بند ۸؛ بی پیام و بی هیچ
 * نوشتن در `kv_store` یا Room). فرم نامعتبر خطای همان فیلدها را نشان می‌دهد و به این‌جا نمی‌رسد.
 */
enum class ProfileUnwiredAction { SAVE }

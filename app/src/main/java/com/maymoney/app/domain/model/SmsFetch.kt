package com.maymoney.app.domain.model

/**
 * نتیجهٔ «دریافت از گوشی» یا پاسخ پنجرهٔ مجوز پیامک: پیام کوتاه ([toast]، null = بی‌پیام)، این‌که پنجرهٔ مجوز اندروید
 * (READ_SMS + RECEIVE_SMS) باید باز شود ([requestPermission]) و اعلان‌های پیامک‌های تازه برای فرستادن ([notices]).
 */
data class SmsFetch(
    val toast: String?,
    val requestPermission: Boolean = false,
    val notices: List<SmsNotice> = emptyList(),
    val added: Int = 0,
)

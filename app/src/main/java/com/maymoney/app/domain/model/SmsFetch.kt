package com.maymoney.app.domain.model

/**
 * نتیجهٔ «دریافت از گوشی» یا پاسخ پنجرهٔ مجوز پیامک: پیام کوتاه ([toast]، null = بی‌پیام)، این‌که پنجرهٔ مجوز اندروید
 * (READ_SMS + RECEIVE_SMS) باید باز شود ([requestPermission]) و اعلان‌های پیامک‌های تازه برای فرستادن ([notices]). B233: [skip]،
 * [parsed] و [bank] فقط از `SmsCaptureUseCase.receive` (گزارش دریافت پیامک).
 */
data class SmsFetch(
    val toast: String?,
    val requestPermission: Boolean = false,
    val notices: List<SmsNotice> = emptyList(),
    val added: Int = 0,
    /** B233: چرا پیامک رسیده اعلان نگرفت (null ⇒ اعلان دارد یا پیامک نیست)؛ فقط برای «گزارش دریافت پیامک». */
    val skip: SmsSkipReason? = null,
    /** B233: مبلغ پیامک رسیده خوانده شد. */
    val parsed: Boolean = false,
    /** B233: نام بانک شناخته‌شدهٔ پیامک رسیده (بی متن پیامک). */
    val bank: String? = null,
)

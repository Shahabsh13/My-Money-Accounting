package com.maymoney.app.domain.model

/**
 * B233 (۲۰۲۷-۰۱-۰۱): یک ردیف «گزارش دریافت پیامک» — فقط روی همین گوشی (پوشهٔ `no_backup`)، هرگز در پشتیبان JSON، گوگل درایو یا
 * پایگاه Room. متن و شمارهٔ فرستندهٔ پیامک نگه داشته نمی‌شود؛ فقط زمان، نام بانک (اگر شناخته شد) و چند بله/نه.
 *
 * [time] زمان رویداد (میلی‌ثانیه)، [cold] فرایند برنامه برای همین پیامک از صفر شروع شد (برنامه بسته بود)، [senderMatched] فرستنده/متن
 * به بانکی خورد، [parsed] مبلغ خوانده شد، [reason] دلیل کوتاه فارسی (اختیاری).
 */
data class SmsReceiveLogEntry(
    val time: Long,
    val path: SmsReceivePath,
    val cold: Boolean,
    val senderMatched: Boolean,
    val parsed: Boolean,
    val result: SmsReceiveResult,
    val bank: String? = null,
    val reason: String? = null,
)

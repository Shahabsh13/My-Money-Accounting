package com.maymoney.app.domain.model

/** B233: نتیجهٔ یک رویداد دریافت پیامک (ستون «نتیجه» گزارش دریافت پیامک). */
enum class SmsReceiveResult {
    /** اعلان فرستاده شد. */
    NOTIFIED,
    /** همین پیامک را راه دیگری پیش‌تر پردازش کرده بود (اعلان دوباره نه). */
    DUPLICATE,
    /** عمداً بی اعلان (بانک دیگر، بی حساب، نادیده، اعلان‌ها خاموش…؛ دلیل در [SmsReceiveLogEntry.reason]). */
    IGNORED,
    /** کار کامل در مهلت گیرنده تمام نشد. */
    TIMEOUT,
    /** خطا. */
    ERROR,
}

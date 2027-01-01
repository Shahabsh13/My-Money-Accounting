package com.maymoney.app.domain.model

/** B233: راهی که پیامک بانکی از آن به برنامه رسید (ستون «مسیر» گزارش دریافت پیامک). */
enum class SmsReceivePath {
    /** گیرندهٔ `SMS_RECEIVED` (لحظهٔ رسیدن پیامک). */
    RECEIVER,
    /** خواندن ۱۵ دقیقه‌ای صندوق گوشی (B219). */
    PERIODIC_SCAN,
    /** خواندن صندوق هنگام باز شدن برنامه (B220). */
    APP_OPEN_SCAN,
    /** خواندن صندوق پس از روشن شدن گوشی (B220). */
    BOOT_SCAN,
}

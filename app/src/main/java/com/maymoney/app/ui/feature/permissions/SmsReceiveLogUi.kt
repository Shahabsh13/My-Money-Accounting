package com.maymoney.app.ui.feature.permissions

/**
 * B233: ردیف‌های آمادهٔ «گزارش دریافت پیامک» (زیر راهنمای پیامک کارت «پیامک‌ها»). [rows] تازه‌ترین اول؛ [open] بخش باز است.
 */
data class SmsReceiveLogUi(
    val title: String,
    val note: String,
    val empty: String,
    val rows: List<SmsReceiveLogRowUi> = emptyList(),
    val open: Boolean = false,
)

/** یک رویداد: زمان، برچسب نتیجه با [tone] (۱ خوب، ۰ خنثی، −۱ بد) و سطر جزئیات. */
data class SmsReceiveLogRowUi(
    val time: String,
    val result: String,
    val tone: Int,
    val detail: String,
)

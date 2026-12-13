package com.maymoney.app.domain.model

/**
 * پنجرهٔ جزئیات یک دوره («اطلاعات و شاخص‌های مالی دوره»).
 *
 * @property open نمای دورهٔ باز (پیش‌نمایش سال فعال و عملیات بستن)؛ در Native همان وضعیت کارت فهرست است (انتخاب موقت، ممیزی بند ۶).
 * @property income «مجموع درآمدها» یا «درآمد قطعی سال».
 * @property expense «مجموع هزینه‌ها» یا «هزینه قطعی سال».
 * @property net سود (زیان) خالص؛ علامت‌دار.
 * @property netLabel «سود خالص دوره»/«زیان خالص دوره» یا «سود قطعی انتقال‌یافته».
 * @property closedAtText «تاریخ بسته شدن» دورهٔ بسته (ارقام فارسی یا «—»)؛ null برای دورهٔ باز.
 * @property documentCount «N سند مالی» دورهٔ باز؛ null برای دورهٔ بسته.
 */
data class FiscalPeriodDetail(
    val title: String,
    val rangeText: String,
    val open: Boolean,
    val statusText: String,
    val income: Long,
    val expense: Long,
    val net: Long,
    val netLabel: String,
    val closedAtText: String?,
    val documentCount: Int?,
    val invalidAmount: Boolean,
)

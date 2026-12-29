package com.maymoney.app.domain.model

/**
 * زمینهٔ ساخت یک خروجی گزارش: [timestamp] `Date.now()` (شناسهٔ `exp-<timestamp>` و کلید `timestamp`)، [createdAt] متن `Zn()` (تاریخ و
 * ساعت شمسی دستگاه، مثلاً «۸ دی ۱۴۰۵، ۱۲:۵۰»)، [today] `Rt()` تهران `yyyy/MM/dd` (نام فایل و «تاریخ تهیه»)، [numberFormat]
 * `hesabno:numFormat || hesabno:number_format` (جداکنندهٔ `uk`).
 */
data class ExportStamp(
    val timestamp: Long,
    val createdAt: String,
    val today: String,
    val numberFormat: String?,
)

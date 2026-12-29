package com.maymoney.app.domain.model

/**
 * نتیجهٔ «ذخیره» یک قلم بایگانی: فایلی که باید ذخیره شود ([filename]، [mime]، [bytes]؛ null وقتی محتوایی نیست) و پیامی که پس از
 * ذخیرهٔ موفق (یا بی فایل، بی‌درنگ) نشان داده می‌شود.
 */
class ExportedFileSavePlan(
    val filename: String?,
    val mime: String?,
    val bytes: ByteArray?,
    val toast: String,
)

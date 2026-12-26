package com.maymoney.app.domain.model

/**
 * یک ردیف «تنظیمات صفحه اول»: [key] کلید ویجت، [label]/[desc] از `iN`؛ برای ردیف فعال [number] شمارهٔ ترتیب با ارقام فارسی و
 * [upEnabled]/[downEnabled] دکمه‌های «انتقال به بالا/پایین» (`disabled` در اولین/آخرین ردیف). ردیف غیرفعال [number] خالی دارد.
 */
data class HomeWidgetRow(
    val key: String,
    val label: String,
    val desc: String,
    val number: String = "",
    val upEnabled: Boolean = false,
    val downEnabled: Boolean = false,
)

package com.maymoney.app.domain.model

/**
 * وضعیت یک کلید در کارت «بررسی سلامت داده‌ها» (بند ۷، اسکریپت 078) روی دادهٔ Native: [present] اگر مقدار خامی در
 * `stored_values` هست یا جدول Native آن ردیف دارد (جدول خالی = نبودِ کلید)؛ [validJson] اگر مقدار خام JSON معتبر است
 * (ردیف‌های جدول همیشه معتبرند).
 */
data class DataHealthProbe(
    val key: String,
    val present: Boolean,
    val validJson: Boolean,
)

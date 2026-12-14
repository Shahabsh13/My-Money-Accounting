package com.maymoney.app.domain.model

/**
 * نتیجهٔ «بررسی سلامت داده‌ها» (078): [validCount] بخش‌های سالم، [issues] بخش‌های خراب، [resultText] متن وضعیت («N بخش
 * سالم است ✓»، «خطا در N بخش» یا «داده‌ای برای بررسی وجود ندارد») و [ok] (`data-health-state`).
 */
data class DataHealthReport(
    val validCount: Int,
    val issues: List<DataHealthIssue>,
    val resultText: String,
    val ok: Boolean,
)

package com.maymoney.app.domain.model

/**
 * یک سند در فهرست «تراکنش‌های «X»» صفحهٔ «ریز سرفصل»: [amount] سهم همین سند از ردیف X (همان سهمی که ردیف گزارش ساده
 * جمع زده)، [invalidAmount] یعنی مبلغ غیرعددی بود و ۰ شمرده شد (نشان ⚠ «مبلغ نامعتبر»، تصمیم ۷ بند ۹).
 */
data class ReportDrillDownRow(val source: ReportDocument, val amount: Long, val invalidAmount: Boolean)

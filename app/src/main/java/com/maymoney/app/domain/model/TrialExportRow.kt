package com.maymoney.app.domain.model

/**
 * ردیف تخت‌شدهٔ «ترازنامه آزمایشی» برای خروجی (`F` در `tq`): فقط برگ‌های درخت به ترتیب پیمایش عمقی، [name] با دو فاصله برای هر
 * سطح زیر ۱ (`"  ".repeat(level - 1)`)، [code] کد ردیف (null ⇒ «»)، گردش و ماندهٔ دو ستون.
 */
data class TrialExportRow(
    val code: String?,
    val name: String,
    val debitFlow: Long,
    val creditFlow: Long,
    val debitBalance: Long,
    val creditBalance: Long,
)

package com.maymoney.app.domain.model

/**
 * مقدارهای فرم «تعریف بودجه‌بندی جدید / ویرایش بودجه‌بندی» (`Dq`، فاز C، C-6): عنوان (`u`)، سرفصل (`f`؛ `ALL_EXPENSES` برای
 * کل هزینه‌ها، null/خالی یعنی انتخاب‌نشده)، نوع دوره (`g`: monthly/quarterly/yearly)، سال (`y`، همان متن ورودی)، ماه دو رقمی
 * (`k`)، ارقام لاتین سقف ([limitDigits]، از `_`)، آستانهٔ هشدار (`T`)، چرخشی (`I`) و توضیحات (`E`).
 */
data class BudgetFormDraft(
    val title: String,
    val category: String?,
    val period: String,
    val periodYear: String,
    val periodMonth: String,
    val limitDigits: String,
    val alertThresholdPercent: Long,
    val rollover: Boolean,
    val notes: String,
)

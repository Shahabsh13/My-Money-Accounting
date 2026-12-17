package com.maymoney.app.domain.model

/**
 * تفکیک یک طرف ([expenseSide]) در زبانهٔ «دسته‌بندی‌ها»: سرفصل‌های کل ([parentName] null) یا تفصیلی‌های یک سرفصل؛ [total] جمع
 * خالص سهم‌ها (سرفصل‌های کل: همان جمع ماه)، [rows] فقط سهم‌های مثبت به ترتیب نزولی (مثل `V9`؛ تصمیم ۷: سهم ≤ ۰ رسم نمی‌شود)
 * با درصد از جمع ماه (سرفصل‌های کل، `R`) یا از جمع ردیف‌ها (تفصیلی‌ها، `pe`)، و [invalidAmount] وقتی سند با مبلغ غیرعددی در
 * این طرف بود.
 */
data class ExpenseIncomeBreakdown(
    val expenseSide: Boolean,
    val parentName: String?,
    val total: Long,
    val rows: List<ExpenseIncomeCategory>,
    val invalidAmount: Boolean,
)

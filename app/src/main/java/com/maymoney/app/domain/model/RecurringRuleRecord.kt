package com.maymoney.app.domain.model

/**
 * قلم `hesabno:recurring_rules` همان‌طور که صفحهٔ «تراکنش‌های دوره‌ای» (`Aq`، بند ۳) آن را می‌خواند.
 *
 * @property key کلید React (`String(id)`).
 * @property amount مقدار عددی `amount` (عدد JSON یا رشتهٔ عددی)؛ null یعنی گم‌شده یا غیرعددی (`F0` آن را «۰» نشان می‌دهد).
 * @property nextDueDate `nextDueDate` رشته‌ای؛ null یعنی کلید نبود یا رشته نبود (`Ma(undefined)` سررسیدشده است).
 * @property dayOfMonthText `String(dayOfMonth)` وقتی truthy است، وگرنه null (« (روز N)» نمایش داده نمی‌شود).
 * @property totalExecutionsText `String(totalExecutions)`؛ رشتهٔ خالی وقتی گم‌شده (`te(undefined)`).
 * @property maxExecutionsText `String(maxExecutions)` وقتی truthy، وگرنه null («بار» به جای «از N»).
 */
data class RecurringRuleRecord(
    val position: Int,
    val key: String,
    val title: String?,
    val type: String?,
    val amount: Double?,
    val category: String?,
    val fromAccount: String?,
    val toAccount: String?,
    val frequency: String?,
    val dayOfMonthText: String?,
    val nextDueDate: String?,
    val totalExecutionsText: String,
    val maxExecutionsText: String?,
    val status: String?,
)

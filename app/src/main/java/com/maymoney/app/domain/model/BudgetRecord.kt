package com.maymoney.app.domain.model

/**
 * قلم `hesabno:budgets` همان‌طور که صفحهٔ «بودجه‌بندی هوشمند» (`Mq`) آن را می‌خواند (۵k).
 *
 * [periodYear] و [periodMonth] فقط وقتی پر می‌شوند که مقدار JSON **رشته** باشد: `Mq` آن‌ها را با `===` با رشته‌های
 * سال/ماه امروز (`"1405"`، `"09"`) مقایسه می‌کند، پس مقدار عددی (مثلاً `1405`) هرگز نمی‌خورد و null است.
 * [limitAmount] نبودِ مبلغ را null نگه می‌دارد (در JS `NaN` می‌شد؛ قواعد آن را صفر می‌گیرند).
 */
data class BudgetRecord(
    /** ترتیب در آرایهٔ اصلی JS. */
    val position: Int,
    val id: LegacyId?,
    val title: String?,
    val category: String?,
    val period: String?,
    val periodYear: String?,
    val periodMonth: String?,
    val limitAmount: Long?,
    /** `rollover` فقط وقتی true است که مقدار JSON بولی `true` باشد. */
    val rollover: Boolean,
)

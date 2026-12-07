package com.maymoney.app.domain.model

/**
 * یک طرف (هزینه یا درآمد) نمودار افقی سرفصل‌ها.
 *
 * @property periodTotal `periodExpense`/`periodIncome` هسته (جمع بالای فهرست)؛ null یعنی NaN.
 * @property items ردیف‌های اسکریپت 159 (حداکثر ۷)؛ خالی یعنی فهرست هسته ([fallback]) دیده می‌شود.
 * @property itemsTotal مخرج درصدهای 159 (`Math.max(0, total)`).
 */
data class CategoryBarsSide(
    val periodTotal: Long?,
    val items: List<CategoryBarItem>,
    val itemsTotal: Long,
    val fallback: List<CoreCategoryItem>,
)

package com.maymoney.app.domain.model

/**
 * سرفصل در خروجی `bg` هسته (`categories`): فقط وقتی ردیف‌های 159 خالی‌اند دیده می‌شود.
 * [percent] همان `Math.round(amount / total * 100)`؛ null یعنی NaN در JS.
 */
data class CoreCategoryItem(
    val name: String,
    val amount: Long,
    val percent: Long?,
)

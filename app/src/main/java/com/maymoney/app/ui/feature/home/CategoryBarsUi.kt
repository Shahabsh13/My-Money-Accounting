package com.maymoney.app.ui.feature.home

import com.maymoney.app.domain.model.CategoryPeriod

/** نمودار افقی سرفصل‌ها: بازه و زبانهٔ انتخاب‌شده، جمع، ردیف‌ها یا متن خالی. */
data class CategoryBarsUi(
    val period: CategoryPeriod,
    val expense: Boolean,
    val totalLabel: String,
    val totalText: String,
    val rows: List<CategoryBarRowUi>,
    /** null یعنی فهرست ردیف‌ها دیده می‌شود. */
    val emptyText: String?,
)

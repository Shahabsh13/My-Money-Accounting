package com.maymoney.app.ui.feature.home

import com.maymoney.app.domain.model.CategoryPeriod

/** نمودار دایره‌ای دسته‌ها: زبانه‌ها، جمع، متن مرکز، برش‌ها و برش انتخاب‌شده. */
data class CategoryDonutUi(
    val period: CategoryPeriod,
    val expense: Boolean,
    val totalText: String,
    val centerLabel: String,
    val centerAmount: String,
    val centerCount: String,
    val slices: List<DonutSliceUi>,
    val selected: Int?,
    /** null یعنی نمودار دیده می‌شود. */
    val emptyText: String?,
)

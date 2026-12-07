package com.maymoney.app.domain.model

/** دادهٔ نمودار دایره‌ای دسته‌ها برای یک بازه، هر دو طرف. */
data class CategoryDonut(
    val period: CategoryPeriod,
    val expense: DonutSide,
    val income: DonutSide,
)

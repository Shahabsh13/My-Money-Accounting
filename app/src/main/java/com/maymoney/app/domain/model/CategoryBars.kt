package com.maymoney.app.domain.model

/** دادهٔ نمودار افقی سرفصل‌ها برای یک بازه، هر دو طرف یک‌جا (تعویض زبانه بدون خواندن دوباره). */
data class CategoryBars(
    val period: CategoryPeriod,
    val expense: CategoryBarsSide,
    val income: CategoryBarsSide,
)

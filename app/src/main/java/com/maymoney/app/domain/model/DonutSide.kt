package com.maymoney.app.domain.model

/** یک طرف نمودار دایره‌ای: [total] جمع دورهٔ هسته (null یعنی NaN) و حداکثر ۷ برش بزرگ‌تر. */
data class DonutSide(
    val total: Long?,
    val slices: List<DonutSlice>,
)

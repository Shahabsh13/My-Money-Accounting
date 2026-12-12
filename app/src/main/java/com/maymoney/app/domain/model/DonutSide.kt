package com.maymoney.app.domain.model

/**
 * یک طرف نمودار دایره‌ای: [total] جمع دورهٔ هسته (null یعنی NaN، فقط WebView) و حداکثر ۷ برش بزرگ‌تر؛
 * [invalidAmountPositions] اسناد پرچم‌خورده با مبلغ غیرعددی که صفر شمرده شدند (تصمیم صاحب پروژه، سؤال ۴).
 */
data class DonutSide(
    val total: Long?,
    val slices: List<DonutSlice>,
    val invalidAmountPositions: List<Int> = emptyList(),
)

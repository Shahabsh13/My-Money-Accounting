package com.maymoney.app.domain.model

/** ردیف «مقایسه گردش» (109): [movement] = دریافت + هزینه، پهنای نوار کل و سهم دریافت/هزینه به درصد (یک رقم اعشار مثل `toFixed(1)`). */
data class FamilyProjectChartRow(
    val name: String,
    val movement: Long,
    val totalShare: Double,
    val incomeShare: Double,
    val expenseShare: Double,
)

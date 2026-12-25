package com.maymoney.app.domain.model

/** الگوی آماده و پرتکرار فرم `Eq` (`Cq`): نام تراشه، شکلک، نوع، سرفصل، دوره، روز ماه (اختیاری) و عنوان پیش‌فرض. */
data class RecurringTemplate(
    val name: String,
    val icon: String,
    val type: String,
    val category: String,
    val frequency: String,
    val dayOfMonth: Long?,
    val defaultTitle: String,
)

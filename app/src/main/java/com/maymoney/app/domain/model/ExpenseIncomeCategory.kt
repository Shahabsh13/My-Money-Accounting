package com.maymoney.app.domain.model

/**
 * یک سرفصل (یا تفصیلی) زبانهٔ «دسته‌بندی‌ها» (`ge.breakdown` در `V9`): نام، مبلغ خالص، تعداد سند/قلم، درصد از جمع (عدد اعشاری
 * مثل `percentNum`)، شمارهٔ رنگ (`Sx[index % 10]`) و تصویر سرفصل هم‌نام (لایهٔ 162) یا null.
 */
data class ExpenseIncomeCategory(
    val name: String,
    val amount: Long,
    val count: Int,
    val percent: Double,
    val colorIndex: Int,
    val picture: String?,
)

package com.maymoney.app.domain.model

/**
 * اعداد کارت بالای خانه (hero) به همان واحد ذخیره‌شده (پیش از ضریب نمایش ارز).
 *
 * معادل `monthlyIncome/monthlyExpense`، `todayIncome/todayExpense`، `_e` (جمع مانده‌ی بانک‌های فعال) و
 * `$e` (جمع مانده‌ی صندوق‌های فعال) در کامپوننت داشبورد WebView.
 */
data class HomeSummary(
    val monthIncome: Long,
    val monthExpense: Long,
    val todayIncome: Long,
    val todayExpense: Long,
    val bankBalance: Long,
    val cashBalance: Long,
)

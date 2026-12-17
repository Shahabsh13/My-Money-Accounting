package com.maymoney.app.domain.model

/** ماه «گزارش هزینه و درآمد» (`g`/`y` در `V9`): سال و ماه شمسی و تعداد روز واقعی آن (`rn`). */
data class ExpenseIncomeMonth(val year: Int, val month: Int, val days: Int) {
    /** پیشوند تاریخ اسناد این ماه (`K` در `V9`: `yyyy/MM`). */
    val key: String get() = "$year/${month.toString().padStart(2, '0')}"
}

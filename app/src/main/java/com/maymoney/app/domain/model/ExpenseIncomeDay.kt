package com.maymoney.app.domain.model

/** یک روز «تراکنش‌ها به تفکیک روز» (`groupedDaysList` در `V9`): تاریخ `yyyy/MM/dd`، جمع درآمد/هزینه، تعداد سند و ردیف‌ها. */
data class ExpenseIncomeDay(
    val date: String,
    val income: Long,
    val expense: Long,
    val documentCount: Int,
    val rows: List<ExpenseIncomeDayRow>,
) {
    val net: Long get() = income - expense
}

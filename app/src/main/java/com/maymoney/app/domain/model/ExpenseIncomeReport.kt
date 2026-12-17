package com.maymoney.app.domain.model

/**
 * «گزارش هزینه و درآمد» فقط-خواندنی (`V9`، بند 9-4) برای [month]: جمع‌های ماه انتخابی، ماه قبل و بعد، متوسط روزانه، ارتفاع
 * ستون‌های «نمودار مقایسه درآمد و هزینه ۳ ماهه» ([chartHeights]: درآمد/هزینهٔ ماه قبل، انتخابی و بعد، درصد)، روزها، تفکیک
 * دسته‌ها ([expense]/[income] و تفصیلی‌های هر سرفصل در [drills] با کلید `expense:نام`/`income:نام`) و منابع مالی.
 */
data class ExpenseIncomeReport(
    val month: ExpenseIncomeMonth,
    val previous: ExpenseIncomeMonth,
    val next: ExpenseIncomeMonth,
    val current: ExpenseIncomeTotals,
    val previousTotals: ExpenseIncomeTotals,
    val nextTotals: ExpenseIncomeTotals,
    val dailyAverageExpense: Long,
    val dailyAverageIncome: Long,
    val chartHeights: List<Int>,
    val days: List<ExpenseIncomeDay>,
    val expense: ExpenseIncomeBreakdown,
    val income: ExpenseIncomeBreakdown,
    val drills: Map<String, ExpenseIncomeBreakdown>,
    val banks: List<ExpenseIncomeSource>,
    val cash: List<ExpenseIncomeSource>,
)

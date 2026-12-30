package com.maymoney.app.ui.feature.home

/**
 * پنجرهٔ «هزینه‌ها و درآمدها» (`D9` در 067 + اسکریپت 152) که لمس «درآمد»/«هزینه» کارت hero بازش می‌کند: زبانهٔ [expense]
 * (هر بار باز شدن همان سمت لمس‌شده)، بازهٔ [today] (`hesabno:dashboardPeriod`، مشترک با کارت hero)، برچسب‌های
 * «امروز ([todayLabel])»/«ماهانه ([monthName])»، شمار هر زبانه، جمع زبانه، ردیف‌ها و «خالص امروز/ماه (درآمد − هزینه):».
 */
data class HomeBreakdownUi(
    val expense: Boolean,
    val today: Boolean,
    val light: Boolean,
    val todayLabel: String,
    val monthName: String,
    val expenseCount: String,
    val incomeCount: String,
    val totalText: String,
    val countText: String,
    val rows: List<HomeBreakdownRowUi>,
    val netText: String,
    val netNegative: Boolean,
)

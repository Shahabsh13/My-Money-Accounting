package com.maymoney.app.domain.model

/** فهرست‌های امروز خانه به همان ترتیب DOM در WebView (ردیف‌های پنهانِ 208 هم در [expenses] هستند). */
data class TodayTransactions(
    val expenses: List<TodayTransaction>,
    val incomes: List<TodayTransaction>,
)

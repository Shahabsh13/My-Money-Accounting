package com.maymoney.app.domain.model

/** سهم یک سرفصل در «مقایسه کلی/جزیی» (`R` در `U9`): مبلغ خالص، درصد گرد‌شده از جمع و شمارهٔ رنگ (`uN[index % 10]`). */
data class FinancialSummaryShare(val name: String, val amount: Long, val percent: Long, val colorIndex: Int)

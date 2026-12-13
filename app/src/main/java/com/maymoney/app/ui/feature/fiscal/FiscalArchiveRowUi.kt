package com.maymoney.app.ui.feature.fiscal

/**
 * یک سند بایگانی‌شدهٔ «تراکنش‌های دوره مالی …»: [metaParts] «سند #N»، حساب و تاریخ (جداشده با «·»)، [amountText] «+…»/«-…»
 * با علامت نوع (درآمد «+» زمردی، بقیه «-» سرخ)؛ مبلغ منفی علامت‌دار (اصلاح ۱).
 */
data class FiscalArchiveRowUi(
    val title: String,
    val metaParts: List<String>,
    val income: Boolean,
    val amountText: String,
    val invalidAmount: Boolean,
)

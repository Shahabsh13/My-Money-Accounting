package com.maymoney.app.ui.feature.fiscal

import com.maymoney.app.domain.model.FiscalPeriodDetail

/**
 * پنجرهٔ جزئیات دوره با متن‌های آمادهٔ مبلغ: [incomeText] «+…»، [expenseText] «-…»، [netText] (دورهٔ باز: «+…» یا مبلغ
 * علامت‌دار زیان؛ دورهٔ بسته: «+» روی مقدار ذخیره‌شده، اصلاح ۱)، [netPositive] رنگ زمردی/سرخ مبلغ خالص، [documentText]
 * «N سند مالی» دورهٔ باز، [archiveYearText] عنوان سال در زیرنویس «آرشیو تراکنش‌های …».
 */
data class FiscalDetailUi(
    val detail: FiscalPeriodDetail,
    val incomeLabel: String,
    val expenseLabel: String,
    val incomeText: String,
    val expenseText: String,
    val netText: String,
    val netPositive: Boolean,
    val documentText: String?,
    val archiveYearText: String,
)

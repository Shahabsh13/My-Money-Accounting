package com.maymoney.app.domain.model

/** یک ستون نمودار روزانه/ماهانه (`daysList` در `rq`): کلید تاریخ، شمارهٔ روز/ماه، برچسب و مبلغ. */
data class ReportDayAmount(val dateKey: String, val dayNumber: Int, val label: String, val amount: Long)

package com.maymoney.app.domain.model

/** شبکهٔ ماه نمایش‌داده‌شدهٔ `ul`: خانه‌های خالی پیش از روز اول (شنبه = ستون اول) و روزها. */
data class ReportRangeGrid(val year: Int, val month: Int, val monthName: String, val leadingBlanks: Int, val days: List<ReportRangeDay>)

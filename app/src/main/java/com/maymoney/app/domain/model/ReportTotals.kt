package com.maymoney.app.domain.model

/** جمع درآمد/هزینهٔ یک بازه با `Cs` هسته (تابع `Ee` در `rq`) و تعداد اسناد بازه. */
data class ReportTotals(val income: Long, val expense: Long, val count: Int)

package com.maymoney.app.ui.feature.home

/** یک بخش «هزینه‌های امروز»/«درآمدهای امروز». */
data class TodaySectionUi(
    /** «۳ سند» یا null (بدون نشان). */
    val badge: String?,
    /** ردیف‌های دیدنی به ترتیب. */
    val rows: List<TodayRowUi>,
    /** حالت خالی: null یعنی فهرست، وگرنه نوع جعبهٔ پیام. */
    val empty: TodayEmpty?,
)

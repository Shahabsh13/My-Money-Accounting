package com.maymoney.app.domain.model

/** گزینه‌های برگهٔ «انتخاب بازه زمانی گزارش» (`$9` در 067) به همان ترتیب. */
enum class FinancialSummaryPeriodKind(val raw: String, val label: String) {
    TODAY("today", "امروز"),
    YESTERDAY("yesterday", "دیروز"),
    THIS_WEEK("this_week", "این هفته"),
    LAST_WEEK("last_week", "هفته قبل"),
    THIS_MONTH("this_month", "این ماه"),
    LAST_MONTH("last_month", "ماه قبل"),
    THIS_YEAR("this_year", "امسال"),
    LAST_YEAR("last_year", "سال قبل"),
    CUSTOM("custom", "بازه دلخواه"),
}

package com.maymoney.app.domain.model

/** گزینهٔ تاریخ گزارش‌های پیشرفته (`f`/`y`/`T`/`Q` در `tU`/`sU`/`tq`/`mS`). */
enum class AdvancedPeriodKind(val raw: String) {
    ALL("all"),
    TODAY("today"),
    WEEK("week"),
    MONTH("month"),
    QUARTER("quarter"),
    YEAR("year"),
    CUSTOM("custom");

    companion object {
        /** مقدار خام یا null برای مقدار ناشناخته (که WebView «همه» حساب می‌کند). */
        fun fromRaw(raw: String?): AdvancedPeriodKind? = entries.firstOrNull { it.raw == raw }
    }
}

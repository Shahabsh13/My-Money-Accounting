package com.maymoney.app.domain.model

/** نمای تفکیک «پولم کجا خرج شده؟»: فهرست یا نمودار دایره‌ای (کلید `hesabno:simpleReports_breakdownView`). */
enum class ReportBreakdownView(val raw: String) {
    LIST("list"),
    CHART("chart");

    companion object {
        /** مقدار خام ذخیره‌شده یا null اگر `list`/`chart` نیست. */
        fun fromRaw(raw: String?): ReportBreakdownView? = entries.firstOrNull { it.raw == raw }
    }
}

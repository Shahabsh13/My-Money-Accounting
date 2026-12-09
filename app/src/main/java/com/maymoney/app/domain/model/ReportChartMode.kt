package com.maymoney.app.domain.model

/** حالت نمودار گزارش ساده: «مقایسه» یا «روزانه/ماهانه» (کلید `hesabno:simpleReports_chartMode`). */
enum class ReportChartMode(val raw: String) {
    COMPARE("compare"),
    DAILY("daily");

    companion object {
        /** مقدار خام ذخیره‌شده یا null اگر `daily`/`compare` نیست. */
        fun fromRaw(raw: String?): ReportChartMode? = entries.firstOrNull { it.raw == raw }
    }
}

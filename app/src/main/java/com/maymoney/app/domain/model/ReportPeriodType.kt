package com.maymoney.app.domain.model

/** نوع دورهٔ گزارش سادهٔ «گزارش‌ها» (کلید `hesabno:simpleReports_periodType`، متغیر `j` در `rq`). */
enum class ReportPeriodType(val raw: String) {
    MONTHLY("monthly"),
    WEEKLY("weekly"),
    YEARLY("yearly"),
    DAILY("daily"),
    CUSTOM("custom");

    companion object {
        /** مقدار خام ذخیره‌شده یا null اگر یکی از پنج مقدار مجاز نیست. */
        fun fromRaw(raw: String?): ReportPeriodType? = entries.firstOrNull { it.raw == raw }
    }
}

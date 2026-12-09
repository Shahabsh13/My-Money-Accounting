package com.maymoney.app.domain.model

/** زبانهٔ «هزینه»/«درآمد» گزارش ساده (کلید `hesabno:simpleReports_activeTab`، متغیر `c` در `rq`). */
enum class ReportSide(val raw: String) {
    EXPENSE("expense"),
    INCOME("income");

    companion object {
        /** مقدار خام ذخیره‌شده یا null اگر `expense`/`income` نیست. */
        fun fromRaw(raw: String?): ReportSide? = entries.firstOrNull { it.raw == raw }
    }
}

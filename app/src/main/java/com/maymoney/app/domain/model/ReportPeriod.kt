package com.maymoney.app.domain.model

/**
 * دورهٔ محاسبه‌شدهٔ گزارش ساده (`useMemo` دوره در `rq`): بازهٔ جاری و برچسب آن، دورهٔ قبل/دو دوره قبل/بعد با نامشان
 * (برای «بازهٔ دلخواه» null و نام خالی).
 */
data class ReportPeriod(
    val range: ReportDateRange,
    val label: String,
    val previous: ReportDateRange?,
    val previousName: String,
    val twoAgo: ReportDateRange?,
    val twoAgoName: String,
    val next: ReportDateRange?,
    val nextName: String,
)

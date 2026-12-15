package com.maymoney.app.domain.model

/**
 * صفحهٔ فقط-خواندنی «ریز سرفصل» (`sq` در `067-inline.js`) برای ردیف [name] از طرف [settings].side: دورهٔ خود صفحه، جمع
 * دورهٔ جاری/قبل/بعد (فقط سهم همین ردیف)، اختلاف، اسناد مرتب با `Qr` نزولی، ستون‌های نمودار روزانه/ماهانه و میانگین
 * (`round(جمع ستون‌ها / تعداد ستون‌های مثبت)`).
 *
 * @property caption «هزینه|درآمد» + برچسب دورهٔ **جاری** (B13: WebView پس از تغییر دوره همان برچسب اول را نشان می‌دهد).
 * @property invalidAmountCount تعداد اسناد با مبلغ غیرعددی در فهرست (۰ در جمع‌ها).
 */
data class ReportDrillDown(
    val name: String,
    val settings: SimpleReportSettings,
    val period: ReportPeriod,
    val caption: String,
    val value: Long,
    val previousValue: Long,
    val nextValue: Long,
    val difference: Long,
    val rows: List<ReportDrillDownRow>,
    val days: List<ReportDayAmount>,
    val maxDayAmount: Long,
    val averageDaily: Long,
    val invalidAmountCount: Int,
)

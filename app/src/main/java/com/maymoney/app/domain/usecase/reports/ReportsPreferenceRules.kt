package com.maymoney.app.domain.usecase.reports

import com.maymoney.app.domain.model.SimpleReportSettings

/**
 * ترجیح‌های به‌یادماندهٔ «گزارش‌ها» (فاز C، برش C-8b3) با همان کلیدها و شکل مقدار WebView (`067-inline.js`):
 * - `hesabno:reports_dateFilter`: `aq` هنگام باز شدن صفحه (هر دو حالت) مقدار خوانده‌شده را اگر یکی از `all`/`1405`/`month`/`quarter`
 *   باشد نگه می‌دارد وگرنه `1405`، و با `useEffect([p])` همان را می‌نویسد (دکمه‌ای برای عوض کردنش نیست؛ اثری بر نمایش ندارد)؛
 * - `hesabno:simpleReports_*`: `useEffect` ذخیرهٔ `rq` (فقط وقتی گزارش ساده سوار است) هشت مقدار را با `String(...)` و
 *   `JSON.stringify(customRange)` می‌نویسد ([simpleValues]؛ ترتیب همان `useEffect`).
 * - `hesabno:reportsMode` فقط با لمس «ساده»/«پیشرفته» (حتی دکمهٔ فعال) نوشته می‌شود ([ReportsModeRules.KEY_REPORTS_MODE]).
 * خالص؛ نوشتن فقط در `stored_values` پایگاه پیش‌نمایش با مخزن نوشتنی.
 */
object ReportsPreferenceRules {
    const val KEY_DATE_FILTER = "hesabno:reports_dateFilter"
    const val DEFAULT_DATE_FILTER = "1405"
    val DATE_FILTERS = listOf("all", "1405", "month", "quarter")

    /** مقدار `p` در `aq`: مقدار معتبر خوانده‌شده یا `1405`. */
    fun dateFilter(raw: String?): String = if (raw != null && raw in DATE_FILTERS) raw else DEFAULT_DATE_FILTER

    /** کلید ← مقدار خام `useEffect` ذخیرهٔ `rq`؛ [customRangeJson] همان `JSON.stringify(C)`. */
    fun simpleValues(s: SimpleReportSettings, customRangeJson: String): LinkedHashMap<String, String> = linkedMapOf(
        ReportPeriodRules.KEY_PERIOD_TYPE to s.periodType.raw,
        ReportPeriodRules.KEY_YEAR to s.year.toString(),
        ReportPeriodRules.KEY_MONTH to s.month.toString(),
        ReportPeriodRules.KEY_CURRENT_DATE to s.currentDate,
        ReportPeriodRules.KEY_CUSTOM_RANGE to customRangeJson,
        ReportPeriodRules.KEY_ACTIVE_TAB to s.side.raw,
        ReportPeriodRules.KEY_CHART_MODE to s.chartMode.raw,
        ReportPeriodRules.KEY_BREAKDOWN_VIEW to s.breakdownView.raw,
    )
}

package com.maymoney.app.domain.usecase.reports

import com.maymoney.app.domain.model.ReportBreakdownView
import com.maymoney.app.domain.model.ReportChartMode
import com.maymoney.app.domain.model.ReportDateRange
import com.maymoney.app.domain.model.ReportPeriod
import com.maymoney.app.domain.model.ReportPeriodType
import com.maymoney.app.domain.model.ReportSide
import com.maymoney.app.domain.model.SimpleReportSettings

/**
 * انتخاب دورهٔ گزارش ساده (`rq` در `067-inline.js`): وضعیت اولیه از کلیدهای `hesabno:simpleReports_*` با همان
 * اعتبارسنجی، دورهٔ جاری/قبل/دو قبل/بعد و برچسب‌ها، و جابه‌جایی «دوره قبل»/«دوره بعد». خالص؛ نوشتن هر تغییر (مثل `__safeSet`
 * WebView) از فاز C (C-8b3) با [ReportsPreferenceRules] و `EditReportsPreferencesUseCase` فقط در `stored_values` پیش‌نمایش است.
 */
object ReportPeriodRules {
    const val KEY_PERIOD_TYPE = "hesabno:simpleReports_periodType"
    const val KEY_YEAR = "hesabno:simpleReports_year"
    const val KEY_MONTH = "hesabno:simpleReports_month"
    const val KEY_CURRENT_DATE = "hesabno:simpleReports_currentDateStr"
    const val KEY_CUSTOM_RANGE = "hesabno:simpleReports_customRange"
    const val KEY_ACTIVE_TAB = "hesabno:simpleReports_activeTab"
    const val KEY_CHART_MODE = "hesabno:simpleReports_chartMode"
    const val KEY_BREAKDOWN_VIEW = "hesabno:simpleReports_breakdownView"

    /** همهٔ کلیدهایی که وضعیت اولیه از آن‌ها خوانده می‌شود. */
    val KEYS = listOf(
        KEY_PERIOD_TYPE, KEY_YEAR, KEY_MONTH, KEY_CURRENT_DATE, KEY_CUSTOM_RANGE, KEY_ACTIVE_TAB, KEY_CHART_MODE, KEY_BREAKDOWN_VIEW,
    )

    /**
     * وضعیت اولیهٔ `rq`؛ [today] همان `Rt()` (تاریخ تهران `yyyy/MM/dd`) و [stored] مقدار خام هر کلید.
     * اثر `useEffect` اول هم اعمال می‌شود: دورهٔ «روزانه» با نمودار «روزانه» به «مقایسه» برمی‌گردد.
     */
    fun initial(today: String, stored: (String) -> String?): SimpleReportSettings {
        val parts = today.split('/')
        val todayYear = ReportCalendar.parseInt(parts.getOrNull(0))?.takeIf { it != 0 } ?: 1405
        val todayMonth = ReportCalendar.parseInt(parts.getOrNull(1))?.takeIf { it != 0 } ?: 6
        val side = ReportSide.fromRaw(stored(KEY_ACTIVE_TAB)) ?: ReportSide.EXPENSE
        var chart = ReportChartMode.fromRaw(stored(KEY_CHART_MODE)) ?: ReportChartMode.COMPARE
        val view = ReportBreakdownView.fromRaw(stored(KEY_BREAKDOWN_VIEW)) ?: ReportBreakdownView.LIST
        val rawType = stored(KEY_PERIOD_TYPE)
        val type = (if (!rawType.isNullOrEmpty()) ReportPeriodType.fromRaw(rawType) else null) ?: ReportPeriodType.MONTHLY
        val year = stored(KEY_YEAR)?.takeIf { it.isNotEmpty() }?.let(ReportCalendar::parseInt)?.takeIf { it > 1300 && it < 1500 } ?: todayYear
        val month = stored(KEY_MONTH)?.takeIf { it.isNotEmpty() }?.let(ReportCalendar::parseInt)?.takeIf { it in 1..12 } ?: todayMonth
        val current = stored(KEY_CURRENT_DATE)?.takeIf { it.contains('/') } ?: today
        val custom = parseCustomRange(stored(KEY_CUSTOM_RANGE))
            ?: ReportDateRange("$todayYear/${todayMonth.toString().padStart(2, '0')}/01", today)
        if (type == ReportPeriodType.DAILY && chart == ReportChartMode.DAILY) chart = ReportChartMode.COMPARE
        return SimpleReportSettings(type, year, month, current, custom, side, chart, view)
    }

    private val startPattern = Regex("\"start\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"")
    private val endPattern = Regex("\"end\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"")

    /** `JSON.parse` کلید بازهٔ دلخواه با `start` و `end` ناخالی (فقط مقدار رشته‌ای پذیرفته می‌شود). */
    fun parseCustomRange(raw: String?): ReportDateRange? {
        if (raw.isNullOrEmpty()) return null
        val text = raw.trim()
        if (!text.startsWith("{") || !text.endsWith("}")) return null
        val start = startPattern.find(text)?.groupValues?.get(1)?.let(::unescape) ?: return null
        val end = endPattern.find(text)?.groupValues?.get(1)?.let(::unescape) ?: return null
        if (start.isEmpty() || end.isEmpty()) return null
        return ReportDateRange(start, end)
    }

    private fun unescape(value: String): String {
        if (!value.contains('\\')) return value
        val out = StringBuilder()
        var i = 0
        while (i < value.length) {
            val c = value[i]
            if (c == '\\' && i + 1 < value.length) {
                val n = value[i + 1]
                when (n) {
                    'u' -> if (i + 5 < value.length) {
                        out.append(value.substring(i + 2, i + 6).toInt(16).toChar()); i += 6; continue
                    }
                    'n' -> { out.append('\n'); i += 2; continue }
                    't' -> { out.append('\t'); i += 2; continue }
                    else -> { out.append(n); i += 2; continue }
                }
            }
            out.append(c)
            i++
        }
        return out.toString()
    }

    private fun pad2(value: Int): String = value.toString().padStart(2, '0')

    private fun monthLabel(month: Int): String = ReportCalendar.monthName(month).ifEmpty { "ماه $month" }

    private fun monthRange(year: Int, month: Int) =
        ReportDateRange("$year/${pad2(month)}/01", "$year/${pad2(month)}/${pad2(ReportCalendar.daysInMonth(year, month))}")

    private fun yearEnd(year: Int) = "$year/12/${if (ReportCalendar.daysInMonth(year, 12) == 30) "30" else "29"}"

    private fun shortDay(date: String): String {
        val p = date.split('/')
        return "${ReportCalendar.fa(ReportCalendar.parseInt(p.getOrNull(1))?.toString() ?: "NaN")}/" +
            ReportCalendar.fa(ReportCalendar.parseInt(p.getOrNull(2))?.toString() ?: "NaN")
    }

    private fun dayName(date: String): String {
        val p = date.split('/')
        return "${ReportCalendar.fa(ReportCalendar.parseInt(p.getOrNull(2))?.toString() ?: "NaN")} " +
            ReportCalendar.monthName(ReportCalendar.parseInt(p.getOrNull(1)))
    }

    /** دورهٔ جاری و همسایه‌ها برای [s]؛ [today] برای `ns` روی ورودی خالی. */
    fun period(s: SimpleReportSettings, today: String): ReportPeriod {
        val u = s.year
        val v = s.month
        when (s.periodType) {
            ReportPeriodType.MONTHLY -> {
                var py = u; var pm = v - 1
                if (pm < 1) { pm = 12; py -= 1 }
                var ty = py; var tm = pm - 1
                if (tm < 1) { tm = 12; ty -= 1 }
                var ny = u; var nm = v + 1
                if (nm > 12) { nm = 1; ny += 1 }
                return ReportPeriod(
                    range = monthRange(u, v),
                    label = "${monthLabel(v)} ${ReportCalendar.fa(u)}",
                    previous = monthRange(py, pm), previousName = monthLabel(pm),
                    twoAgo = monthRange(ty, tm), twoAgoName = monthLabel(tm),
                    next = monthRange(ny, nm), nextName = monthLabel(nm),
                )
            }
            ReportPeriodType.WEEKLY -> {
                val se = ReportCalendar.latin(s.currentDate).replace('-', '/')
                val p = se.split('/')
                val y = ReportCalendar.parseInt(p.getOrNull(0))?.takeIf { it != 0 } ?: 1405
                val m = ReportCalendar.parseInt(p.getOrNull(1))?.takeIf { it != 0 } ?: 1
                val d = ReportCalendar.parseInt(p.getOrNull(2))?.takeIf { it != 0 } ?: 1
                val index = ReportCalendar.weekdayIndex(y, m, d)
                val start = ReportCalendar.shift(se, -index, today)
                fun week(from: String): Pair<ReportDateRange, String> {
                    val to = ReportCalendar.shift(from, 6, today)
                    return ReportDateRange(from, to) to "${shortDay(from)} تا ${shortDay(to)}"
                }
                val current = week(start)
                val previous = week(ReportCalendar.shift(start, -7, today))
                val twoAgo = week(ReportCalendar.shift(start, -14, today))
                val next = week(ReportCalendar.shift(start, 7, today))
                return ReportPeriod(current.first, current.second, previous.first, previous.second, twoAgo.first, twoAgo.second, next.first, next.second)
            }
            ReportPeriodType.YEARLY -> {
                fun year(y: Int) = ReportDateRange("$y/01/01", yearEnd(y))
                return ReportPeriod(
                    range = year(u), label = "سال ${ReportCalendar.fa(u)}",
                    previous = year(u - 1), previousName = "سال ${ReportCalendar.fa(u - 1)}",
                    twoAgo = year(u - 2), twoAgoName = "سال ${ReportCalendar.fa(u - 2)}",
                    next = year(u + 1), nextName = "سال ${ReportCalendar.fa(u + 1)}",
                )
            }
            ReportPeriodType.DAILY -> {
                val se = ReportCalendar.latin(s.currentDate).replace('-', '/')
                val p = se.split('/')
                val y = ReportCalendar.parseInt(p.getOrNull(0))?.takeIf { it != 0 } ?: 1405
                val m = ReportCalendar.parseInt(p.getOrNull(1))?.takeIf { it != 0 } ?: 1
                val d = ReportCalendar.parseInt(p.getOrNull(2))?.takeIf { it != 0 } ?: 1
                val label = "${ReportCalendar.fa(d)} ${ReportCalendar.monthName(m)} ${ReportCalendar.fa(y)}"
                val prev = ReportCalendar.shift(se, -1, today)
                val two = ReportCalendar.shift(se, -2, today)
                val next = ReportCalendar.shift(se, 1, today)
                return ReportPeriod(
                    range = ReportDateRange(se, se), label = label,
                    previous = ReportDateRange(prev, prev), previousName = dayName(prev),
                    twoAgo = ReportDateRange(two, two), twoAgoName = dayName(two),
                    next = ReportDateRange(next, next), nextName = dayName(next),
                )
            }
            ReportPeriodType.CUSTOM -> {
                val a = s.custom.start.split('/').drop(1).joinToString("/")
                val b = s.custom.end.split('/').drop(1).joinToString("/")
                return ReportPeriod(
                    range = s.custom,
                    label = "${ReportCalendar.fa(a)} تا ${ReportCalendar.fa(b)}",
                    previous = null, previousName = "", twoAgo = null, twoAgoName = "", next = null, nextName = "",
                )
            }
        }
    }

    /** «دوره قبل» (`H`): ماه/هفته/سال/روز قبل؛ بازهٔ دلخواه بی‌تغییر. */
    fun previous(s: SimpleReportSettings, today: String): SimpleReportSettings = when (s.periodType) {
        ReportPeriodType.MONTHLY -> if (s.month == 1) s.copy(month = 12, year = s.year - 1) else s.copy(month = s.month - 1)
        ReportPeriodType.WEEKLY -> s.copy(currentDate = ReportCalendar.shift(s.currentDate, -7, today))
        ReportPeriodType.YEARLY -> s.copy(year = s.year - 1)
        ReportPeriodType.DAILY -> s.copy(currentDate = ReportCalendar.shift(s.currentDate, -1, today))
        ReportPeriodType.CUSTOM -> s
    }

    /** «دوره بعد» (`ke`). */
    fun next(s: SimpleReportSettings, today: String): SimpleReportSettings = when (s.periodType) {
        ReportPeriodType.MONTHLY -> if (s.month == 12) s.copy(month = 1, year = s.year + 1) else s.copy(month = s.month + 1)
        ReportPeriodType.WEEKLY -> s.copy(currentDate = ReportCalendar.shift(s.currentDate, 7, today))
        ReportPeriodType.YEARLY -> s.copy(year = s.year + 1)
        ReportPeriodType.DAILY -> s.copy(currentDate = ReportCalendar.shift(s.currentDate, 1, today))
        ReportPeriodType.CUSTOM -> s
    }

    /**
     * انتخاب نوع دوره از برگهٔ «چطور هزینه و درآمد رو نمایش بدیم؟»: «روزانه» نمودار را «مقایسه» می‌کند (و اثر
     * `useEffect` همین را برای هر مسیر دیگری تضمین می‌کند). «بازه زمانی دلخواه» با [custom] تأییدشده.
     */
    fun selectType(s: SimpleReportSettings, type: ReportPeriodType, custom: ReportDateRange? = null): SimpleReportSettings {
        val chart = if (type == ReportPeriodType.DAILY) ReportChartMode.COMPARE else s.chartMode
        return s.copy(periodType = type, chartMode = chart, custom = custom ?: s.custom)
    }

    /** دکمهٔ «روزانه/ماهانه» نمودار در دورهٔ «روزانه» غیرفعال است. */
    fun selectChartMode(s: SimpleReportSettings, mode: ReportChartMode): SimpleReportSettings =
        if (mode == ReportChartMode.DAILY && s.periodType == ReportPeriodType.DAILY) s else s.copy(chartMode = mode)

    /** واژهٔ «اختلاف با …» (`Oe`). */
    fun previousWord(type: ReportPeriodType): String = when (type) {
        ReportPeriodType.MONTHLY -> "ماه قبل"
        ReportPeriodType.WEEKLY -> "هفته قبل"
        ReportPeriodType.YEARLY -> "سال قبل"
        ReportPeriodType.DAILY -> "روز قبل"
        ReportPeriodType.CUSTOM -> "دوره قبل"
    }
}

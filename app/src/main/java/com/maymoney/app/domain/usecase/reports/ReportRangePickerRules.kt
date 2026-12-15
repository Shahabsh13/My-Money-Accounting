package com.maymoney.app.domain.usecase.reports

import com.maymoney.app.domain.model.ReportDateRange
import com.maymoney.app.domain.model.ReportRangeDay
import com.maymoney.app.domain.model.ReportRangeDayKind
import com.maymoney.app.domain.model.ReportRangeGrid
import com.maymoney.app.domain.model.ReportRangePickerState
import com.maymoney.app.domain.model.ReportRangeStep

/**
 * انتخابگر «بازه زمانی دلخواه» (`ul` در `067-inline.js`)، خط‌به‌خط:
 * - باز شدن: شروع/پایان از بازهٔ جاری (اگر «/» ندارد امروز)، مرحلهٔ ۱، ماه تقویم = ماه شروع (سال ۱۳۰۰..۱۵۰۰ و ماه ۱..۱۲).
 * - روز در مرحلهٔ ۱: شروع = آن روز، اگر بعد از پایان است پایان هم همان، رفتن به مرحلهٔ ۲.
 * - روز در مرحلهٔ ۲: **بی‌درنگ تأیید و بسته** می‌شود؛ روز پیش از شروع ⇒ جابه‌جا (روز تا شروع).
 * - برگه‌های «از تاریخ/تا تاریخ» مرحله و ماه تقویم را عوض می‌کنند؛ «ماه قبل/بعد» فقط تقویم را.
 * - میانبرها (امروز / از اول ماه جاری / از اول امسال) فقط شروع/پایان را می‌گذارند (بی‌تأیید و بی‌تغییر ماه تقویم).
 * - «تأیید و اعمال بازه»: اگر شروع > پایان، جابه‌جا. «انصراف»/بیرون: بی‌تغییر.
 * - `maxDate` در WebView محاسبه و نادیده گرفته می‌شود؛ روزهای آینده هم انتخاب‌پذیرند (رفتار حفظ می‌شود).
 */
object ReportRangePickerRules {
    const val TITLE_START = "مرحله ۱ از ۲: انتخاب «از تاریخ»"
    const val TITLE_END = "مرحله ۲ از ۲: انتخاب «تا تاریخ»"
    const val HINT_START = "روز آغازین بازه را لمس کنید تا وارد تاریخ پایان شوید"
    const val HINT_END = "روز پایانی بازه را مشخص نمایید"

    /** ماه پیش‌فرض تقویم پیش از اولین باز شدن (`useState(1405)`/`useState(6)`). */
    const val DEFAULT_VIEW_YEAR = 1405
    const val DEFAULT_VIEW_MONTH = 6

    private fun latin(value: String) = ReportCalendar.latin(value)

    private fun view(state: ReportRangePickerState, date: String): ReportRangePickerState {
        if (!date.contains('/')) return state
        val p = latin(date).split('/')
        if (p.size < 2) return state
        var s = state
        val y = ReportCalendar.parseInt(p[0])
        val m = ReportCalendar.parseInt(p[1])
        if (y != null && y > 1300 && y < 1500) s = s.copy(viewYear = y)
        if (m != null && m in 1..12) s = s.copy(viewMonth = m)
        return s
    }

    /** باز شدن با بازهٔ [start]..[end]؛ [previous] ماه تقویم از باز شدن قبلی (state مؤلفه می‌ماند). */
    fun open(start: String?, end: String?, today: String, previous: ReportRangePickerState? = null): ReportRangePickerState {
        val s = if (start != null && start.contains('/')) start else today
        val e = if (end != null && end.contains('/')) end else today
        val base = ReportRangePickerState(
            ReportRangeStep.START, s, e, previous?.viewYear ?: DEFAULT_VIEW_YEAR, previous?.viewMonth ?: DEFAULT_VIEW_MONTH,
        )
        val p = latin(s).split('/')
        if (p.size < 2) return base
        return view(base, s)
    }

    /** لمس برگهٔ «۱. از تاریخ» یا «۲. تا تاریخ». */
    fun selectStep(state: ReportRangePickerState, step: ReportRangeStep): ReportRangePickerState =
        view(state.copy(step = step), if (step == ReportRangeStep.START) state.start else state.end)

    fun previousMonth(state: ReportRangePickerState): ReportRangePickerState =
        if (state.viewMonth == 1) state.copy(viewYear = state.viewYear - 1, viewMonth = 12) else state.copy(viewMonth = state.viewMonth - 1)

    fun nextMonth(state: ReportRangePickerState): ReportRangePickerState =
        if (state.viewMonth == 12) state.copy(viewYear = state.viewYear + 1, viewMonth = 1) else state.copy(viewMonth = state.viewMonth + 1)

    private fun key(year: Int, month: Int, day: Int) = "$year/${month.toString().padStart(2, '0')}/${day.toString().padStart(2, '0')}"

    /** لمس روز [day] ماه نمایش‌داده‌شده: وضعیت تازه و، در مرحلهٔ ۲، بازهٔ تأییدشده (انتخابگر بسته می‌شود). */
    fun tapDay(state: ReportRangePickerState, day: Int): Pair<ReportRangePickerState, ReportDateRange?> {
        val k = key(state.viewYear, state.viewMonth, day)
        val start = latin(state.start)
        val end = latin(state.end)
        return if (state.step == ReportRangeStep.START) {
            val next = state.copy(start = k, end = if (end.isNotEmpty() && k > end) k else state.end, step = ReportRangeStep.END)
            next to null
        } else if (k < start) {
            state.copy(start = k, end = start) to ReportDateRange(k, start)
        } else {
            state.copy(end = k) to ReportDateRange(state.start, k)
        }
    }

    /** میانبر «امروز». */
    fun chipToday(state: ReportRangePickerState, today: String) = state.copy(start = today, end = today)

    /** میانبر «از اول ماه جاری». */
    fun chipMonthStart(state: ReportRangePickerState, today: String): ReportRangePickerState {
        val p = latin(today).split('/')
        return state.copy(start = "${p.getOrElse(0) { "undefined" }}/${p.getOrElse(1) { "undefined" }}/01", end = today)
    }

    /** میانبر «از اول امسال». */
    fun chipYearStart(state: ReportRangePickerState, today: String): ReportRangePickerState {
        val p = latin(today).split('/')
        return state.copy(start = "${p[0]}/01/01", end = today)
    }

    /** «تأیید و اعمال بازه». */
    fun confirm(state: ReportRangePickerState): ReportDateRange =
        if (latin(state.start) > latin(state.end)) ReportDateRange(state.end, state.start) else ReportDateRange(state.start, state.end)

    /** شبکهٔ ماه نمایش‌داده‌شده. */
    fun grid(state: ReportRangePickerState, today: String): ReportRangeGrid {
        val y = state.viewYear
        val m = state.viewMonth
        val blanks = ReportCalendar.weekdayIndex(y, m, 1)
        val start = latin(state.start)
        val end = latin(state.end)
        val todayKey = latin(today)
        val days = (1..ReportCalendar.daysInMonth(y, m)).map { d ->
            val k = key(y, m, d)
            val isStart = k == start
            val isEnd = k == end
            val isToday = k == todayKey
            val kind = when {
                isStart -> ReportRangeDayKind.START
                isEnd -> ReportRangeDayKind.END
                start.isNotEmpty() && end.isNotEmpty() && k > start && k < end -> ReportRangeDayKind.IN_RANGE
                isToday -> ReportRangeDayKind.TODAY
                (blanks + d - 1) % 7 == 6 -> ReportRangeDayKind.FRIDAY
                else -> ReportRangeDayKind.PLAIN
            }
            ReportRangeDay(d, k, kind, todayDot = isToday && !isStart && !isEnd)
        }
        return ReportRangeGrid(y, m, ReportCalendar.monthName(m), blanks, days)
    }
}

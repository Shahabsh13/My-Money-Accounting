package com.maymoney.app.reports

import com.maymoney.app.domain.model.ReportDateRange
import com.maymoney.app.domain.model.ReportPeriodType
import com.maymoney.app.domain.model.ReportRangeDayKind
import com.maymoney.app.domain.model.ReportRangePickerState
import com.maymoney.app.domain.model.ReportRangeStep
import com.maymoney.app.domain.usecase.reports.ReportCalendar
import com.maymoney.app.domain.usecase.reports.ReportPeriodRules
import com.maymoney.app.domain.usecase.reports.ReportRangePickerRules
import com.maymoney.app.reports.AdvancedReportsTestData.fixture
import com.maymoney.app.reports.AdvancedReportsTestData.obj
import com.maymoney.app.reports.AdvancedReportsTestData.stringOrNull
import com.maymoney.app.reports.AdvancedReportsTestData.strings
import com.maymoney.app.reports.AdvancedReportsTestData.today
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * انتخابگر «بازه زمانی دلخواه» (`ul`) در برابر دنباله‌های لمس واقعی WebView (`rangePicker` مرجع): مرحله، تاریخ شروع/پایان
 * (روی برگه‌ها، با برچسب نسبی لایهٔ 105)، سال/ماه تقویم، خانه‌های خالی، ظاهر هر روز، بسته شدن با روز دوم و برچسب دورهٔ دلخواه
 * پس از تأیید. گزارش ساده با `customRange` پیش‌فرض (۰۱ ماه تا امروز) باز شده است.
 */
class ReportRangePickerRulesTest {
    private val simple = ReportPeriodRules.initial(today) { key ->
        mapOf("periodType" to "monthly", "year" to "1405", "month" to "9")[key.removePrefix("hesabno:simpleReports_")]
    }

    private val kinds = mapOf(
        "start" to ReportRangeDayKind.START, "end" to ReportRangeDayKind.END, "inRange" to ReportRangeDayKind.IN_RANGE,
        "today" to ReportRangeDayKind.TODAY, "friday" to ReportRangeDayKind.FRIDAY, "plain" to ReportRangeDayKind.PLAIN,
    )

    private fun cardDate(key: String): String {
        val p = key.split('/')
        return "${ReportCalendar.fa(p[2].toInt())} ${ReportCalendar.monthName(p[1].toInt())} ${ReportCalendar.fa(p[0])}"
    }

    private fun check(label: String, state: ReportRangePickerState, e: JsonObject) {
        assertTrue("$label open", e["open"]!!.jsonPrimitive.content == "true")
        assertEquals("$label step", if (state.step == ReportRangeStep.START) ReportRangePickerRules.TITLE_START else ReportRangePickerRules.TITLE_END, stringOrNull(e["step"]))
        val cards = e["cards"]!!.jsonArray.map { strings(it) }
        assertEquals("۱. از تاریخ (شروع)", cards[0][0])
        assertEquals("۲. تا تاریخ (پایان)", cards[1][0])
        assertTrue("$label start ${cards[0][1]}", cards[0][1].endsWith(cardDate(state.start)))
        assertTrue("$label end ${cards[1][1]}", cards[1][1].endsWith(cardDate(state.end)))
        val grid = ReportRangePickerRules.grid(state, today)
        assertEquals("$label year", ReportCalendar.fa(grid.year), stringOrNull(e["year"]))
        assertEquals("$label month", grid.monthName, stringOrNull(e["month"]))
        assertEquals("$label blanks", e["leadingBlanks"]!!.jsonPrimitive.content.toInt(), grid.leadingBlanks)
        val cells = e["cells"]!!.jsonArray.map { strings(it) }
        assertEquals("$label days", cells.size, grid.days.size)
        cells.forEachIndexed { i, c ->
            assertEquals("$label day $i", ReportCalendar.fa(grid.days[i].day), c[0])
            assertEquals("$label kind ${c[0]}", kinds.getValue(c[1]), grid.days[i].kind)
        }
    }

    @Test
    fun everyTapSequenceMatchesWebView() {
        val sequences = obj(fixture["rangePicker"])
        assertTrue(sequences.size >= 10)
        for ((name, steps) in sequences) {
            var state = ReportRangePickerRules.open(simple.custom.start, simple.custom.end, today)
            var settings = simple
            var closed = false
            for ((i, step) in steps.jsonArray.withIndex()) {
                val action = strings(step.jsonObject["action"])
                val label = "$name#$i ${action.joinToString(" ")}"
                when (action[0]) {
                    "open" -> Unit
                    "day" -> {
                        val (next, confirmed) = ReportRangePickerRules.tapDay(state, ReportCalendar.latin(action[1]).toInt())
                        state = next
                        if (confirmed != null) { settings = ReportPeriodRules.selectType(settings, ReportPeriodType.CUSTOM, confirmed); closed = true }
                    }
                    "card" -> state = ReportRangePickerRules.selectStep(state, if (action[1] == "0") ReportRangeStep.START else ReportRangeStep.END)
                    "prev" -> state = ReportRangePickerRules.previousMonth(state)
                    "next" -> state = ReportRangePickerRules.nextMonth(state)
                    "chip" -> state = when (action[1]) {
                        "امروز" -> ReportRangePickerRules.chipToday(state, today)
                        "از اول ماه جاری" -> ReportRangePickerRules.chipMonthStart(state, today)
                        else -> ReportRangePickerRules.chipYearStart(state, today)
                    }
                    "confirm" -> { settings = ReportPeriodRules.selectType(settings, ReportPeriodType.CUSTOM, ReportRangePickerRules.confirm(state)); closed = true }
                    "cancel" -> closed = true
                }
                val picker = step.jsonObject["picker"]!!.jsonObject
                if (closed) {
                    assertFalse(label, picker["open"]!!.jsonPrimitive.content == "true")
                    assertEquals("$label label", stringOrNull(step.jsonObject["periodLabel"]), ReportPeriodRules.period(settings, today).label)
                } else {
                    check(label, state, picker)
                }
            }
            assertTrue("$name ends closed", closed)
        }
    }

    @Test
    fun endBeforeStartIsSwappedAndConfirmedAtOnce() {
        val open = ReportRangePickerRules.open("1405/09/01", "1405/09/19", today)
        assertEquals(ReportRangePickerState(ReportRangeStep.START, "1405/09/01", "1405/09/19", 1405, 9), open)
        val (afterStart, none) = ReportRangePickerRules.tapDay(open, 15)
        assertNull(none)
        assertEquals(ReportRangeStep.END, afterStart.step)
        val (_, confirmed) = ReportRangePickerRules.tapDay(afterStart, 3)
        assertEquals(ReportDateRange("1405/09/03", "1405/09/15"), confirmed)
        assertEquals("۰۹/۰۳ تا ۰۹/۱۵", ReportPeriodRules.period(ReportPeriodRules.selectType(simple, ReportPeriodType.CUSTOM, confirmed), today).label)
        // روزهای آینده هم انتخاب‌پذیرند (`maxDate` نادیده گرفته می‌شود).
        val (future, _) = ReportRangePickerRules.tapDay(open, 25)
        assertEquals("1405/09/25", future.start)
        assertEquals("1405/09/25", future.end)
        // تأیید دستی بازهٔ وارونه جابه‌جا می‌شود.
        assertEquals(ReportDateRange("1405/09/02", "1405/09/10"), ReportRangePickerRules.confirm(open.copy(start = "1405/09/10", end = "1405/09/02")))
        // بی «/» ⇒ امروز؛ ماه تقویم نامعتبر ⇒ ماه قبلی.
        val bad = ReportRangePickerRules.open("x", null, today, open.copy(viewYear = 1400, viewMonth = 3))
        assertEquals(today, bad.start)
        assertEquals(1405 to 9, bad.viewYear to bad.viewMonth)
        val oldYear = ReportRangePickerRules.open("1200/05/01", "1405/09/19", today, open.copy(viewYear = 1400, viewMonth = 3))
        assertEquals(1400 to 5, oldYear.viewYear to oldYear.viewMonth)
    }

    @Test
    fun todayDotStaysInsideTheRange() {
        val state = ReportRangePickerRules.open("1405/09/01", "1405/09/25", today)
        val day = ReportRangePickerRules.grid(state, today).days.single { it.day == 19 }
        assertEquals(ReportRangeDayKind.IN_RANGE, day.kind)
        assertTrue(day.todayDot)
        val end = ReportRangePickerRules.grid(state.copy(end = today), today).days.single { it.day == 19 }
        assertEquals(ReportRangeDayKind.END, end.kind)
        assertFalse(end.todayDot)
    }
}

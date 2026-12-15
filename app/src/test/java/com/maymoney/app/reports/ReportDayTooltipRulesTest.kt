package com.maymoney.app.reports

import com.maymoney.app.domain.model.ReportChartMode
import com.maymoney.app.domain.model.ReportDayAmount
import com.maymoney.app.domain.model.ReportTooltipAnchor
import com.maymoney.app.domain.usecase.reports.ReportDayTooltipRules
import com.maymoney.app.domain.usecase.reports.ReportDrillDownRules
import com.maymoney.app.domain.usecase.reports.ReportPeriodRules
import com.maymoney.app.domain.usecase.reports.SimpleReportRules
import com.maymoney.app.reports.AdvancedReportsTestData.accounts
import com.maymoney.app.reports.AdvancedReportsTestData.documents
import com.maymoney.app.reports.AdvancedReportsTestData.fixture
import com.maymoney.app.reports.AdvancedReportsTestData.formatMoney
import com.maymoney.app.reports.AdvancedReportsTestData.near
import com.maymoney.app.reports.AdvancedReportsTestData.obj
import com.maymoney.app.reports.AdvancedReportsTestData.percent
import com.maymoney.app.reports.AdvancedReportsTestData.refundSource
import com.maymoney.app.reports.AdvancedReportsTestData.stringOrNull
import com.maymoney.app.reports.AdvancedReportsTestData.strings
import com.maymoney.app.reports.AdvancedReportsTestData.today
import com.maymoney.app.reports.AdvancedReportsTestData.transactions
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * حباب ستون نمودار روزانه/ماهانه (`tooltips` مرجع WebView): متن برچسب و مبلغ («۰» برای ستون بی‌مبلغ)، جایگاه ثلثی لایهٔ 122
 * (`data-hesabno-daily-tooltip-position`)، سبک درون‌خطی React که لایه آن را بی‌اثر می‌کند، و خط نقطه‌چین. گزارش ساده ماهانه/
 * هفتگی/سالانه (هزینه و درآمد) و «ریز سرفصل» خوراک.
 */
class ReportDayTooltipRulesTest {
    private val m09 = mapOf("periodType" to "monthly", "year" to "1405", "month" to "9", "activeTab" to "expense", "chartMode" to "daily", "breakdownView" to "list")

    private fun settingsOf(state: Map<String, String>) = ReportPeriodRules.initial(today) { key -> state[key.removePrefix("hesabno:simpleReports_")] }

    private fun simpleDays(state: Map<String, String>): Pair<List<ReportDayAmount>, Long> {
        val s = settingsOf(state)
        val r = SimpleReportRules.report(s, ReportPeriodRules.period(s, today), documents(transactions).map { it.document }, accounts, today, refundSource(transactions))
        return r.days to r.maxDayAmount
    }

    private fun anchorOf(raw: String?) = when (raw) {
        "left" -> ReportTooltipAnchor.LEFT
        "right" -> ReportTooltipAnchor.RIGHT
        else -> ReportTooltipAnchor.CENTER
    }

    private fun verify(case: String, days: List<ReportDayAmount>, max: Long) {
        val list = obj(fixture["tooltips"])[case]!!.jsonArray
        for (item in list) {
            val e = item.jsonObject
            val index = e["index"]!!.jsonPrimitive.content.toInt()
            assertEquals("$case columns", e["columns"]!!.jsonPrimitive.content.toInt(), days.size)
            val t = ReportDayTooltipRules.tooltip(days, max, days[index].dateKey)!!
            val text = strings(e["text"])
            assertEquals("$case $index label", text[0], t.label)
            assertEquals("$case $index amount", text[1], if (t.showsAmount) formatMoney(t.amount) else "۰")
            assertEquals("$case $index anchor", anchorOf(stringOrNull(e["position"])), t.anchor)
            val inline = e["inline"]!!.jsonObject
            val webAnchor = when {
                stringOrNull(inline["left"]) == "0px" -> ReportTooltipAnchor.LEFT
                stringOrNull(inline["right"]) == "0px" -> ReportTooltipAnchor.RIGHT
                else -> ReportTooltipAnchor.CENTER
            }
            assertEquals("$case $index inline", webAnchor, ReportDayTooltipRules.webViewInlineAnchor(index, days.size))
            assertEquals("73%", stringOrNull(inline["bottom"]))
            val line = e["line"]!!.jsonObject
            near("$case $index line bottom", percent(stringOrNull(line["bottom"])!!), t.lineBottomPercent, 0.01)
            near("$case $index line height", percent(stringOrNull(line["height"])!!), t.lineHeightPercent, 0.01)
        }
        // لمس دوبارهٔ همان ستون حباب را می‌بندد.
        assertEquals(JsonNull, obj(fixture["tooltips"])["${case}Closed"])
        val last = days[list.last().jsonObject["index"]!!.jsonPrimitive.content.toInt()].dateKey
        assertNull(ReportDayTooltipRules.toggle(last, last))
    }

    @Test
    fun simpleReportBubblesMatchWebView() {
        val (expense, expenseMax) = simpleDays(m09)
        verify("expense", expense, expenseMax)
        val (income, incomeMax) = simpleDays(m09 + ("activeTab" to "income"))
        verify("income", income, incomeMax)
        val (weekly, weeklyMax) = simpleDays(m09 + ("periodType" to "weekly") + ("currentDateStr" to "1405/09/19"))
        verify("weekly", weekly, weeklyMax)
        val (yearly, yearlyMax) = simpleDays(m09 + ("periodType" to "yearly"))
        verify("yearly", yearly, yearlyMax)
    }

    @Test
    fun drillDownBubblesMatchWebView() {
        val s = ReportPeriodRules.selectChartMode(ReportDrillDownRules.initial(settingsOf(m09)), ReportChartMode.DAILY)
        val d = ReportDrillDownRules.drillDown("خوراک", s, ReportPeriodRules.period(s, today), documents(transactions), accounts, today, refundSource(transactions))
        verify("drillFood", d.days, d.maxDayAmount)
    }

    @Test
    fun anchorThirdsAndToggle() {
        assertEquals(List(10) { ReportTooltipAnchor.LEFT } + List(10) { ReportTooltipAnchor.CENTER } + List(10) { ReportTooltipAnchor.RIGHT },
            (0 until 30).map { ReportDayTooltipRules.anchor(it, 30) })
        assertEquals(listOf(ReportTooltipAnchor.LEFT, ReportTooltipAnchor.LEFT, ReportTooltipAnchor.LEFT, ReportTooltipAnchor.CENTER,
            ReportTooltipAnchor.CENTER, ReportTooltipAnchor.RIGHT, ReportTooltipAnchor.RIGHT), (0 until 7).map { ReportDayTooltipRules.anchor(it, 7) })
        assertEquals("1405/09/02", ReportDayTooltipRules.toggle("1405/09/01", "1405/09/02"))
        assertEquals("1405/09/02", ReportDayTooltipRules.toggle(null, "1405/09/02"))
        assertNull(ReportDayTooltipRules.tooltip(emptyList(), 1, "1405/09/02"))
        // ستون منفی (فقط در «ریز سرفصل» ممکن است) مثل WebView «۰» و خط از ۴٪.
        val t = ReportDayTooltipRules.tooltip(listOf(ReportDayAmount("1405/09/16", 16, "۱۶ آذر", -130_000)), 1, "1405/09/16")!!
        assertEquals(false, t.showsAmount)
        assertEquals(4.0, t.lineBottomPercent, 0.0)
        assertEquals(69.0, t.lineHeightPercent, 0.0)
    }
}

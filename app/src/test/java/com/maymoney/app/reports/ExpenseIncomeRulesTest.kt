package com.maymoney.app.reports

import com.maymoney.app.domain.model.ExpenseIncomeDay
import com.maymoney.app.domain.model.ExpenseIncomeRowSign
import com.maymoney.app.domain.usecase.ledger.TransactionSplitter
import com.maymoney.app.domain.usecase.reports.ReportCalendar
import com.maymoney.app.domain.usecase.reports.advanced.ExpenseIncomeRules
import com.maymoney.app.reports.AdvancedReportsTestData.accounts
import com.maymoney.app.reports.AdvancedReportsTestData.transactions
import com.maymoney.app.reports.AdvancedReportsTestData.transactionsWithInvalid
import com.maymoney.app.reports.ExpenseIncomeTestData.fixture
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.boolean
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * «گزارش هزینه و درآمد» (`V9`) در برابر اجرای واقعی WebView (`/reports/expense-income-reference.json`، ساختهٔ
 * `docs/references/item9/reference-pnl.cjs`، امروز ۱۴۰۵/۰۹/۱۹، دادهٔ ساختگی): جمع‌ها، ستون‌های ۳ ماهه، روزها و ردیف‌ها (لایه‌های
 * 166/190)، دسته‌ها و تفصیلی‌ها، منابع مالی (لایهٔ 164)، و اصلاح‌های Native: تصمیم ۶ (کارمزد در هزینه)، تصمیم ۱ (چک لغوشده،
 * B26)، تصمیم ۴ (مبلغ غیرعددی، B3)، B23 (خلاصهٔ صندوق‌ها)، B24 (متوسط روزانه پس از جابه‌جایی ماه)، B25 (دسته‌ها با قاعدهٔ جمع)،
 * B27 (تعداد سند تفصیلی‌ها) و B28 (زبانهٔ بانک‌ها پس از صندوق‌ها).
 */
class ExpenseIncomeRulesTest {
    private fun month(key: String): JsonObject = fixture["months"]!!.jsonObject[key]!!.jsonObject
    private fun s(o: JsonObject, key: String) = o[key]!!.jsonPrimitive.content
    private fun list(o: JsonObject, key: String) = o[key]!!.jsonArray.map { it.jsonObject }

    /** «-۹۰،۰۰۰ ریال» / «+۱۵۰،۰۰۰ ریال» / «(اصلاحی) -۶۰۰،۰۰۰ ریال» ⇒ مقدار مطلق. */
    private fun abs(text: String): Long = ReportCalendar.latin(text.replace(Regex("[^۰-۹0-9]"), "")).ifEmpty { "0" }.toLong()

    private fun signed(text: String): Long = if (text.trim().startsWith("-")) -abs(text) else abs(text)

    private val months = listOf("", "فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور", "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند")

    /** «دوشنبه، ۳۰ آذر ۱۴۰۵» ⇒ «1405/09/30». */
    private fun dayKey(label: String): String {
        val m = Regex("([۰-۹]+) (\\S+) ([۰-۹]+)$").find(label)!!
        val d = ReportCalendar.latin(m.groupValues[1]).toInt()
        val mo = months.indexOf(m.groupValues[2])
        return "${ReportCalendar.latin(m.groupValues[3])}/${mo.toString().padStart(2, '0')}/${d.toString().padStart(2, '0')}"
    }

    private fun report(key: String) = ExpenseIncomeTestData.report(key.substringAfter('/').toInt(), key.substringBefore('/').toInt())

    private fun height(text: String): Int = text.removeSuffix("%").ifEmpty { "0" }.toInt()

    @Test
    fun monthTotalsChartAndDaysMatchWebView() {
        for (key in listOf("1405/09", "1405/08", "1405/10", "1405/07")) {
            val web = month(key)
            val r = report(key)
            val head = web["head"]!!.jsonObject
            assertEquals(key, s(head, "month"), ExpenseIncomeRules.label(r.month))
            assertEquals(key, s(head, "days"), "${ReportCalendar.fa(r.month.days)} روز")
            val stats = web["stats"]!!.jsonObject
            val kpis = list(stats, "kpis")
            assertEquals(key, signed(s(kpis[0], "value")) * (if (s(kpis[0], "tone") == "rose") -1 else 1), r.current.net)
            assertEquals(key, if (r.current.net >= 0) "مازاد دوره" else "کسری دوره", s(kpis[0], "caption"))
            assertEquals(key, abs(s(kpis[1], "value")), r.current.expense)
            assertEquals(key, abs(s(kpis[2], "value")), r.current.income)
            val bars = list(stats, "chart").flatMap { c -> c["bars"]!!.jsonArray.map { height(it.jsonPrimitive.content) } }
            assertEquals(key, bars, r.chartHeights)
            assertEquals(key, listOf("${ExpenseIncomeRules.label(r.previous)}", ExpenseIncomeRules.label(r.month), ExpenseIncomeRules.label(r.next)),
                list(stats, "chart").map { s(it, "label") })
            assertEquals(key, "${ReportCalendar.fa(r.current.count)} سند", s(stats, "dayCount"))
            val webDays = list(stats, "days")
            assertEquals(key, webDays.size, r.days.size)
            webDays.forEachIndexed { i, wd -> assertDay(key, wd, r.days[i]) }
        }
    }

    private fun assertDay(key: String, web: JsonObject, day: ExpenseIncomeDay) {
        val where = "$key ${s(web, "date")}"
        assertEquals(where, dayKey(s(web, "date")), day.date)
        assertEquals(where, "(${ReportCalendar.fa(day.documentCount)} سند)", s(web, "count"))
        assertEquals(where, signed(s(web, "sum")), day.net)
        val rows = list(web, "rows")
        assertEquals(where, rows.size, day.rows.size)
        rows.forEachIndexed { i, w ->
            val n = day.rows[i]
            val at = "$where #$i ${s(w, "title")}"
            assertEquals(at, s(w, "icon"), n.icon)
            assertEquals(at, s(w, "iconLabel"), n.iconLabel)
            assertEquals(at, s(w, "title"), n.title)
            assertEquals(at, s(w, "line"), n.line)
            assertEquals(at, when (s(w, "tone")) { "amber" -> ExpenseIncomeRowSign.CORRECTION; "rose" -> ExpenseIncomeRowSign.MINUS; else -> ExpenseIncomeRowSign.PLUS }, n.sign)
            assertEquals(at, w["struck"]!!.jsonPrimitive.boolean, n.reversed)
            assertEquals(at, n.reversed, w["badges"]!!.jsonArray.map { it.jsonPrimitive.content } == listOf("برگشت‌خورده"))
            if (s(w, "title") in B26_TITLES) return@forEachIndexed
            assertEquals(at, abs(s(w, "amount")), n.amount)
        }
    }

    /** B26: چک لغوشدهٔ بی‌کارمزد — WebView اصل چک را نشان می‌دهد، Native مبلغ شمرده‌شده (۰). */
    @Test
    fun b26CanceledChecksShowTheCountedAmount() {
        val r = report("1405/09")
        val day = r.days.first { it.date == "1405/09/10" }
        val web = list(month("1405/09")["stats"]!!.jsonObject, "days").first { dayKey(s(it, "date")) == "1405/09/10" }
        assertEquals("۰ ریال", s(web, "sum"))
        assertEquals(listOf("-۸۰۰،۰۰۰ ریال", "-۳،۰۰۰،۰۰۰ ریال"), list(web, "rows").map { s(it, "amount") })
        assertEquals(listOf("چک مسترد" to 0L, "سند 18" to 0L), day.rows.map { it.title to it.amount })
        assertEquals(0L, day.net)
        val splitter = TransactionSplitter(accounts)
        val docs = AdvancedReportsTestData.documents(transactions).map { it.document }
        val webAmounts = docs.filter { it.title == "سند 18" || it.title == "چک مسترد" }
            .map { ExpenseIncomeRules.webViewRowAmount(it, splitter.split(it, false) { null }) }
        assertEquals(listOf(3_000_000L, 800_000L), webAmounts)
        // چک لغوشده با کارمزد: هر دو فقط کارمزد (۱٬۰۰۰).
        val withFee = r.days.first { it.date == "1405/09/08" }.rows.first { it.title == "چک لغوشده" }
        assertEquals(1_000L, withFee.amount)
        assertEquals(ExpenseIncomeRowSign.MINUS, withFee.sign)
    }

    private fun webList(o: JsonObject) = list(o, "list").map { s(it, "name") to abs(s(it, "amount")) }

    /** B25: WebView ردیف‌ها را با `Cs` مثبت و قلم خام می‌سازد؛ Native با همان قاعدهٔ جمع ماه. */
    @Test
    fun b25CategoriesFollowTheMonthTotalRule() {
        for (key in listOf("1405/09", "1405/08", "1405/10", "1405/07")) {
            val docs = AdvancedReportsTestData.documents(transactions).map { it.document }.filter { ExpenseIncomeRules.inMonth(it, ExpenseIncomeRules.month(1405, key.takeLast(2).toInt())) }
            for (side in listOf("expense", "income")) {
                val web = month(key)[side]!!.jsonObject
                assertEquals("$key $side", webList(web), ExpenseIncomeRules.webViewBreakdown(docs, accounts, side == "expense"))
                val r = report(key)
                val b = if (side == "expense") r.expense else r.income
                assertEquals("$key $side chip", abs(s(list(web, "chips")[if (side == "expense") 0 else 1], "text")), b.total)
                assertEquals("$key $side count", s(web, "donutCount"), "${ReportCalendar.fa(webList(web).size)} سرفصل")
            }
        }
        val r = report("1405/09")
        assertEquals(
            listOf(
                "اجاره خانه" to 15_000_000L, "لوازم التحریر" to 4_600_000L, "پزشکی و دارو" to 2_800_000L, "خوراک" to 1_790_000L,
                "کتاب و کلاس زبان" to 760_000L, "قبض برق" to 700_000L, "سایر هزینه‌ها" to 250_000L, "کارمزد بانکی" to 25_000L,
            ),
            r.expense.rows.map { it.name to it.amount },
        )
        // WebView: ۲۶٬۷۲۱٬۰۰۰ (۱۰۳٫۵٪)؛ Native: ردیف‌ها ۲۵٬۹۲۵٬۰۰۰ = جمع ماه ۲۵٬۸۲۵٬۰۰۰ + ۱۰۰٬۰۰۰ سهم منفی «فروش» (رسید ۱۰۸، رسم نمی‌شود).
        assertEquals(26_721_000L, webList(month("1405/09")["expense"]!!.jsonObject).sumOf { it.second })
        assertEquals(25_925_000L, r.expense.rows.sumOf { it.amount })
        assertEquals(25_825_000L, r.expense.total)
        // تعداد سند/قلم هر سرفصل (رسید برگشت «برگشت وجه» در «لوازم التحریر» هم شمرده می‌شود: ۳؛ WebView ۲).
        assertEquals(mapOf("اجاره خانه" to 1, "لوازم التحریر" to 3, "خوراک" to 4, "کارمزد بانکی" to 5),
            r.expense.rows.filter { it.name in setOf("خوراک", "اجاره خانه", "لوازم التحریر", "کارمزد بانکی") }.associate { it.name to it.count })
        assertEquals(listOf(0, 1, 2, 3, 4, 5, 6, 7), r.expense.rows.map { it.colorIndex })
        assertEquals("🍔", r.expense.rows.first { it.name == "خوراک" }.picture)
        assertEquals(listOf("حقوق" to 44_870_000L, "فروش" to 13_450_000L, "سود سپرده" to 1_150_000L), r.income.rows.map { it.name to it.amount })
        // درصد با یک رقم اعشار مثل `toFixed(1)`.
        assertEquals("58.1", java.math.BigDecimal(r.expense.rows[0].percent).setScale(1, java.math.RoundingMode.HALF_UP).toPlainString())
        assertEquals("10.8", java.math.BigDecimal(r.expense.rows[2].percent).setScale(1, java.math.RoundingMode.HALF_UP).toPlainString())
    }

    /** تفصیلی‌ها: نام‌ها مثل `V9`؛ کارمزدها زیر «کارمزد بانکی» (B25)؛ تعداد سند تازه (B27). */
    @Test
    fun drillsUseTheSameNamesAndFreshCounts() {
        val r = report("1405/09")
        val drills = fixture["drills"]!!.jsonObject
        val food = drills["expense:خوراک"]!!.jsonObject
        assertEquals(
            listOf("سند 11" to 780_000L, "خوراک" to 500_000L, "نان و لبنیات" to 420_000L, "سند 29" to 90_000L, "چک لغوشده" to 1_000L),
            webList(food),
        )
        assertEquals(listOf("سند 11" to 780_000L, "خوراک" to 500_000L, "نان و لبنیات" to 420_000L, "سند 29" to 90_000L), r.drills["expense:خوراک"]!!.rows.map { it.name to it.amount })
        // B27: WebView تعداد سرفصل والد را روی قلم «خوراک» نگه می‌دارد («(۵ سند)»)؛ Native یک قلم.
        assertEquals("(۵ سند)", s(list(food, "list")[1], "count"))
        assertEquals(1, r.drills["expense:خوراک"]!!.rows[1].count)
        // B27: شمار تفصیلی‌ها در WebView «تفصیلی ۵» می‌ماند (حتی برای «اجاره خانه» با یک ردیف و پس از بازگشت).
        assertEquals("تفصیلی ۵", s(drills["expense:اجاره خانه"]!!.jsonObject, "donutCount"))
        assertEquals("تفصیلی ۵", s(drills["backToAll"]!!.jsonObject, "donutCount"))
        assertEquals(1, r.drills["expense:اجاره خانه"]!!.rows.size)
        for (name in listOf("لوازم التحریر", "اجاره خانه")) {
            val web = webList(drills["expense:$name"]!!.jsonObject)
            assertEquals(name, web.map { it.first }, r.drills["expense:$name"]!!.rows.map { it.name })
        }
        assertEquals(webList(drills["income:فروش"]!!.jsonObject), r.drills["income:فروش"]!!.rows.map { it.name to it.amount })
        assertEquals(webList(drills["income:سود سپرده"]!!.jsonObject), r.drills["income:سود سپرده"]!!.rows.map { it.name to it.amount })
        assertEquals(listOf("سند 19" to 10_000L, "سند 22" to 7_000L, "سند 20" to 4_000L, "سند 10" to 3_000L, "چک لغوشده" to 1_000L),
            r.drills["expense:کارمزد بانکی"]!!.rows.map { it.name to it.amount })
        // مخرج درصد تفصیلی‌ها = جمع ردیف‌ها (`pe`): ۸۳٫۳ + ۱۶٫۷ مثل WebView.
        assertEquals(listOf("83.3", "16.7"), r.drills["expense:لوازم التحریر"]!!.rows.map { java.math.BigDecimal(it.percent).setScale(1, java.math.RoundingMode.HALF_UP).toPlainString() })
    }

    /** منابع مالی: کارت‌ها مثل WebView؛ B23: خلاصهٔ صندوق‌ها در WebView اعداد بانک‌ها را نگه می‌دارد. */
    @Test
    fun sourcesMatchWebViewAndTheCashSummaryIsItsOwn() {
        for (key in listOf("1405/09", "1405/08", "1405/10", "1405/07")) {
            val r = report(key)
            val banks = month(key)["banks"]!!.jsonObject
            assertEquals(key, listOf("حساب‌های بانکی (${ReportCalendar.fa(r.banks.size)})", "صندوق‌های نقدی (${ReportCalendar.fa(r.cash.size)})"),
                list(banks, "chips").map { s(it, "text") })
            val summary = list(banks, "summary")
            assertEquals(key, signed(s(summary[0], "value")), r.banks.sumOf { it.balance })
            assertEquals(key, abs(s(summary[1], "value")), r.banks.sumOf { it.outflow })
            assertEquals(key, abs(s(summary[2], "value")), r.banks.sumOf { it.inflow })
            for ((group, natives) in listOf("banks" to r.banks, "cash" to r.cash)) {
                val cards = list(month(key)[group]!!.jsonObject, "cards")
                assertEquals(key, cards.size, natives.size)
                cards.forEachIndexed { i, c ->
                    val n = natives[i]
                    assertEquals("$key $group", s(c, "heading"), n.heading)
                    assertEquals("$key $group", s(c, "line"), n.numberLine)
                    assertEquals("$key $group", c["logo"]!!.jsonPrimitive.boolean, n.logoKey != null)
                    assertEquals("$key $group", signed(s(c, "balance")), n.balance)
                    assertEquals("$key $group", abs(s(c, "inflow")), n.inflow)
                    assertEquals("$key $group", abs(s(c, "outflow")), n.outflow)
                }
            }
            // B23: خلاصهٔ زبانهٔ صندوق‌ها در WebView همان اعداد بانک‌هاست (فقط رنگ عوض می‌شود).
            val cashSummary = list(month(key)["cash"]!!.jsonObject, "summary")
            assertEquals(key, abs(s(summary[0], "value")), abs(s(cashSummary[0], "value")))
            assertEquals(key, abs(s(summary[1], "value")), abs(s(cashSummary[1], "value")))
        }
        val r = report("1405/09")
        assertEquals(-2_180_000L, r.cash.sumOf { it.balance })
        assertEquals(2_180_000L, r.cash.sumOf { it.outflow })
        assertEquals(0L, r.cash.sumOf { it.inflow })
        assertEquals(listOf("ملت", "ملی"), r.banks.map { it.logoKey })
        // B21 / 9-3: «مانده دوره» ملت = گردش علامت‌دار ۲۲٬۳۷۵٬۰۰۰.
        assertEquals(22_375_000L, r.banks.first { it.name == "ملت" }.balance)
    }

    /** B28: «حساب‌های بانکی» پس از «صندوق‌های نقدی» در WebView کل برنامه را از کار می‌اندازد (React insertBefore). */
    @Test
    fun webViewCrashesWhenReturningToBanks() {
        val stale = fixture["stale"]!!.jsonObject
        assertTrue(stale["banksAfterCash"]!!.jsonObject["crashed"]!!.jsonPrimitive.boolean)
        assertTrue(stale["banksAfterCash"]!!.jsonObject["errors"]!!.jsonArray.first().jsonPrimitive.content.contains("insertBefore"))
        assertEquals(2, report("1405/09").banks.size)
    }

    /** B24: پس از «ماه قبل» متوسط روزانهٔ WebView همان آذر می‌ماند؛ Native از همان ماه. */
    @Test
    fun b24DailyAveragesFollowTheMonth() {
        val stale = fixture["stale"]!!.jsonObject
        val before = list(stale, "before").map { s(it, "caption") }
        val after = list(stale, "afterPrevious")
        assertEquals(before.drop(1), after.drop(1).map { s(it, "caption") })
        assertEquals("روزانه: ۸۶۰،۸۳۳ ریال", s(after[1], "caption"))
        assertEquals(16_252_000L, abs(s(after[1], "value")))
        val r = report("1405/08")
        assertEquals(541_733L, r.dailyAverageExpense)
        assertEquals(1_500_000L, r.dailyAverageIncome)
        val dec = report("1405/09")
        assertEquals(860_833L, dec.dailyAverageExpense)
        assertEquals(1_982_333L, dec.dailyAverageIncome)
    }

    /** B3 / تصمیم ۴: سند با مبلغ غیرعددی ۰ شمرده و پرچم می‌شود؛ WebView کل هزینهٔ ماه را «۰ ریال» می‌کند. */
    @Test
    fun b3InvalidAmountCountsZeroWithAFlag() {
        val web = fixture["invalid"]!!.jsonObject["stats"]!!.jsonObject
        assertEquals(listOf("۰ ریال", "۰ ریال"), list(web, "kpis").take(2).map { s(it, "value") })
        assertEquals("کسری دوره", s(list(web, "kpis")[0], "caption"))
        val r = ExpenseIncomeTestData.report(9, items = transactionsWithInvalid)
        assertEquals(25_825_000L, r.current.expense)
        assertEquals(33_645_000L, r.current.net)
        assertEquals(1, r.current.invalidCount)
        val row = r.days.first { it.date == "1405/09/12" }.rows.first { it.title == "مبلغ خراب" }
        assertTrue(row.invalidAmount)
        assertEquals(0L, row.amount)
        assertEquals(listOf(76, 27, 100, 43, 76, 6), r.chartHeights)
        assertTrue(r.expense.invalidAmount)
        assertFalse(report("1405/09").expense.invalidAmount)
    }

    /** ماه‌ها: گذر از مرز سال، طول اسفند کبیسه از تقویم، برچسب و ستون‌ها با مقدار ≤ ۰ (تصمیم ۷). */
    @Test
    fun monthsShiftAcrossYearsWithRealLengths() {
        val farvardin = ExpenseIncomeRules.month(1405, 1)
        assertEquals(ExpenseIncomeRules.month(1404, 12), ExpenseIncomeRules.shift(farvardin, -1))
        assertEquals(ExpenseIncomeRules.month(1406, 1), ExpenseIncomeRules.shift(ExpenseIncomeRules.month(1405, 12), 1))
        assertEquals(30, ExpenseIncomeRules.month(1403, 12).days)
        assertEquals(29, ExpenseIncomeRules.month(1404, 12).days)
        assertEquals("اسفند ۱۴۰۳", ExpenseIncomeRules.label(ExpenseIncomeRules.month(1403, 12)))
        assertEquals(ExpenseIncomeRules.month(1405, 9), ExpenseIncomeRules.monthOf("1405/09/19"))
        assertEquals(0, ExpenseIncomeRules.barHeight(-5, 100))
        assertEquals(0, ExpenseIncomeRules.barHeight(0, 100))
        assertEquals(6, ExpenseIncomeRules.barHeight(1, 1000))
        assertEquals(100, ExpenseIncomeRules.barHeight(100, 100))
    }

    /** حباب ستون: همان جمع‌های ماه (`Ee`). */
    @Test
    fun bubbleTotalsMatchWebView() {
        val bubble = fixture["bubble"]!!.jsonObject
        val r = report("1405/09")
        val totals = listOf(r.previousTotals, r.current, r.nextTotals)
        for (col in 0..2) for (bar in 0..1) {
            val lines = bubble["$col:$bar"]!!.jsonObject["lines"]!!.jsonArray.map { it.jsonPrimitive.content }
            assertEquals(totals[col].income, abs(lines[1]))
            assertEquals(totals[col].expense, abs(lines[2]))
            assertEquals(totals[col].net, signed(lines[3].substringAfter(": ")))
            assertEquals(if (bar == 0) "right" else "left", s(bubble["$col:$bar"]!!.jsonObject, "side"))
        }
    }

    /** لایهٔ 190: دو بخش پیاپی با یک بانک یکی می‌شوند. */
    @Test
    fun bankLineDedupe() {
        val names = ExpenseIncomeRules.bankNames(ExpenseIncomeTestData.logoKeys, accounts, ExpenseIncomeTestData.extra)
        assertEquals("از: ملت • به: بانک ملی", ExpenseIncomeRules.dedupeBankLine("از: ملت • به: بانک ملی", names))
        assertEquals("از: بانک ملت حساب جاری", ExpenseIncomeRules.dedupeBankLine("از: ملت • بانک ملت حساب جاری", names))
    }

    private companion object {
        val B26_TITLES = setOf("چک مسترد", "سند 18")
    }
}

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
            val webViewDays = ExpenseIncomeTestData.webViewDays(key.takeLast(2).toInt(), key.take(4).toInt())
            assertEquals(key, webDays.size, webViewDays.size)
            webDays.forEachIndexed { i, wd ->
                assertDay(key, wd, webViewDays[i], webViewSigns = true)
                assertDay(key, wd, r.days[i], webViewSigns = false)
            }
        }
    }

    /**
     * [webViewSigns] true: علامت همهٔ ردیف‌ها دقیقاً مثل WebView ([ExpenseIncomeRules.webViewDays])؛ false (Native): همان، جز ردیف‌های
     * B30 که علامتشان در [B30_SIGNS] صریح آمده است.
     */
    private fun assertDay(key: String, web: JsonObject, day: ExpenseIncomeDay, webViewSigns: Boolean) {
        val where = "$key ${s(web, "date")}"
        assertEquals(where, dayKey(s(web, "date")), day.date)
        assertEquals(where, "(${ReportCalendar.fa(day.documentCount)} سند)", s(web, "count"))
        assertEquals(where, signed(s(web, "sum")), day.net)
        val rows = list(web, "rows")
        assertEquals(where, rows.size, day.rows.size)
        rows.forEachIndexed { i, w ->
            val n = day.rows[i]
            val at = "$where #$i ${s(w, "title")}"
            val b30Icon = if (webViewSigns) null else B30_ICONS["${day.date} ${n.title}"]
            if (b30Icon == null) assertEquals(at, s(w, "icon"), n.icon) else {
                assertEquals(at, b30Icon.first, s(w, "icon"))
                assertEquals(at, b30Icon.second, n.icon)
            }
            assertEquals(at, s(w, "iconLabel"), n.iconLabel)
            assertEquals(at, s(w, "title"), n.title)
            assertEquals(at, s(w, "line"), n.line)
            val webSign = when (s(w, "tone")) { "amber" -> ExpenseIncomeRowSign.CORRECTION; "rose" -> ExpenseIncomeRowSign.MINUS; else -> ExpenseIncomeRowSign.PLUS }
            val b30 = B30_SIGNS["${day.date} ${n.title}"]
            if (webViewSigns || b30 == null) assertEquals(at, webSign, n.sign) else {
                assertEquals(at, b30.first, webSign)
                assertEquals(at, b30.second, n.sign)
            }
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
            r.expense.rows.filter { it.amount > 0 }.map { it.name to it.amount },
        )
        // WebView: ۲۶٬۷۲۱٬۰۰۰ (۱۰۳٫۵٪)؛ Native: ردیف‌های مثبت ۲۵٬۹۲۵٬۰۰۰ = جمع ماه ۲۵٬۸۲۵٬۰۰۰ + ۱۰۰٬۰۰۰ سهم منفی «فروش» (رسید ۱۰۸)،
        // که از B29 (۲۰۲۶-۱۲-۱۸) ردیف منفی آخر فهرست است (دونات و نوار سهم رسمش نمی‌کنند)؛ جمع همهٔ ردیف‌ها = جمع ماه.
        assertEquals(26_721_000L, webList(month("1405/09")["expense"]!!.jsonObject).sumOf { it.second })
        assertEquals(25_925_000L, r.expense.rows.filter { it.amount > 0 }.sumOf { it.amount })
        assertEquals(25_925_000L, ExpenseIncomeTestData.webViewDrill(9, true, null).rows.sumOf { it.amount })
        assertEquals(25_825_000L, r.expense.rows.sumOf { it.amount })
        assertEquals("فروش" to -100_000L, r.expense.rows.last().let { it.name to it.amount })
        assertEquals(25_825_000L, r.expense.total)
        // تعداد سند/قلم هر سرفصل (رسید برگشت «برگشت وجه» در «لوازم التحریر» هم شمرده می‌شود: ۳؛ WebView ۲).
        assertEquals(mapOf("اجاره خانه" to 1, "لوازم التحریر" to 3, "خوراک" to 4, "کارمزد بانکی" to 5),
            r.expense.rows.filter { it.name in setOf("خوراک", "اجاره خانه", "لوازم التحریر", "کارمزد بانکی") }.associate { it.name to it.count })
        assertEquals(listOf(0, 1, 2, 3, 4, 5, 6, 7, 8), r.expense.rows.map { it.colorIndex })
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
        val webFood = ExpenseIncomeTestData.webViewDrill(9, true, "خوراک")
        assertEquals(listOf("سند 11" to 780_000L, "خوراک" to 500_000L, "نان و لبنیات" to 420_000L, "سند 29" to 90_000L), webFood.rows.map { it.name to it.amount })
        // B31: Native سهم‌های مستقیم «خوراک» (سند 11، قلم مرکب «خوراک»، سند 29) را «مستقیم (خوراک)» می‌نامد.
        assertEquals(listOf("مستقیم (خوراک)" to 1_370_000L, "نان و لبنیات" to 420_000L), r.drills["expense:خوراک"]!!.rows.map { it.name to it.amount })
        // B27: WebView تعداد سرفصل والد را روی قلم «خوراک» نگه می‌دارد («(۵ سند)»)؛ Native یک قلم.
        assertEquals("(۵ سند)", s(list(food, "list")[1], "count"))
        assertEquals(1, webFood.rows[1].count)
        assertEquals(listOf(3, 1), r.drills["expense:خوراک"]!!.rows.map { it.count })
        // B27: شمار تفصیلی‌ها در WebView «تفصیلی ۵» می‌ماند (حتی برای «اجاره خانه» با یک ردیف و پس از بازگشت).
        assertEquals("تفصیلی ۵", s(drills["expense:اجاره خانه"]!!.jsonObject, "donutCount"))
        assertEquals("تفصیلی ۵", s(drills["backToAll"]!!.jsonObject, "donutCount"))
        assertEquals(1, r.drills["expense:اجاره خانه"]!!.rows.size)
        for (name in listOf("لوازم التحریر", "اجاره خانه")) {
            val web = webList(drills["expense:$name"]!!.jsonObject)
            assertEquals(name, web.map { it.first }, ExpenseIncomeTestData.webViewDrill(9, true, name).rows.map { it.name })
        }
        assertEquals(webList(drills["income:فروش"]!!.jsonObject), ExpenseIncomeTestData.webViewDrill(9, false, "فروش").rows.map { it.name to it.amount })
        assertEquals(webList(drills["income:سود سپرده"]!!.jsonObject), ExpenseIncomeTestData.webViewDrill(9, false, "سود سپرده").rows.map { it.name to it.amount })
        assertEquals(listOf("سند 19" to 10_000L, "سند 22" to 7_000L, "سند 20" to 4_000L, "سند 10" to 3_000L, "چک لغوشده" to 1_000L),
            ExpenseIncomeTestData.webViewDrill(9, true, "کارمزد بانکی").rows.map { it.name to it.amount })
        // مخرج درصد تفصیلی‌ها در WebView = جمع ردیف‌های مثبت (`pe`): ۸۳٫۳ + ۱۶٫۷ (برگشت وجه −۲۰۰٬۰۰۰ پنهان؛ Native B29).
        assertEquals(listOf("83.3", "16.7"), ExpenseIncomeTestData.webViewDrill(9, true, "لوازم التحریر").rows.map { java.math.BigDecimal(it.percent).setScale(1, java.math.RoundingMode.HALF_UP).toPlainString() })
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

    private fun pct(v: Double) = java.math.BigDecimal(v).setScale(1, java.math.RoundingMode.HALF_UP).toPlainString()

    /** B29 (تصمیم مالک ۲۰۲۶-۱۲-۱۸): برگشت وجه/اصلاحی درون دسته ردیف منفی، جمع خالص و جمع درصدها ۱۰۰٪. */
    @Test
    fun b29RefundsAreNegativeRowsAndPercentagesSumTo100() {
        val r = report("1405/09")
        val stationery = r.drills["expense:لوازم التحریر"]!!
        // WebView: «مصالح» ۴٬۰۰۰٬۰۰۰ (۸۳٫۳٪) + «سند 16» ۸۰۰٬۰۰۰ (۱۶٫۷٪) = ۴٬۸۰۰٬۰۰۰ در سرفصلی با جمع ۴٬۶۰۰٬۰۰۰ (برگشت پنهان).
        assertEquals(4_800_000L, webList(fixture["drills"]!!.jsonObject["expense:لوازم التحریر"]!!.jsonObject).sumOf { it.second })
        assertEquals(4_600_000L, stationery.total)
        assertEquals(listOf("مستقیم (لوازم التحریر)" to 4_800_000L, "برگشت وجه" to -200_000L), stationery.rows.map { it.name to it.amount })
        assertEquals(listOf("104.3", "-4.3"), stationery.rows.map { pct(it.percent) })
        assertEquals(stationery.total, stationery.rows.sumOf { it.amount })
        // حقوق: «اصلاح حقوق» −۱۳۰٬۰۰۰ (WebView پنهان: سند 9 = ۱۰۰٪).
        val salary = r.drills["income:حقوق"]!!
        assertEquals(listOf("سند 9" to 45_000_000L), ExpenseIncomeTestData.webViewDrill(9, false, "حقوق").rows.map { it.name to it.amount })
        assertEquals(listOf("مستقیم (حقوق)" to 45_000_000L, "اصلاح حقوق" to -130_000L), salary.rows.map { it.name to it.amount })
        assertEquals(44_870_000L, salary.total)
        // هر تفکیک و سرفصل‌های کل با جمع مثبت: جمع ردیف‌ها = جمع، جمع درصدها ۱۰۰.
        for (key in listOf("1405/09", "1405/08", "1405/10", "1405/07")) {
            val m = report(key)
            for (b in listOf(m.expense, m.income) + m.drills.values) {
                assertEquals("$key ${b.parentName}", b.total, b.rows.sumOf { it.amount })
                if (b.total > 0) assertEquals("$key ${b.parentName}", 100.0, b.rows.sumOf { it.percent }, 1e-9)
            }
        }
        // سرفصل منفی (فقط رسید برگشت «فروش» در طرف هزینه): ردیف دارد، درصدش ۰ (تصمیم ۷: بی سهم).
        val sale = r.drills["expense:فروش"]!!
        assertEquals(-100_000L, sale.total)
        assertEquals(listOf("برگشت وجه فروش" to -100_000L), sale.rows.map { it.name to it.amount })
        assertEquals(0.0, sale.rows.single().percent, 0.0)
    }

    /** B30 (تصمیم مالک ۲۰۲۶-۱۲-۱۸): قلم بانک سند درآمد مرکب «+»، انتقال میان حساب‌های خود خنثی؛ جمع روزها = کارت‌های بالا. */
    @Test
    fun b30BankLegIsMoneyInTransfersAreNeutralAndDaysAgreeWithKpis() {
        val r = report("1405/09")
        val day = r.days.first { it.date == "1405/09/13" }
        assertEquals(
            listOf(
                Triple("قرض به رضا", ExpenseIncomeRowSign.NEUTRAL, 3_000_000L), Triple("ملت", ExpenseIncomeRowSign.PLUS, 5_000_000L),
                Triple("فروش", ExpenseIncomeRowSign.PLUS, 4_000_000L), Triple("سود سپرده", ExpenseIncomeRowSign.PLUS, 1_000_000L),
            ),
            day.rows.map { Triple(it.title, it.sign, it.amount) },
        )
        assertEquals("💰", day.rows[1].icon)
        val web = ExpenseIncomeTestData.webViewDays(9).first { it.date == "1405/09/13" }
        assertEquals(listOf(ExpenseIncomeRowSign.PLUS, ExpenseIncomeRowSign.MINUS, ExpenseIncomeRowSign.PLUS, ExpenseIncomeRowSign.PLUS), web.rows.map { it.sign })
        assertEquals("💸", web.rows[1].icon)
        // «جمع روز» بی انتقال: +۵٬۰۰۰٬۰۰۰ (درآمد مرکب)، همان WebView.
        assertEquals(5_000_000L, day.net)
        assertEquals(web.net, day.net)
        // انتقال با کارمزد («سند 22» ملت ← بانک ملی) فقط کارمزدش را هزینه نشان می‌دهد، خنثی نیست.
        assertEquals(ExpenseIncomeRowSign.MINUS to 7_000L, r.days.first { it.date == "1405/09/14" }.rows.single().let { it.sign to it.amount })
        for (key in listOf("1405/09", "1405/08", "1405/10", "1405/07")) {
            val m = report(key)
            assertEquals(key, m.current.income, m.days.sumOf { it.income })
            assertEquals(key, m.current.expense, m.days.sumOf { it.expense })
            assertEquals(key, m.current.net, m.days.sumOf { it.net })
            assertEquals(key, m.current.count, m.days.sumOf { it.documentCount })
        }
    }

    /** B31 (تصمیم مالک ۲۰۲۶-۱۲-۱۸): سند ثبت‌شده مستقیم روی سرفصل «مستقیم (X)» مثل 9-3، نه عنوان سند. */
    @Test
    fun b31DirectSharesAreNamedDirect() {
        val r = report("1405/09")
        assertEquals(listOf("مستقیم (اجاره خانه)" to 15_000_000L), r.drills["expense:اجاره خانه"]!!.rows.map { it.name to it.amount })
        assertEquals(listOf("مستقیم (کارمزد بانکی)" to 25_000L), r.drills["expense:کارمزد بانکی"]!!.rows.map { it.name to it.amount })
        assertEquals(5, r.drills["expense:کارمزد بانکی"]!!.rows.single().count)
        assertEquals(listOf("مستقیم (فروش)" to 13_450_000L), r.drills["income:فروش"]!!.rows.map { it.name to it.amount })
        assertEquals(listOf("مستقیم (سود سپرده)" to 1_150_000L), r.drills["income:سود سپرده"]!!.rows.map { it.name to it.amount })
        // سهم بی‌سرفصل (سند 23 به «تاکسی اینترنتی») زیر «سایر هزینه‌ها» با عنوان سند می‌ماند؛ زیرحساب «نان و لبنیات» با نام خودش.
        assertEquals(listOf("سند 23" to 250_000L), r.drills["expense:سایر هزینه‌ها"]!!.rows.map { it.name to it.amount })
        assertTrue(r.drills["expense:خوراک"]!!.rows.any { it.name == "نان و لبنیات" })
        // WebView همان سرفصل‌ها را با عنوان سند می‌نامد.
        assertEquals(listOf("سند 10"), ExpenseIncomeTestData.webViewDrill(9, true, "اجاره خانه").rows.map { it.name })
    }

    /**
     * B31 (تصمیم نهایی مالک ۲۰۲۶-۱۲-۱۹ ساعت ۲۲:۴۶ +۰۳:۳۰): سند مثبتِ نام‌دار ثبت‌شده مستقیم روی سرفصل هم در «مستقیم (X)» ادغام
     * می‌شود و با عنوان خود ردیف نمی‌گیرد؛ رسید برگشتی منفی (B29) با عنوان خود می‌ماند تا برگشت دیده شود.
     */
    @Test
    fun b31NamedPositiveDirectDocumentsMergeIntoDirectAndNegativeRefundsKeepTheirTitle() {
        val r = report("1405/09")
        // WebView: «مصالح» (سند 101) و «سند 16» هر کدام ردیف جدا با عنوان سند.
        assertEquals(
            listOf("مصالح" to 4_000_000L, "سند 16" to 800_000L),
            webList(fixture["drills"]!!.jsonObject["expense:لوازم التحریر"]!!.jsonObject),
        )
        // Native: هر دو سند مثبت در یک ردیف «مستقیم (لوازم التحریر)» با ۲ سند؛ «برگشت وجه» منفی با عنوان خودش.
        val stationery = r.drills["expense:لوازم التحریر"]!!
        val direct = stationery.rows.single { it.name == "مستقیم (لوازم التحریر)" }
        assertEquals(4_800_000L, direct.amount)
        assertEquals(2, direct.count)
        assertFalse(stationery.rows.any { it.name == "مصالح" || it.name == "سند 16" })
        assertEquals(-200_000L, stationery.rows.single { it.name == "برگشت وجه" }.amount)
        // «دارو پدر» (سند 104) و «سند 13» مستقیم روی «پزشکی و دارو» ⇒ یک ردیف «مستقیم (پزشکی و دارو)».
        val medical = r.drills["expense:پزشکی و دارو"]!!
        assertEquals(listOf("مستقیم (پزشکی و دارو)" to 2_800_000L), medical.rows.map { it.name to it.amount })
        assertEquals(2, medical.rows.single().count)
        assertFalse(medical.rows.any { it.name == "دارو پدر" })
    }

    private companion object {
        val B26_TITLES = setOf("چک مسترد", "سند 18")

        /** B30: «تاریخ عنوان» ⇒ (علامت WebView، علامت Native). */
        val B30_SIGNS = mapOf(
            "1405/09/13 ملت" to (ExpenseIncomeRowSign.MINUS to ExpenseIncomeRowSign.PLUS),
            "1405/09/13 قرض به رضا" to (ExpenseIncomeRowSign.PLUS to ExpenseIncomeRowSign.NEUTRAL),
        )

        /** B30: شکلک جایگزین قلم بانک درآمد مرکب: «💸» WebView ⇒ «💰» پول ورودی. */
        val B30_ICONS = mapOf("1405/09/13 ملت" to ("💸" to "💰"))
    }
}

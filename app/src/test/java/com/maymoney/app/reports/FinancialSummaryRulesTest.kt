package com.maymoney.app.reports

import com.maymoney.app.domain.model.FinancialSummary
import com.maymoney.app.domain.model.FinancialSummaryChart
import com.maymoney.app.domain.model.FinancialSummaryPeriodKind
import com.maymoney.app.domain.model.FinancialSummarySelection
import com.maymoney.app.domain.model.FinancialSummarySelectionKind
import com.maymoney.app.domain.model.ReportDocument
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.usecase.ledger.LedgerBalanceCalculator
import com.maymoney.app.domain.usecase.ledger.TransactionSplitter
import com.maymoney.app.domain.usecase.reports.ReportCalendar
import com.maymoney.app.domain.usecase.reports.advanced.FinancialSummaryPickerRules
import com.maymoney.app.domain.usecase.reports.advanced.FinancialSummaryRules
import com.maymoney.app.reports.AdvancedReportsTestData.accounts
import com.maymoney.app.reports.AdvancedReportsTestData.documents
import com.maymoney.app.reports.AdvancedReportsTestData.refundSource
import com.maymoney.app.reports.AdvancedReportsTestData.transactions
import com.maymoney.app.reports.AdvancedReportsTestData.transactionsWithInvalid
import com.maymoney.app.data.mapper.json.LegacyJson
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
 * «خلاصه گزارش مالی» (`U9`) در برابر اجرای واقعی WebView (`/reports/financial-summary-reference.json`، ساختهٔ
 * `docs/references/item9/reference-summary.cjs`، امروز ۱۴۰۵/۰۹/۱۹، دادهٔ ساختگی): بازه‌ها و برچسب‌ها، جمع، صورتحساب، تفکیک،
 * مقایسه و متوسط برای سرگروه/معین/تفصیلی هزینه، درآمد، بانک و شخص؛ برگهٔ انتخاب حساب؛ و اصلاح‌های Native: تصمیم ۶ (D1،
 * کارمزد بانکی در هزینه)، تصمیم ۱ (چک لغوشده)، تصمیم ۴ (مبلغ غیرعددی، B3)، تصمیم ۵ (هفته از شنبه)، تصمیم ۷ (ستون‌ها و
 * دونات)، B17 (جست‌وجوی برگه)، B18 (قلم‌های بیرون از انتخاب در تفکیک)، B19 (اسفند کبیسه)، B20 (روزهای بازهٔ دلخواه).
 */
class FinancialSummaryRulesTest {
    private val fixture: JsonObject by lazy {
        val text = javaClass.getResourceAsStream("/reports/financial-summary-reference.json")!!.bufferedReader(Charsets.UTF_8).readText()
        LegacyJson.parseToJsonElement(text).jsonObject
    }
    private val today get() = fixture["today"]!!.jsonPrimitive.content

    private fun web(key: String): JsonObject = fixture["summaries"]!!.jsonObject[key]!!.jsonObject
    private fun s(o: JsonObject, key: String) = o[key]!!.jsonPrimitive.content

    /** «۱،۰۰۰ ریال» / «- ۱۰۰ ریال» / «+ ۱۰۰ ریال» / «↑ +۹ ریال» ⇒ Long علامت‌دار. */
    private fun money(text: String): Long {
        val negative = text.trim().startsWith("-") || text.contains("↓")
        val digits = ReportCalendar.latin(text.replace(Regex("[^۰-۹0-9]"), ""))
        val v = if (digits.isEmpty()) 0L else digits.toLong()
        return if (negative) -v else v
    }

    private val expense = FinancialSummaryRules.topGroup("expense")
    private fun account(name: String) = accounts.first { it.name == name }

    private fun summary(
        selection: FinancialSummarySelection,
        kind: FinancialSummaryPeriodKind = FinancialSummaryPeriodKind.THIS_MONTH,
        items: List<Transaction> = transactions,
        start: String = "",
        end: String = "",
    ): FinancialSummary = FinancialSummaryRules.summary(
        selection, FinancialSummaryRules.period(kind, today, start, end), documents(items), accounts, refundSource(items),
    )

    private val splitter = TransactionSplitter(accounts)

    /** کارمزد مثبت اسناد غیربرگشتی بازه (همان `feeAmount` که `Cs` به هزینه می‌افزاید). */
    private fun fees(docs: List<ReportDocument>, start: String, end: String): Long = docs.map { it.document }
        .filter { ReportCalendar.dateKey(it.date) in start..end && (it.feeAmount ?: 0L) > 0 }
        .sumOf { (it.feeAmount ?: 0L) * if (it.isReversal) -1 else 1 }

    /** ردیف‌های صورتحساب WebView: (عنوان، مبلغ علامت‌دار). */
    private fun webRows(o: JsonObject): List<Pair<String, Long>> = o["rows"]!!.jsonArray.map {
        val r = it.jsonObject
        s(r, "title") to money(s(r, "amount"))
    }

    @Test
    fun ownerDecision6FeesIncludedLikeTheSimpleReport() {
        // D1: WebView «کل هزینه‌ها» آذر = ۲۵٬۸۰۰٬۰۰۰، گزارش ساده = ۲۵٬۸۲۵٬۰۰۰؛ اختلاف دقیقاً کارمزدهای بانکی ماه.
        val d1 = fixture["d1"]!!.jsonObject
        val webSummary = money(s(d1, "summaryExpense"))
        val simple = money(s(d1, "simpleExpense"))
        assertEquals(25_800_000L, webSummary)
        assertEquals(25_825_000L, simple)
        val feeList = d1["fees"]!!.jsonArray.sumOf { it.jsonObject["fee"]!!.jsonPrimitive.content.toLong() }
        assertEquals(simple - webSummary, feeList)
        val native = summary(expense)
        assertEquals(simple, native.total)
        assertEquals(fees(documents(transactions), "1405/09/01", "1405/09/30"), native.total - webSummary)
        // WebView rule = expense − fee for every document (webViewExpense), Native = TransactionSplitter (fees included).
        val webRule = documents(transactions).map { it.document }
            .filter { ReportCalendar.dateKey(it.date) in "1405/09/01".."1405/09/30" }
            .sumOf { FinancialSummaryRules.webViewExpense(it, splitter) }
        assertEquals(webSummary, webRule)
    }

    @Test
    fun expenseMonthMatchesWebViewExceptFees() {
        val w = web("expenseMonth")
        val n = summary(expense)
        assertEquals("کل هزینه‌ها", n.selection.name)
        assertEquals(money(s(w, "balance")) + 25_000L, n.total)
        // every WebView row, in order, is a Native row with the same title and (for simple documents) the fee-less amount
        val nativeAsWeb = n.entries.mapNotNull { e ->
            val t = e.source.document
            if (t.isCompound) e.title.takeIf { it != "کارمزد بانکی" }?.let { it to e.amount }
            else FinancialSummaryRules.webViewExpense(t, splitter).takeIf { it != 0L }?.let { e.title to it }
        }
        assertEquals(webRows(w), nativeAsWeb)
        // the only extra rows are fee-only documents (returned/canceled checks, a transfer) and the compound fee
        val extra = n.entries.filter { e -> !e.source.document.isCompound && FinancialSummaryRules.webViewExpense(e.source.document, splitter) == 0L }
        assertEquals(listOf("سند 22", "سند 19 - قبض برق", "چک لغوشده - خوراک"), extra.map { it.title })
        assertEquals(listOf(7_000L, 10_000L, 1_000L), extra.map { it.amount })
        // reversal badges, struck rows, colours and the 188 marks are WebView's
        w["rows"]!!.jsonArray.forEach { r ->
            val o = r.jsonObject
            val e = n.entries.first { it.title == s(o, "title") }
            assertEquals(s(o, "icon"), FinancialSummaryRules.entryMark(e.title, accounts))
            assertEquals(o["reversal"]!!.jsonPrimitive.content.toBoolean(), e.isReversal)
            assertEquals(o["struck"]!!.jsonPrimitive.content.toBoolean(), e.isReversed)
            val tone = if (e.isReversal || e.amount < 0) "amber" else if (e.isIncome) "emerald" else "plain"
            assertEquals(s(o, "title"), s(o, "tone"), tone)
        }
        // compare card and average use the fee-inclusive totals
        assertEquals("ماه قبل", n.period.previousLabel)
        assertEquals(money(w["compare"]!!.jsonObject["previous"]!!.jsonArray[0].jsonPrimitive.content) + 2_000L, n.previousTotal)
        assertEquals(n.total - n.previousTotal, n.difference)
        assertEquals(30, n.period.daysCount)
        assertEquals(SimpleRound.round(n.total / 30.0), n.averageDaily)
        // mixed signs (refund of «فروش» −۱۰۰٬۰۰۰) ⇒ no donut, same message as WebView
        assertEquals(FinancialSummaryChart.ADJUSTMENTS, n.chart)
        assertTrue(s(w["overall"]!!.jsonObject, "message").startsWith("به‌دلیل تعدیلات اصلاحی"))
    }

    @Test
    fun expenseMonthSharesDropLegsOutsideTheSelection() {
        // B18: WebView puts the person leg «علی» (۵۰۰٬۰۰۰) of compound document 20 into «مقایسه جزیی» though it is not an expense.
        val w = web("expenseMonth")
        val webBars = w["detail"]!!.jsonObject["bars"]!!.jsonArray.map { it.jsonObject }
        assertTrue(webBars.any { s(it, "name") == "علی" })
        val n = summary(expense)
        assertFalse(n.shares.any { it.name == "علی" })
        val expected = webBars.filter { s(it, "name") != "علی" }.map { s(it, "name") to money(s(it, "tip").substringBefore("ریال")) } +
            ("کارمزد بانکی" to 25_000L)
        assertEquals(expected, n.bars.map { it.name to it.amount })
        assertEquals(listOf(58L, 18L, 11L, 7L, 3L, 3L, 1L, 0L), n.bars.map { it.percent })
        assertEquals(listOf(100L, 31L, 19L, 12L, 5L, 5L, 4L, 4L), n.barHeights)
        assertEquals(listOf(15_000_000L, 11_250_000L, 7_500_000L, 3_750_000L), n.axis)
        assertEquals(-100_000L, n.shares.first { it.name == "فروش" }.amount)
    }

    @Test
    fun incomeMonthMatchesWebView() {
        val w = web("incomeMonth")
        val n = summary(FinancialSummaryRules.topGroup("income"))
        assertEquals(money(s(w, "balance")), n.total)
        assertEquals(webRows(w), n.entries.map { it.title to it.amount })
        assertEquals(money(w["compare"]!!.jsonObject["previous"]!!.jsonArray[0].jsonPrimitive.content), n.previousTotal)
        assertEquals(money(s(w["average"]!!.jsonObject, "amount")), n.averageDaily)
        assertEquals(FinancialSummaryChart.DRAWN, n.chart)
        val legend = w["overall"]!!.jsonObject["legend"]!!.jsonArray.map { it.jsonPrimitive.content }
        assertEquals(legend.map { it.substringBefore(" ← ") }, n.shares.map { it.name })
        assertEquals(legend.map { money(it.substringAfter(")")) }, n.shares.map { it.amount })
        assertEquals(listOf(75L, 23L, 2L), n.shares.map { it.percent })
        assertEquals(listOf("۷۵/۴", "۲۲/۶"), n.shares.take(2).map { FinancialSummaryRules.slicePercent(it, n.total) })
        assertEquals(listOf(100L, 30L, 4L), n.barHeights)
        n.entries.forEach { assertEquals(it.title, it.amount > 0, it.isIncome) }
    }

    @Test
    fun parentAndTafsiliMatchWebView() {
        for ((key, selection) in listOf(
            "parentFood" to FinancialSummaryPickerRules.parent(account("خوراک")),
            "childBread" to FinancialSummaryPickerRules.tafsili(account("نان و لبنیات")),
            "parentTransport" to FinancialSummaryPickerRules.parent(account("حمل و نقل")),
            "incomeSales" to FinancialSummaryPickerRules.parent(account("فروش")),
        )) {
            val w = web(key)
            val n = summary(selection)
            assertEquals(key, s(w, "selection"), n.selection.name)
            assertEquals(key, money(s(w, "balance")), n.total)
            assertEquals(key, webRows(w), n.entries.map { it.title to it.amount })
            assertEquals(key, money(w["compare"]!!.jsonObject["previous"]!!.jsonArray[0].jsonPrimitive.content), n.previousTotal)
            val webBars = w["detail"]!!.jsonObject["bars"]!!.jsonArray.map { it.jsonObject }
                .map { s(it, "name") to money(s(it, "tip").substringBefore("ریال")) }
            // decision 7: shares ≤ 0 are not drawn (WebView draws «برگشت حمل» −۶۰۰٬۰۰۰ at 4%)
            assertEquals(key, webBars.filter { it.second > 0 }, n.bars.map { it.name to it.amount })
        }
        assertEquals(FinancialSummaryChart.EMPTY, summary(FinancialSummaryPickerRules.parent(account("حمل و نقل"))).chart)
        val transport = summary(FinancialSummaryPickerRules.parent(account("حمل و نقل")))
        assertTrue(transport.entries[0].isReversal)
        assertEquals("14", transport.entries[0].reversalOfDocNumber)
        assertTrue(transport.entries[1].isReversed)
    }

    /** جمع سهم‌های WebView (`webViewGrossParts`) اسناد بازه. */
    private fun webViewGross(selection: FinancialSummarySelection, start: String, end: String, items: List<Transaction> = transactions): Pair<List<Pair<String, Long>>, Long> {
        val docs = documents(items).filter { ReportCalendar.dateKey(it.document.date) in start..end }
        val sorted = com.maymoney.app.domain.usecase.home.JsArraySort.sorted(docs) { a, b -> com.maymoney.app.domain.usecase.home.TodayTransactionRules.compareKeysDesc(a.sortKey, b.sortKey) }
        val rows = sorted.flatMap { d ->
            val t = d.document
            val parts = FinancialSummaryRules.webViewGrossParts(t, selection, accounts)
            if (parts.isEmpty()) emptyList()
            else if (t.isCompound) parts.map { it.name to it.amount }
            else listOf(entryTitle(t) to parts.sumOf { it.amount })
        }
        return rows to rows.sumOf { it.second }
    }

    private fun entryTitle(t: com.maymoney.app.domain.model.LedgerDocument): String {
        val title = t.title?.takeIf { it.isNotEmpty() } ?: t.category?.takeIf { it.isNotEmpty() } ?: "سند مالی"
        return if (!t.category.isNullOrEmpty() && t.category != title) "$title - ${t.category}" else title
    }

    /** تغییر ماندهٔ دفترکل قفل‌شده ([LedgerBalanceCalculator]) حساب‌های [ids] از پیش از [start] تا پایان [end]. */
    private fun ledgerMovement(ids: List<String>, start: String, end: String, items: List<Transaction> = transactions): Long {
        val docs = documents(items).map { it.document }
        fun balance(until: (String) -> Boolean) = LedgerBalanceCalculator.balancesForAll(accounts, docs.filter { until(ReportCalendar.dateKey(it.date)) })
            .filter { it.accountId?.text in ids }.sumOf { it.balance }
        return balance { it <= end } - balance { it < start }
    }

    @Test
    fun bankAndPersonUseRawAmountsWithoutCanceledChecks() {
        // WebView's rule is kept as `webViewGrossParts` (B21) and still reproduces every WebView row and «مانده حساب» exactly.
        val w = web("bankGroup")
        val bank = FinancialSummaryRules.topGroup("bank")
        val (webViewRows, webViewTotal) = webViewGross(bank, "1405/09/01", "1405/09/30")
        assertEquals(webRows(w).map { (t, a) -> t to kotlin.math.abs(a) }, webViewRows.map { (t, a) -> t to kotlin.math.abs(a) })
        assertEquals(money(s(w, "balance")), webViewTotal)
        // owner rule 1: WebView counts the bounced (18), returned (19), refunded (107) and debtCanceled (105) checks in full (7 300 000).
        val canceled = setOf("سند 18 - خوراک", "سند 19 - قبض برق", "چک مسترد - حمل و نقل", "چک لغوشده - خوراک")
        assertEquals(7_300_000L, webViewRows.filter { it.first in canceled }.sumOf { it.second })
        val n = summary(bank)
        canceled.forEach { title -> assertTrue(title, n.entries.none { it.title == title && kotlin.math.abs(it.amount) >= 1_000_000L }) }
        assertEquals(money(s(web("bankMellat"), "balance")), webViewGross(FinancialSummaryPickerRules.tafsili(account("ملت")), "1405/09/01", "1405/09/30").second)
        val reza = FinancialSummaryPickerRules.tafsili(account("رضا"))
        assertEquals(webRows(web("personReza")), webViewGross(reza, "1405/09/01", "1405/09/30").first)
        assertEquals(money(s(web("personReza"), "balance")), webViewGross(reza, "1405/09/01", "1405/09/30").second)
        val nativeReza = summary(reza)
        assertEquals(listOf("قرض به رضا"), nativeReza.entries.map { it.title })
        assertEquals(listOf("قرض به رضا"), nativeReza.shares.map { it.name })
        // marks of the bank rows (188)
        web("bankGroup")["rows"]!!.jsonArray.map { it.jsonObject }.forEach { o ->
            assertEquals(s(o, "title"), s(o, "icon"), FinancialSummaryRules.entryMark(s(o, "title"), accounts))
        }
    }

    @Test
    fun ownerDecisionBalanceIsTheSignedMovementOfTheAccount() {
        // owner decision 2026-12-17 (B21): «مانده حساب» of bank/cash/person/other selections = inflow − outflow of that account in the
        // period, i.e. exactly the change of the locked ledger balance; WebView shows the gross sum of every amount touching the account.
        val month = "1405/09/01" to "1405/09/30"
        val previous = "1405/08/01" to "1405/08/30"
        val cases = listOf(
            FinancialSummaryPickerRules.tafsili(account("ملت")) to listOf("40"),
            FinancialSummaryPickerRules.tafsili(account("بانک ملی")) to listOf("41"),
            FinancialSummaryPickerRules.tafsili(account("رضا")) to listOf("42"),
            FinancialSummaryPickerRules.tafsili(account("صندوق")) to listOf("3"),
            FinancialSummaryRules.topGroup("bank") to listOf("40", "41"),
            FinancialSummaryRules.topGroup("person") to listOf("30", "42"),
            FinancialSummaryRules.topGroup("cash") to listOf("3"),
        )
        for ((selection, ids) in cases) {
            val n = summary(selection)
            assertEquals(selection.name, ledgerMovement(ids, month.first, month.second), n.total)
            assertEquals(selection.name, ledgerMovement(ids, previous.first, previous.second), n.previousTotal)
            assertEquals(selection.name, n.total, n.entries.sumOf { it.amount })
            n.entries.forEach { assertEquals(it.title, it.amount > 0, it.isIncome) }
        }
        val mellat = summary(FinancialSummaryPickerRules.tafsili(account("ملت")))
        val webMellat = money(s(web("bankMellat"), "balance"))
        assertEquals(104_804_000L, webMellat)
        assertTrue(mellat.total != webMellat)
        // outflows are negative, inflows positive (WebView: both positive)
        assertTrue(mellat.entries.any { it.amount < 0 } && mellat.entries.any { it.amount > 0 })
        // the loan to رضا leaves the bank (−) and enters the person account (+)
        val loan = mellat.entries.single { it.title == "قرض به رضا" }
        assertEquals(-3_000_000L, loan.amount)
        assertEquals(3_000_000L, summary(FinancialSummaryPickerRules.tafsili(account("رضا"))).entries.single().amount)
        // rule 1: a canceled check never moves the bank (only its fee does, as in the ledger)
        val canceled = setOf("سند 18 - خوراک", "سند 19 - قبض برق", "چک مسترد - حمل و نقل", "چک لغوشده - خوراک")
        mellat.entries.filter { it.title in canceled }.forEach { assertTrue(it.title, kotlin.math.abs(it.amount) < 100_000L) }
        // a transfer between two banks of the group nets to zero in «کل بانک‌ها»
        val bank = summary(FinancialSummaryRules.topGroup("bank"))
        assertEquals(mellat.total + summary(FinancialSummaryPickerRules.tafsili(account("بانک ملی"))).total, bank.total)
        // decision 7: mixed signs ⇒ no donut
        assertTrue(bank.chart != FinancialSummaryChart.DRAWN || bank.shares.all { it.amount > 0 })
        assertTrue(bank.bars.all { it.amount > 0 })
    }

    @Test
    fun ownerDecisionMovementFlagsAnInvalidAmountAndCountsZero() {
        val n = summary(FinancialSummaryPickerRules.tafsili(account("ملت")), items = transactionsWithInvalid)
        val clean = summary(FinancialSummaryPickerRules.tafsili(account("ملت")))
        assertEquals(clean.total, n.total)
        assertEquals(n.entries.count { it.invalidAmount }, n.invalidAmountCount)
    }

    @Test
    fun periodsMatchWebViewWithTheSaturdayWeek() {
        val cases = mapOf(
            "expense_today" to FinancialSummaryPeriodKind.TODAY, "expense_yesterday" to FinancialSummaryPeriodKind.YESTERDAY,
            "expense_lastMonth" to FinancialSummaryPeriodKind.LAST_MONTH, "expense_thisYear" to FinancialSummaryPeriodKind.THIS_YEAR,
            "expense_lastYear" to FinancialSummaryPeriodKind.LAST_YEAR, "expenseMonth" to FinancialSummaryPeriodKind.THIS_MONTH,
        )
        val docs = documents(transactions)
        for ((key, kind) in cases) {
            val w = web(key)
            val n = summary(expense, kind)
            assertEquals(key, s(w, "periodLabel"), n.period.label)
            assertEquals(key, money(s(w, "days")), n.period.daysCount.toLong())
            assertEquals(key, s(w["compare"]!!.jsonObject, "title"), "مقایسه با ${n.period.previousLabel}")
            assertEquals(key, money(s(w, "balance")) + fees(docs, n.period.start, n.period.end), n.total)
            val previous = money(w["compare"]!!.jsonObject["previous"]!!.jsonArray[0].jsonPrimitive.content)
            assertEquals(key, previous + fees(docs, n.period.previousStart, n.period.previousEnd), n.previousTotal)
        }
        assertEquals("آذر ۱۴۰۵", summary(expense).period.monthYear)
        assertEquals("آبان ۱۴۰۵", summary(expense, FinancialSummaryPeriodKind.LAST_MONTH).period.monthYear)
        assertEquals("سال ۱۴۰۵", summary(expense, FinancialSummaryPeriodKind.THIS_YEAR).period.monthYear)
        assertEquals("1405/09/19", summary(expense, FinancialSummaryPeriodKind.TODAY).period.subTo)
        // decision 5 (B7): WebView «این هفته» = 1405/09/13 (Friday) … today; Native = Saturday 1405/09/14 … today
        assertTrue(s(web("expense_thisWeek"), "periodSub").contains("۱۳ آذر"))
        val week = FinancialSummaryRules.period(FinancialSummaryPeriodKind.THIS_WEEK, today)
        assertEquals("1405/09/14" to "1405/09/19", week.start to week.end)
        assertEquals("1405/09/07" to "1405/09/13", week.previousStart to week.previousEnd)
        assertEquals(null, week.subTo)
        val last = FinancialSummaryRules.period(FinancialSummaryPeriodKind.LAST_WEEK, today)
        assertEquals("1405/09/07" to "1405/09/13", last.start to last.end)
        // same documents as WebView's 13…19 (nothing on the 13th) plus the transfer fee of 1405/09/14 (decision 6)
        assertEquals(money(s(web("expense_thisWeek"), "balance")) + fees(docs, week.start, week.end), summary(expense, FinancialSummaryPeriodKind.THIS_WEEK).total)
        // across a month boundary: today 1405/10/02 (Wednesday; 1405/09/30 is a Monday) ⇒ week from Saturday 1405/09/28
        assertEquals("1405/09/28", FinancialSummaryRules.period(FinancialSummaryPeriodKind.THIS_WEEK, "1405/10/02").start)
    }

    @Test
    fun customRangeUsesItsRealLength() {
        // B20: WebView «۳۰ روز» and the 30 days before the start for any range (here 1405/01/05 … 1405/01/15, 11 days)
        val w = web("expense_custom")
        assertEquals(30L, money(s(w, "days")))
        assertEquals(30, FinancialSummaryRules.webViewCustomDays())
        val p = FinancialSummaryRules.period(FinancialSummaryPeriodKind.CUSTOM, today, "1405/01/05", "1405/01/15")
        assertEquals(11, p.daysCount)
        assertEquals("1404/12/23" to "1405/01/04", p.previousStart to p.previousEnd)
        assertEquals("دوره مشابه قبل", p.previousLabel)
        val defaults = FinancialSummaryRules.period(FinancialSummaryPeriodKind.CUSTOM, today)
        assertEquals("1405/01/01" to "1405/09/19", defaults.start to defaults.end)
    }

    @Test
    fun esfandOfALeapYearHasThirtyDays() {
        // B19: WebView `K <= 11 ? 30 : 29` drops 1403/12/30 (1403 is a leap year)
        val p = FinancialSummaryRules.period(FinancialSummaryPeriodKind.THIS_MONTH, "1403/12/30")
        assertEquals("1403/12/01" to "1403/12/30", p.start to p.end)
        assertEquals(30, p.daysCount)
        val next = FinancialSummaryRules.period(FinancialSummaryPeriodKind.LAST_MONTH, "1404/01/10")
        assertEquals("1403/12/30", next.end)
        assertEquals(29, FinancialSummaryRules.period(FinancialSummaryPeriodKind.THIS_MONTH, "1404/12/05").daysCount)
    }

    @Test
    fun invalidAmountCountsZeroWithAFlag() {
        // owner rule 4 / B3: WebView turns the whole «مانده حساب» into «۰ ریال» (and «(NaN٪)» percentages)
        val w = web("invalidAmount")
        assertEquals(0L, money(s(w, "balance")))
        assertTrue(w["compare"]!!.jsonObject["percent"]!!.jsonPrimitive.content.contains("NaN"))
        val n = summary(expense, items = transactionsWithInvalid)
        assertEquals(25_825_000L, n.total)
        assertEquals(1, n.invalidAmountCount)
        val bad = n.entries.single { it.invalidAmount }
        assertEquals("مبلغ خراب - خوراک", bad.title)
        assertEquals(0L, bad.amount)
        assertEquals(webRows(w).size + 4, n.entries.size)
    }

    @Test
    fun drillAndBackToTop() {
        val food = FinancialSummaryRules.drillTo("خوراک", expense, accounts)!!
        assertEquals(FinancialSummarySelectionKind.PARENT_CATEGORY, food.kind)
        assertEquals("خوراک", food.name)
        assertNull(FinancialSummaryRules.drillTo("سایر سرفصل‌ها", expense, accounts))
        assertNull(FinancialSummaryRules.drillTo("خوراک", food, accounts))
        assertEquals("کل هزینه", FinancialSummaryRules.backToTop(food).name)
        assertEquals("کل درآمد", FinancialSummaryRules.backToTop(FinancialSummaryPickerRules.parent(account("فروش"))).name)
        assertEquals(summary(expense).total, summary(FinancialSummaryRules.backToTop(food)).total)
    }

    @Test
    fun pickerRowsMatchWebView() {
        val picker = fixture["picker"]!!.jsonObject
        for (group in FinancialSummaryPickerRules.groups) {
            val w = picker[group.label]!!.jsonObject
            assertEquals(FinancialSummaryPickerRules.TITLE, s(w, "title"))
            assertEquals(FinancialSummaryPickerRules.SUBTITLE, s(w, "subtitle"))
            assertEquals(group.label, "Σ ${FinancialSummaryPickerRules.topTitle(group.id)} سرگروه", s(w, "top"))
            assertEquals(group.label, FinancialSummaryPickerRules.heading(group.id), s(w, "heading"))
            val rows = FinancialSummaryPickerRules.rows(group.id, accounts, "")
            val expected = w["rows"]!!.jsonArray.map { r -> r.jsonObject["lines"]!!.jsonArray.map { it.jsonPrimitive.content } }
            assertEquals(group.label, expected, rows.map { listOfNotNull(it.picture, it.account.name, if (it.moeinBadge) "معین" else null, it.subtitle) })
        }
        val food = FinancialSummaryPickerRules.rows("expense", accounts, "").first { it.account.name == "خوراک" }
        val expanded = picker["expandedFood"]!!.jsonObject["rows"]!!.jsonArray[0].jsonObject["children"]!!.jsonArray
            .map { c -> c.jsonArray.map { it.jsonPrimitive.content } }
        assertEquals(expanded, food.children.map { listOf(it.picture, it.account.name, it.subtitle) })
        assertTrue(s(picker["topSelected"]!!.jsonObject, "footer").contains("کل هزینه‌ها"))
        // B17: WebView crashes on the first search letter (`code.includes` on an account without a code)
        assertTrue(picker["search:خو"]!!.jsonObject["crashed"]!!.jsonPrimitive.content.toBoolean())
        assertEquals(listOf("خوراک"), FinancialSummaryPickerRules.rows("expense", accounts, "خو").map { it.account.name })
        assertEquals(listOf("خوراک"), FinancialSummaryPickerRules.rows("expense", accounts, "لبنیات").map { it.account.name })
        assertEquals(listOf("ملت"), FinancialSummaryPickerRules.rows("bank", accounts, "1101").map { it.account.name })
        assertEquals(emptyList<String>(), FinancialSummaryPickerRules.rows("cash", accounts, "zz").map { it.account.name })
    }

    private object SimpleRound {
        fun round(x: Double): Long = kotlin.math.floor(x + 0.5).toLong()
    }
}

package com.maymoney.app.reports

import com.maymoney.app.domain.model.ReportChartMode
import com.maymoney.app.domain.model.ReportDateRange
import com.maymoney.app.domain.model.ReportDocument
import com.maymoney.app.domain.model.ReportDrillDown
import com.maymoney.app.domain.model.ReportPeriodType
import com.maymoney.app.domain.model.ReportSide
import com.maymoney.app.domain.model.SimpleReportSettings
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.repository.ReportsAdvancedRepository
import com.maymoney.app.domain.usecase.ledger.LedgerAccountsSource
import com.maymoney.app.domain.usecase.ledger.TransactionSplitter
import com.maymoney.app.domain.usecase.reports.GetReportDrillDownUseCase
import com.maymoney.app.domain.usecase.reports.ReportDrillDownRules
import com.maymoney.app.domain.usecase.reports.ReportPeriodRules
import com.maymoney.app.domain.usecase.reports.SimpleReportRules
import com.maymoney.app.reports.AdvancedReportsTestData.accounts
import com.maymoney.app.reports.AdvancedReportsTestData.b12Transactions
import com.maymoney.app.reports.AdvancedReportsTestData.documents
import com.maymoney.app.reports.AdvancedReportsTestData.fixture
import com.maymoney.app.reports.AdvancedReportsTestData.lastMoney
import com.maymoney.app.reports.AdvancedReportsTestData.money
import com.maymoney.app.reports.AdvancedReportsTestData.near
import com.maymoney.app.reports.AdvancedReportsTestData.obj
import com.maymoney.app.reports.AdvancedReportsTestData.percent
import com.maymoney.app.reports.AdvancedReportsTestData.refundSource
import com.maymoney.app.reports.AdvancedReportsTestData.rowMoney
import com.maymoney.app.reports.AdvancedReportsTestData.stringOrNull
import com.maymoney.app.reports.AdvancedReportsTestData.strings
import com.maymoney.app.reports.AdvancedReportsTestData.today
import com.maymoney.app.reports.AdvancedReportsTestData.transactions
import com.maymoney.app.reports.AdvancedReportsTestData.transactionsWithInvalid
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * «ریز سرفصل» (`sq`) در برابر اجرای واقعی WebView (`drillDowns` مرجع): برچسب دوره، جمع، اختلاف/میانگین، شمار و مبلغ ردیف‌ها به
 * ترتیب `Qr`، ارتفاع ستون‌های «مقایسه» و روزانه، در ماهانه/هفتگی/سالانه/روزانه/دلخواه و «دوره قبل/بعد»؛ و اصلاح‌های Native:
 * B12 (عضویت = ردیف گزارش ساده)، B13 (عنوان دورهٔ جاری)، B3/تصمیم ۴ (مبلغ غیرعددی)، تصمیم ۱ و ۲.
 */
class ReportDrillDownRulesTest {
    private val m09 = mapOf("periodType" to "monthly", "year" to "1405", "month" to "9", "activeTab" to "expense", "chartMode" to "compare", "breakdownView" to "list")

    private fun settings(state: Map<String, String>): SimpleReportSettings =
        ReportDrillDownRules.initial(ReportPeriodRules.initial(today) { key -> state[key.removePrefix("hesabno:simpleReports_")] })

    private fun drill(name: String, s: SimpleReportSettings, items: List<Transaction> = transactions): ReportDrillDown =
        ReportDrillDownRules.drillDown(name, s, ReportPeriodRules.period(s, today), documents(items), accounts, today, refundSource(items))

    private fun reference(scenario: String, state: String): JsonObject = obj(obj(fixture["drillDowns"])[scenario]).let { obj(it[state]) }

    /** همهٔ اعداد یک وضعیت WebView که Native همان را می‌دهد. */
    private fun verify(label: String, d: ReportDrillDown, e: JsonObject, rowsToo: Boolean = true) {
        assertEquals("$label period", stringOrNull(e["label"]), d.period.label)
        assertEquals("$label value", money(stringOrNull(e["amount"])!!), d.value)
        assertEquals("$label count", "${com.maymoney.app.domain.usecase.reports.ReportCalendar.fa(d.rows.size)} مورد", stringOrNull(e["count"]))
        if (rowsToo) {
            val rows = e["rows"]!!.jsonArray.map { strings(it) }
            assertEquals("$label row amounts", rows.map(::rowMoney), d.rows.map { it.amount })
            if (rows.isEmpty()) assertEquals(ReportDrillDownRules.EMPTY_TEXT, stringOrNull(e["empty"]))
        }
        val diff = stringOrNull(e["diffLine"])!!
        val columns = e["columns"]
        if (columns == null || columns is kotlinx.serialization.json.JsonNull) {
            val bars = strings(e["compare"]).filter { it.endsWith("%") }.map(::percent)
            val (prev, current, next) = ReportDrillDownRules.compareHeights(d)
            when {
                d.settings.periodType == ReportPeriodType.YEARLY -> {
                    assertEquals("$label yearly", "سال مالی ${com.maymoney.app.domain.usecase.reports.ReportCalendar.fa(d.settings.year)}", diff)
                    near("$label bar", bars.single(), current, 0.01)
                }
                d.period.previous == null -> near("$label bar", bars.single(), current, 0.01)
                else -> {
                    assertTrue(diff.startsWith("اختلاف با ${ReportPeriodRules.previousWord(d.settings.periodType)}"))
                    assertEquals("$label diff", kotlin.math.abs(d.difference), lastMoney(diff))
                    near("$label prev", bars[0], prev, 0.01); near("$label current", bars[1], current, 0.01); near("$label next", bars[2], next, 0.01)
                }
            }
        } else {
            assertEquals("$label average", d.averageDaily, lastMoney(diff))
            val heights = strings(columns).map(::percent)
            assertEquals("$label columns", heights.size, d.days.size)
            heights.forEachIndexed { i, h -> near("$label column $i", h, SimpleReportRules.dayHeight(d.days[i].amount, d.maxDayAmount), 0.01) }
        }
    }

    @Test
    fun monthlyDrillDownMatchesWebViewWithNavigationAndDailyChart() {
        val s = settings(m09)
        assertEquals(ReportChartMode.COMPARE, s.chartMode)
        val open = drill("خوراک", s)
        verify("open", open, reference("expenseFood", "open"))
        verify("daily", drill("خوراک", ReportPeriodRules.selectChartMode(s, ReportChartMode.DAILY)), reference("expenseFood", "daily"))
        val previous = ReportPeriodRules.previous(s, today)
        verify("previous", drill("خوراک", previous), reference("expenseFood", "previous"))
        verify("next", drill("خوراک", ReportPeriodRules.next(previous, today)), reference("expenseFood", "next"))
        assertEquals(listOf("29", "20", "11"), open.rows.map { it.source.document.documentNumber!!.text })
        assertEquals(1_370_000L, open.value)
        assertEquals(456_667L, open.averageDaily)
    }

    @Test
    fun incomeWeeklyYearlyDailyAndCustomPeriodsMatchWebView() {
        val income = settings(m09 + ("activeTab" to "income"))
        verify("salary", drill("حقوق", income), reference("incomeSalary", "open"))
        verify("salary daily", drill("حقوق", ReportPeriodRules.selectChartMode(income, ReportChartMode.DAILY)), reference("incomeSalary", "daily"))
        // درآمد «فروش»: رسید برگشت وجه ۱۰۸ (سند اصلی درآمدی ⇒ گروه نامعلوم ⇒ هزینه را کم می‌کند، مثل `Cs` هسته) در طرف درآمد
        // سهمی ندارد؛ WebView آن را با «۰ ریال» فهرست می‌کند (B12)، Native نه.
        val sales = drill("فروش", income)
        val salesRef = reference("incomeSales", "open")
        assertEquals(money(stringOrNull(salesRef["amount"])!!), sales.value)
        val webRows = salesRef["rows"]!!.jsonArray.map { strings(it) }
        assertEquals(5, webRows.size)
        assertTrue(webRows.any { rowMoney(it) == 0L && it.contains("برگشت وجه فروش") })
        assertEquals(webRows.map(::rowMoney).filter { it != 0L }, sales.rows.map { it.amount })

        val weekly = settings(m09 + ("periodType" to "weekly") + ("currentDateStr" to "1405/09/19"))
        verify("weekly", drill("تاکسی اینترنتی", weekly), reference("expenseWeekly", "open"))
        verify("weekly daily", drill("تاکسی اینترنتی", ReportPeriodRules.selectChartMode(weekly, ReportChartMode.DAILY)), reference("expenseWeekly", "daily"))

        val yearly = settings(m09 + ("periodType" to "yearly"))
        verify("yearly", drill("اجاره خانه", yearly), reference("expenseYearly", "open"))
        val yearlyMonthly = ReportPeriodRules.selectChartMode(yearly, ReportChartMode.DAILY)
        verify("yearly monthly", drill("اجاره خانه", yearlyMonthly), reference("expenseYearly", "monthly"))
        verify("yearly previous", drill("اجاره خانه", ReportPeriodRules.previous(yearlyMonthly, today)), reference("expenseYearly", "previous"))
        assertEquals(15_000_000L, drill("اجاره خانه", yearlyMonthly).averageDaily) // ۴۵ میلیون / ۳ ماه مثبت

        val s = settings(m09)
        val dailyType = ReportPeriodRules.selectType(s, ReportPeriodType.DAILY)
        verify("daily type", drill("خوراک", dailyType), reference("expenseDailyType", "daily"))
        verify("daily type previous", drill("خوراک", ReportPeriodRules.previous(dailyType, today)), reference("expenseDailyType", "previous"))
        val custom = ReportPeriodRules.selectType(s, ReportPeriodType.CUSTOM, ReportDateRange("1405/09/03", "1405/09/15"))
        verify("custom", drill("خوراک", custom), reference("expenseCustom", "custom"))
    }

    /**
     * B13: عنوان «هزینه آبان ۱۴۰۵» پس از «دوره قبل». WebView همان عنوان اول («هزینه آذر ۱۴۰۵») را نگه می‌دارد، چون لایه‌ای
     * گره متن React را جایگزین کرده است؛ Native همیشه دورهٔ جاری را می‌نویسد.
     */
    @Test
    fun b13CaptionFollowsTheCurrentPeriod() {
        val s = settings(m09)
        assertEquals("هزینه آذر ۱۴۰۵", stringOrNull(reference("expenseFood", "open")["caption"]))
        assertEquals("هزینه آذر ۱۴۰۵", drill("خوراک", s).caption)
        // WebView (سند): عنوان کهنه پس از تغییر دوره.
        assertEquals("هزینه آذر ۱۴۰۵", stringOrNull(reference("expenseFood", "previous")["caption"]))
        assertEquals("هزینه آذر ۱۴۰۵", stringOrNull(reference("expenseDailyType", "daily")["caption"]))
        assertEquals("هزینه آذر ۱۴۰۵", stringOrNull(reference("expenseCustom", "custom")["caption"]))
        assertEquals("هزینه آبان ۱۴۰۵", drill("خوراک", ReportPeriodRules.previous(s, today)).caption)
        assertEquals("هزینه ۱۹ آذر ۱۴۰۵", drill("خوراک", ReportPeriodRules.selectType(s, ReportPeriodType.DAILY)).caption)
        assertEquals("هزینه ۰۹/۰۳ تا ۰۹/۱۵", drill("خوراک", ReportPeriodRules.selectType(s, ReportPeriodType.CUSTOM, ReportDateRange("1405/09/03", "1405/09/15"))).caption)
        assertEquals("درآمد آذر ۱۴۰۵", drill("حقوق", settings(m09 + ("activeTab" to "income"))).caption)
    }

    /** B3/تصمیم ۴ و ۷: سند ۱۰۹ (`amount: "abc"`) در جمع ۰ است و در فهرست با پرچم «مبلغ نامعتبر» می‌ماند. */
    @Test
    fun ownerDecision4InvalidAmountCountsZeroAndIsFlagged() {
        val e = reference("invalidAmount", "open")
        // WebView (سند): جمع کل NaN و «۰ ریال».
        assertEquals("۰ ریال", stringOrNull(e["amount"]))
        val webRows = e["rows"]!!.jsonArray.map { strings(it) }
        assertEquals(4, webRows.size)
        val d = drill("خوراک", settings(m09), transactionsWithInvalid)
        assertEquals(1_370_000L, d.value)
        assertEquals(4, d.rows.size)
        assertEquals(webRows.map(::rowMoney), d.rows.map { it.amount })
        val invalid = d.rows.single { it.invalidAmount }
        assertEquals("109", invalid.source.document.documentNumber!!.text)
        assertEquals(0L, invalid.amount)
        assertEquals(1, d.invalidAmountCount)
        // ستون روز ۱۲ فقط سند مرکب ۲۰ را دارد.
        assertEquals(500_000L, d.days.single { it.dateKey == "1405/09/12" }.amount)
        // گزارش ساده هم همان ۱٬۳۷۰٬۰۰۰ را برای ردیف «خوراک» دارد.
        val docs = documents(transactionsWithInvalid).map { it.document }
        val report = SimpleReportRules.report(settings(m09), ReportPeriodRules.period(settings(m09), today), docs, accounts, today, refundSource(transactionsWithInvalid))
        assertEquals(1_370_000L, report.categories.single { it.name == "خوراک" }.total)
    }

    private val b12Cases = listOf(
        Triple("b12IncomeBank", "ملت", ReportSide.INCOME),
        Triple("b12ExpenseDestination", "پارکینگ", ReportSide.EXPENSE),
        Triple("b12ExpenseOther", "سایر هزینه‌ها", ReportSide.EXPENSE),
        Triple("b12ExpenseBankFee", "کارمزد بانکی", ReportSide.EXPENSE),
        Triple("b12ExpenseFeeAccount", "هزینه کارمزد و بهره", ReportSide.EXPENSE),
        Triple("b12ExpenseFood", "خوراک", ReportSide.EXPENSE),
    )

    /** ردیف‌های گزارش ساده در مرجع WebView: نام ⇒ مبلغ. */
    private fun simpleRows(key: String): Map<String, Long> {
        val lines = strings(obj(fixture["simpleRows"])[key]).drop(1)
        val out = LinkedHashMap<String, Long>()
        var i = 0
        while (i < lines.size) {
            if (lines[i].startsWith("%") || lines[i].startsWith("<") || lines[i].endsWith("ریال") || lines[i].length <= 2 && !lines[i][0].isLetter()) { i++; continue }
            val amount = lines.drop(i + 1).first { it.endsWith("ریال") }
            out[lines[i]] = money(amount)
            i += 3
        }
        return out
    }

    /**
     * B12 ثابت شد: در WebView «ریز سرفصل» یک ردیف جمع دیگری از خود ردیف نشان می‌دهد (دستهٔ دیگر با همان
     * `account`/`destinationAccount`، ردیف «سایر هزینه‌ها» خالی، هر دو نام کارمزد، کل اصل سند مرکب برای دسته، سند با «۰»).
     * Native دقیقاً سهم همان ردیف را می‌دهد.
     */
    @Test
    fun b12DrillDownTotalEqualsTheRowItCameFrom() {
        val expenseRows = simpleRows("b12Expense")
        val incomeRows = simpleRows("b12Income")
        val splitter = TransactionSplitter(accounts)
        val docs = documents(b12Transactions)
        for ((scenario, name, side) in b12Cases) {
            val e = reference(scenario, "open")
            val s = settings(m09 + ("month" to "8") + ("activeTab" to side.raw))
            val period = ReportPeriodRules.period(s, today)
            val webAmount = money(stringOrNull(e["amount"])!!)
            val webRows = e["rows"]!!.jsonArray.map { strings(it) }
            // پیاده‌سازی مستند WebView همان عدد و همان ردیف‌ها را می‌دهد.
            val web = ReportDrillDownRules.webViewRows(name, side == ReportSide.EXPENSE, docs, period.range, splitter)
            assertEquals("$scenario webView rows", webRows.map(::rowMoney), web.map { it.amount })
            assertEquals("$scenario webView total", webAmount, web.sumOf { it.amount })
            // Native: جمع = مبلغ ردیف گزارش ساده.
            val rowAmount = (if (side == ReportSide.EXPENSE) expenseRows else incomeRows).getValue(name)
            val native = drill(name, s, b12Transactions)
            assertEquals("$scenario native = row", rowAmount, native.value)
            assertTrue("$scenario differs in WebView", webAmount != rowAmount)
            assertTrue("$scenario no zero rows", native.rows.all { it.amount != 0L || it.invalidAmount })
        }
        assertEquals(listOf("201"), drill("ملت", settings(m09 + ("month" to "8") + ("activeTab" to "income")), b12Transactions).rows.map { it.source.document.id!!.text })
        assertEquals(listOf("205"), drill("سایر هزینه‌ها", settings(m09 + ("month" to "8")), b12Transactions).rows.map { it.source.document.id!!.text })
    }

    /** برای هر ردیف گزارش ساده (هر دو طرف، ماه مرجع و ماه B12) جمع «ریز سرفصل» همان مبلغ ردیف است. */
    @Test
    fun everySimpleReportRowOpensADrillDownWithTheSameTotal() {
        for ((items, month) in listOf(transactions to "9", b12Transactions to "8", transactionsWithInvalid to "9")) {
            for (side in listOf("expense", "income")) {
                val s = settings(m09 + ("month" to month) + ("activeTab" to side))
                val period = ReportPeriodRules.period(s, today)
                val report = SimpleReportRules.report(s, period, documents(items).map { it.document }, accounts, today, refundSource(items))
                assertTrue(report.categories.isNotEmpty())
                for (row in report.categories) {
                    val d = drill(row.name, s, items)
                    assertEquals("$month/$side ${row.name}", row.total, d.value)
                    assertTrue(d.rows.isNotEmpty())
                }
            }
        }
    }

    /** تصمیم ۱: چک لغوشدهٔ ۱۰۵ (`debtCanceled`، در جریان) فقط کارمزدش را در ردیف «کارمزد بانکی» دارد، نه در «خوراک». */
    @Test
    fun ownerDecision1CanceledCheckKeepsOnlyItsFee() {
        val s = settings(m09)
        assertFalse(drill("خوراک", s).rows.any { it.source.document.id!!.text == "105" })
        val fee = drill("کارمزد بانکی", s).rows.single { it.source.document.id!!.text == "105" }
        assertEquals(1_000L, fee.amount)
    }

    /**
     * تصمیم ۲ (B11): رسید برگشت وجه بی‌`refundCategoryGroup` گروه را از سند هزینهٔ اصلی می‌گیرد. اگر سند اصلی ۲۵ («اصلاح حقوق»،
     * هزینه با دستهٔ درآمدی «حقوق») رسید داشته باشد، WebView (`Cs` بی‌فهرست) هزینهٔ «حقوق» را کم می‌کند و Native درآمد «حقوق» را
     * زیاد. (سند اصلی درآمدی مثل ۱۰۸ ⇒ ۲۶ را `REFUND_SOURCE_CATEGORY` مثل هسته پیدا نمی‌کند و هر دو هزینه را کم می‌کنند.)
     */
    @Test
    fun ownerDecision2RefundOfAnIncomeCategoryExpense() {
        val refund = transactions.first { it.id?.text == "108" }.copy(
            id = com.maymoney.app.domain.model.LegacyId("301", true), documentNumber = com.maymoney.app.domain.model.LegacyId("301", true),
            title = "برگشت اصلاح", amount = 30_000L, date = "1405/09/18", category = "حقوق", reversalOfDocNumber = com.maymoney.app.domain.model.LegacyId("25", true),
        )
        val items = transactions + refund.copy(position = transactions.size)
        val income = settings(m09 + ("activeTab" to "income"))
        val native = drill("حقوق", income, items)
        assertEquals(44_870_000L + 30_000L, native.value)
        val webView = ReportDrillDownRules.webViewRows("حقوق", false, documents(items), ReportPeriodRules.period(income, today).range, TransactionSplitter(accounts))
        assertEquals(44_870_000L, webView.sumOf { it.amount })
        assertTrue(webView.any { it.source.document.id!!.text == "301" && it.amount == 0L })
    }

    private class FakeRepository(private val items: List<Transaction>) : ReportsAdvancedRepository {
        val ranges = mutableListOf<Pair<String, String>>()
        val refunds = mutableListOf<String>()
        val keys = mutableListOf<String>()
        override suspend fun documentsBetween(fromDate: String, toDate: String): List<ReportDocument> {
            ranges += fromDate to toDate
            return documents(items).filter { (it.document.date ?: "") in fromDate..toDate }
        }
        override suspend fun refundSourceCategory(documentNumber: String): String? { refunds += documentNumber; return refundSource(items)(documentNumber) }
        override suspend fun storedValue(key: String): String? { keys += key; return null }
    }

    private class FakeAccounts : com.maymoney.app.domain.repository.AccountRepository {
        override suspend fun getAll() = error("not used")
        override suspend fun replaceAll(items: List<com.maymoney.app.domain.model.Account>) = error("read-only")
        override suspend fun count() = accounts.size
        override suspend fun getBySource(sourceKey: String) = accounts.filter { it.sourceKey == sourceKey }
    }

    /** use case: یک خواندن محدود «دوره قبل تا دوره بعد»، جست‌وجوی سند اصلی فقط برای رسیدهای بی‌گروه، بدون خواندن کلید. */
    @Test
    fun useCaseReadsOneBoundedRangeAndNothingElse() = runBlocking {
        val repo = FakeRepository(transactions)
        val useCase = GetReportDrillDownUseCase(repo, LedgerAccountsSource(FakeAccounts()))
        val s = useCase.initial(ReportPeriodRules.initial(today) { key -> m09[key.removePrefix("hesabno:simpleReports_")] }.copy(chartMode = ReportChartMode.DAILY))
        assertEquals(ReportChartMode.COMPARE, s.chartMode)
        val d = useCase("خوراک", s, today)
        assertEquals(listOf("1405/08/01" to "1405/10/30"), repo.ranges)
        assertEquals(listOf("16", "26"), repo.refunds.sorted())
        assertTrue(repo.keys.isEmpty())
        assertEquals(drill("خوراک", s), d)
    }
}

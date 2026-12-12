package com.maymoney.app.reports

import com.maymoney.app.data.mapper.AccountJsonMapper
import com.maymoney.app.data.mapper.LedgerDocumentMapper
import com.maymoney.app.data.mapper.TransactionJsonMapper
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.ReportBreakdownView
import com.maymoney.app.domain.model.ReportChartMode
import com.maymoney.app.domain.model.ReportDateRange
import com.maymoney.app.domain.model.ReportPeriodType
import com.maymoney.app.domain.model.ReportSide
import com.maymoney.app.domain.model.SimpleReport
import com.maymoney.app.domain.model.StoredValue
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.model.TransactionSortKey
import com.maymoney.app.domain.repository.AccountRepository
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.repository.TransactionRepository
import com.maymoney.app.domain.usecase.ledger.LedgerAccountsSource
import com.maymoney.app.domain.usecase.reports.GetSimpleReportUseCase
import com.maymoney.app.domain.usecase.reports.ReportCalendar
import com.maymoney.app.domain.usecase.reports.ReportCategoryMetaRules
import com.maymoney.app.domain.usecase.reports.ReportPeriodRules
import com.maymoney.app.domain.usecase.reports.SimpleReportRules
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * گزارش سادهٔ «گزارش‌ها» در برابر اجرای واقعی صفحهٔ WebView (`/reports/simple-reports-reference.json`: Chromium ۳۹۳px،
 * ۳۳ سند در اسفند ۱۴۰۴ تا دی ۱۴۰۵ با کارمزد، انتقال، سند مرکب هزینه/درآمد، برگشتی، رسید برگشت وجه، چک برگشتی
 * «bounced» و «returned»، دستهٔ شخص، دستهٔ درآمدی در سند هزینه و دستهٔ ناموجود) در ۱۹ نما: ماهانه/هفتگی/سالانه/روزانه/
 * دلخواه، هزینه و درآمد، «مقایسه» و «روزانه/ماهانه»، فهرست و نمودار دایره‌ای. برچسب دوره، جمع، اختلاف و رنگ آن،
 * میانگین، نوار سهم، ارتفاع ستون‌ها، برچسب‌های محور، ردیف‌های تفکیک (نام، درصد، مبلغ، پهنا، رنگ) و برش‌های دایره‌ای.
 */
class SimpleReportRulesTest {
    private val fixture: JsonObject by lazy {
        val text = javaClass.getResourceAsStream("/reports/simple-reports-reference.json")!!.bufferedReader(Charsets.UTF_8).readText()
        LegacyJson.parseToJsonElement(text).jsonObject
    }
    private val transactions: List<Transaction> by lazy {
        fixture["transactions"]!!.jsonArray.mapIndexed { i, o -> TransactionJsonMapper.fromJson(o.jsonObject, i) }
    }
    private val accounts: List<Account> by lazy {
        fixture["accounts"]!!.jsonArray.mapIndexed { i, o -> AccountJsonMapper.fromJson(o.jsonObject, i) }
    }
    private val today: String get() = fixture["today"]!!.jsonPrimitive.content

    private class FakeTransactions(private val items: List<Transaction>) : TransactionRepository {
        val ranges = mutableListOf<Pair<String, String>>()
        override suspend fun getAll(): List<Transaction> = error("reports must never load every document")
        override suspend fun replaceAll(items: List<Transaction>) = error("read-only")
        override suspend fun count() = items.size
        override suspend fun getBetweenDates(fromDate: String, toDate: String): List<Transaction> {
            ranges += fromDate to toDate
            return items.filter { (it.date ?: "") >= fromDate && (it.date ?: "") <= toDate }
        }
        override suspend fun getWithEmbeddedCheck() = error("not used")
        override suspend fun findFirstNonReversalByDocumentKey(key: String) = error("not used")
        override suspend fun getSortKeys(): List<TransactionSortKey> = error("not used")
        override suspend fun getByPositions(positions: List<Int>): List<Transaction> = error("not used")
    }

    private class FakeAccounts(private val items: List<Account>) : AccountRepository {
        override suspend fun getAll() = items
        override suspend fun replaceAll(items: List<Account>) = error("read-only")
        override suspend fun count() = items.size
        override suspend fun getBySource(sourceKey: String) = items.filter { it.sourceKey == sourceKey }
    }

    private class FakeStored(private val values: Map<String, String>) : StoredValueRepository {
        var writes = 0
        override suspend fun get(storageKey: String) = values[storageKey]?.let { StoredValue(storageKey, it) }
        override suspend fun getAll() = values.map { StoredValue(it.key, it.value) }
        override suspend fun save(value: StoredValue) { writes++ }
    }


    /** فقط `refundSourceCategory` (همان `LedgerSql.REFUND_SOURCE_CATEGORY`: اولین سند هزینهٔ غیربرگشتی با آن شماره). */
    private class RefundLedger(private val items: List<Transaction>) : com.maymoney.app.domain.repository.LedgerRepository {
        val asked = mutableListOf<String>()
        override suspend fun balanceAggregates(): com.maymoney.app.domain.model.LedgerBalanceAggregates = error("not used")
        override suspend fun splitAggregates(fromDate: String?, toDate: String?): com.maymoney.app.domain.model.LedgerSplitAggregates = error("not used")
        override suspend fun referencedNames(): List<String> = error("not used")
        override suspend fun documentsReferencing(
            rawNames: Collection<String>,
            includeCheckDocuments: Boolean,
            includePositiveFeeDocuments: Boolean,
        ): List<com.maymoney.app.domain.model.LedgerDocument> = error("not used")
        override suspend fun refundSourceCategory(documentNumber: String): String? {
            asked += documentNumber
            return items.firstOrNull { it.isReversal != true && it.type == "expense" && (it.documentNumber?.text ?: it.id?.text) == documentNumber }?.category
        }
    }

    private fun stateOf(view: String): Map<String, String> =
        fixture["views"]!!.jsonObject[view]!!.jsonObject["state"]!!.jsonObject
            .mapKeys { "hesabno:simpleReports_${it.key}" }.mapValues { it.value.jsonPrimitive.content }

    private fun result(view: String): JsonObject = fixture["views"]!!.jsonObject[view]!!.jsonObject["result"]!!.jsonObject

    private fun compute(view: String): Pair<SimpleReport, FakeTransactions> = runBlocking {
        val repo = FakeTransactions(transactions)
        val stored = FakeStored(stateOf(view))
        // رسید برگشت وجه مرجع (سند ۱۷) سند اصلی هزینه‌ای دارد، پس جست‌وجوی Native (تصمیم ۲) همان نتیجهٔ WebView را می‌دهد.
        val useCase = GetSimpleReportUseCase(
            repo, LedgerAccountsSource(FakeAccounts(accounts)), stored, LedgerDocumentMapper::fromTransaction, RefundLedger(transactions),
        )
        val settings = useCase.settings(today)
        val report = useCase(settings, today)
        assertEquals("no writes", 0, stored.writes)
        report to repo
    }

    private fun money(text: String): Long {
        val latin = ReportCalendar.latin(text.replace("ریال", "").replace("،", "").trim())
        return latin.toLong()
    }

    private fun percent(text: String): Double = text.removeSuffix("%").toDouble()

    private fun near(message: String, expected: Double, actual: Double, tolerance: Double = 1e-3) =
        assertTrue("$message: expected $expected got $actual", abs(expected - actual) <= tolerance * maxOf(1.0, abs(expected)))

    private fun rgb(hex: String): String {
        val v = hex.removePrefix("#").toInt(16)
        return "rgb(${v shr 16 and 255}, ${v shr 8 and 255}, ${v and 255})"
    }

    private val views: List<String> by lazy { fixture["views"]!!.jsonObject.keys.toList() }

    /**
     * تصمیم صاحب پروژه (۱۴۰۵/۰۹/۲۰، سؤال ۲): رسید برگشت وجه بی‌`refundCategoryGroup` گروه را از سند اصلی می‌گیرد.
     * اگر سند اصلی (۱۶) دستهٔ درآمدی «فروش» داشته باشد، WebView `rq` (بدون جست‌وجو) هزینهٔ ماه را ۲۰۰٬۰۰۰ کم می‌کند
     * ولی Native مثل خانه آن را درآمد می‌شمارد.
     */
    @Test
    fun ownerDecision2RefundReceiptLooksUpTheOriginalDocument() = runBlocking {
        val changed = transactions.map { if (it.documentNumber?.text == "16") it.copy(category = "فروش") else it }
        val docs = changed.map(LedgerDocumentMapper::fromTransaction)
        val refund = docs.single { it.isRefundReceipt }
        val splitter = com.maymoney.app.domain.usecase.ledger.TransactionSplitter(accounts)
        // رفتار WebView (سند): بدون فهرست اسناد.
        val webView = SimpleReportRules.split(refund, splitter)
        assertEquals(0L, webView.income)
        assertEquals(-200_000L, webView.expense)
        val native = SimpleReportRules.split(refund, splitter) { if (it == "16") "فروش" else null }
        assertEquals(200_000L, native.income)
        assertEquals(0L, native.expense)

        val ledger = RefundLedger(changed)
        val repo = FakeTransactions(changed)
        val stored = FakeStored(stateOf("m09-inc"))
        val useCase = GetSimpleReportUseCase(repo, LedgerAccountsSource(FakeAccounts(accounts)), stored, LedgerDocumentMapper::fromTransaction, ledger)
        val nativeReport = useCase(useCase.settings(today), today)
        val webViewReport = SimpleReportRules.report(nativeReport.settings, nativeReport.period, repo.getBetweenDates("1405/08/01", "1405/10/30").map(LedgerDocumentMapper::fromTransaction), accounts, today)
        assertEquals(listOf("16"), ledger.asked)
        assertEquals(webViewReport.current.income + 200_000L, nativeReport.current.income)
        assertEquals(webViewReport.current.expense + 200_000L, nativeReport.current.expense)
        assertEquals(0, stored.writes)
    }

    /** تصمیم سؤال ۷: جمع تفکیک ≤ ۰ ⇒ درصد و نمودار پنهان (مرجع WebView «%۱۰۰.۰» و دایرهٔ کامل را به‌عنوان سند نگه می‌دارد). */
    @Test
    fun ownerDecision7SharesHiddenWhenTotalIsNotPositive() {
        val (daily, _) = compute("d-inc-chart")
        assertEquals(listOf(-130_000L), daily.categories.map { it.total })
        assertEquals("%۱۰۰.۰", SimpleReportRules.percentText(daily.categories[0].percentage)) // WebView
        assertTrue(SimpleReportRules.donut(daily.categories).single().fullCircle) // WebView
        assertEquals(false, daily.sharesVisible)
        assertEquals(true, compute("m09-exp").first.sharesVisible)
        assertEquals(false, compute("d-exp").first.sharesVisible) // بی‌ردیف
        assertEquals(false, SimpleReportRules.sharesVisible(emptyList(), 100))
    }

    @Test
    fun everyViewMatchesTheWebViewReference() {
        assertTrue(views.size >= 19)
        for (view in views) verify(view)
    }

    private fun verify(view: String) {
        val (r, repo) = compute(view)
        val e = result(view)
        val s = r.settings
        val side = if (s.side == ReportSide.EXPENSE) "هزینه" else "درآمد"
        assertEquals("$view period", e["period"]!!.jsonPrimitive.content, r.period.label)
        val summary = e["summary"]!!.jsonArray.map { it.jsonPrimitive.content }
        assertEquals("$view caption", "$side ${r.period.label}", summary[0])
        assertEquals("$view value", money(summary[1]), r.value)
        val classes = e["summaryCls"]!!.jsonArray.map { it.jsonPrimitive.content }.joinToString(" | ")
        if (s.chartMode == ReportChartMode.COMPARE) {
            if (s.periodType == ReportPeriodType.YEARLY) {
                assertEquals("$view fiscal", "سال مالی ${ReportCalendar.fa(s.year)}", summary[2])
            } else {
                val prefix = "اختلاف با ${ReportPeriodRules.previousWord(s.periodType)} "
                assertTrue("$view diff caption ${summary[2]}", summary[2].startsWith(prefix))
                assertEquals("$view diff", money(summary[2].removePrefix(prefix)), abs(r.difference))
                val icon = when {
                    r.difference < 0 -> "arrow-down-right text-emerald-400"
                    r.difference > 0 -> "arrow-up-right text-amber-400"
                    else -> "arrow-left-right text-stone-400"
                }
                assertTrue("$view icon $classes", classes.contains(icon))
                val good = if (s.side == ReportSide.EXPENSE) r.difference <= 0 else r.difference >= 0
                val color = if (good) "text-emerald-400" else if (s.side == ReportSide.EXPENSE) "text-amber-400" else "text-rose-400"
                assertTrue("$view diff color $classes", classes.endsWith("font-black font-mono $color"))
            }
        } else {
            val unit = if (s.periodType == ReportPeriodType.YEARLY) "ماهانه" else "روزانه"
            val prefix = "میانگین $side $unit "
            assertTrue("$view average caption ${summary[2]}", summary[2].startsWith(prefix))
            assertEquals("$view average", money(summary[2].removePrefix(prefix)), r.average)
        }
        val share = e["share"]!!.jsonArray.map { percent(it.jsonPrimitive.content) }
        near("$view expense share", share[0], r.expenseShare)
        near("$view income share", share[1], r.incomeShare)

        val bars = e["bars"]!!.jsonArray.map { it.jsonObject }
        if (s.chartMode == ReportChartMode.COMPARE) {
            val (prev, cur, next) = SimpleReportRules.compareHeights(r)
            val expected = if (s.periodType == ReportPeriodType.YEARLY) listOf(cur)
            else listOfNotNull(prev.takeIf { r.period.previousName.isNotEmpty() }, cur, next.takeIf { r.period.nextName.isNotEmpty() })
            assertEquals("$view compare bars", expected.size, bars.size)
            expected.forEachIndexed { i, h -> near("$view bar $i", percent(bars[i]["h"]!!.jsonPrimitive.content), h) }
            val center = if (s.periodType == ReportPeriodType.MONTHLY) ReportCalendar.monthName(s.month) else r.period.label
            val axis = if (s.periodType == ReportPeriodType.YEARLY) center
            else listOf(r.period.previousName, center, r.period.nextName).filter { it.isNotEmpty() }.joinToString(" ")
            val toggle = if (s.periodType == ReportPeriodType.YEARLY) "ماهانه" else "روزانه"
            assertEquals("$view axis", "$axis مقایسه $toggle", e["chartText"]!!.jsonPrimitive.content)
        } else {
            val heights = r.days.filter { it.amount > 0 }.map { SimpleReportRules.dayHeight(it.amount, r.maxDayAmount) }
            assertEquals("$view day bars", heights.size, bars.size)
            heights.forEachIndexed { i, h -> near("$view day $i", percent(bars[i]["h"]!!.jsonPrimitive.content), h) }
            assertEquals("$view dots", r.days.count { it.amount <= 0 }, e["dots"]!!.jsonPrimitive.content.toInt())
            val edges = when (s.periodType) {
                ReportPeriodType.YEARLY -> "اسفندشهریورفروردین"
                ReportPeriodType.MONTHLY ->
                    "${ReportCalendar.fa(ReportCalendar.daysInMonth(s.year, s.month))} ${ReportCalendar.monthName(s.month)}۱ ${ReportCalendar.monthName(s.month)}"
                ReportPeriodType.WEEKLY -> r.days.last().label + r.days.first().label
                // روزانه/دلخواه: اسکریپت 105 تاریخ کامل محور را به «روز هفته، d ماه yyyy» بازنویسی می‌کند (لایهٔ ظاهر، ۵h-2).
                else -> null
            }
            if (edges != null) assertEquals("$view axis", "$edges مقایسه ${if (s.periodType == ReportPeriodType.YEARLY) "ماهانه" else "روزانه"}", e["chartText"]!!.jsonPrimitive.content)
        }

        assertEquals("$view title", if (s.side == ReportSide.EXPENSE) "پولم کجا خرج شده؟" else "پولم از کجا اومده؟", e["title"]!!.jsonPrimitive.content)
        val rows = e["rows"]!!.jsonArray.map { it.jsonObject }
        assertEquals("$view rows", rows.size, r.categories.size)
        rows.forEachIndexed { i, row ->
            val c = r.categories[i]
            val texts = row["t"]!!.jsonArray.map { it.jsonPrimitive.content }
            val tail = texts.takeLast(3)
            assertEquals("$view row $i name", tail[0], c.name)
            assertEquals("$view row $i percent", tail[1], SimpleReportRules.percentText(c.percentage))
            assertEquals("$view row $i total", money(tail[2]), c.total)
            near("$view row $i width", percent(row["w"]!!.jsonPrimitive.content), SimpleReportRules.rowWidth(c.percentage))
            assertEquals("$view row $i color", row["c"]!!.jsonPrimitive.content, rgb(c.meta.color))
            if (texts.size == 4) assertEquals("$view row $i picture", texts[0], c.matchedAccount?.picture)
        }
        val empty = e["empty"]?.jsonPrimitive?.takeIf { it.isString }?.content
        if (r.categories.isEmpty()) {
            assertEquals("$view empty", "هیچ تراکنشی برای ${if (s.side == ReportSide.EXPENSE) "هزینه‌ها" else "درآمدها"} در این دوره ثبت نشده است.", empty)
        } else {
            assertNull("$view empty", empty)
        }

        val paths = e["paths"]!!.jsonArray.map { it.jsonObject }
        val circles = e["circles"]!!.jsonArray.map { it.jsonPrimitive.content }
        if (s.breakdownView == ReportBreakdownView.CHART && r.categories.isNotEmpty()) {
            val slices = SimpleReportRules.donut(r.categories)
            if (slices.size == 1) {
                assertTrue(slices[0].fullCircle)
                assertEquals("$view circle", listOf(slices[0].color), circles)
            } else {
                assertEquals("$view slices", slices.size, paths.size)
                slices.forEachIndexed { i, slice ->
                    val d = paths[i]["d"]!!.jsonPrimitive.content.split(' ')
                    val nums = d.mapNotNull { it.toDoubleOrNull() }
                    val a0 = Math.toRadians(slice.startDegrees)
                    val a1 = Math.toRadians(slice.startDegrees + slice.sweepDegrees)
                    near("$view slice $i x0", nums[2], 80 + 70 * cos(a0), 1e-9)
                    near("$view slice $i y0", nums[3], 80 + 70 * sin(a0), 1e-9)
                    near("$view slice $i x1", nums[9], 80 + 70 * cos(a1), 1e-9)
                    near("$view slice $i y1", nums[10], 80 + 70 * sin(a1), 1e-9)
                    assertEquals("$view slice $i large arc", if (slice.sweepDegrees > 180) 1.0 else 0.0, nums[7], 0.0)
                    assertEquals("$view slice $i fill", paths[i]["f"]!!.jsonPrimitive.content, slice.color)
                }
            }
        } else {
            assertTrue("$view no donut", paths.isEmpty() && circles.isEmpty())
        }
        assertTrue("$view reads one bounded range", repo.ranges.size <= 1)
    }

    @Test
    fun periodNavigationFollowsTheWebView() {
        val base = ReportPeriodRules.initial(today) { null }
        assertEquals(ReportPeriodType.MONTHLY, base.periodType)
        assertEquals(1405, base.year)
        assertEquals(9, base.month)
        assertEquals(ReportSide.EXPENSE, base.side)
        assertEquals(ReportChartMode.COMPARE, base.chartMode)
        assertEquals(ReportBreakdownView.LIST, base.breakdownView)
        assertEquals(ReportDateRange("1405/09/01", today), base.custom)

        val farvardin = base.copy(month = 1)
        assertEquals(base.copy(month = 12, year = 1404), ReportPeriodRules.previous(farvardin, today))
        assertEquals(base.copy(month = 1, year = 1406), ReportPeriodRules.next(base.copy(month = 12), today))
        val esfand = ReportPeriodRules.period(base.copy(year = 1403, month = 12), today)
        assertEquals("1403/12/30", esfand.range.end) // ۱۴۰۳ کبیسه
        assertEquals("1404/01/01", esfand.next!!.start)
        assertEquals("فروردین", esfand.nextName)

        val weekly = ReportPeriodRules.selectType(base, ReportPeriodType.WEEKLY).copy(currentDate = "1405/09/16")
        val week = ReportPeriodRules.period(weekly, today)
        assertEquals(ReportDateRange("1405/09/14", "1405/09/20"), week.range)
        assertEquals("۹/۱۴ تا ۹/۲۰", week.label)
        assertEquals("1405/09/09", ReportPeriodRules.previous(weekly, today).currentDate)

        val daily = ReportPeriodRules.selectType(base.copy(chartMode = ReportChartMode.DAILY), ReportPeriodType.DAILY)
        assertEquals(ReportChartMode.COMPARE, daily.chartMode)
        assertEquals(daily, ReportPeriodRules.selectChartMode(daily, ReportChartMode.DAILY))
        val custom = ReportPeriodRules.selectType(base, ReportPeriodType.CUSTOM, ReportDateRange("1405/08/15", "1405/09/10"))
        assertEquals(custom, ReportPeriodRules.previous(custom, today))
        assertEquals(custom, ReportPeriodRules.next(custom, today))
        val c = ReportPeriodRules.period(custom, today)
        assertNull(c.previous)
        assertEquals("۰۸/۱۵ تا ۰۹/۱۰", c.label)
    }

    @Test
    fun storedStateIsValidatedLikeTheWebView() {
        val s = ReportPeriodRules.initial("1405/09/19") {
            mapOf(
                ReportPeriodRules.KEY_PERIOD_TYPE to "daily", ReportPeriodRules.KEY_CHART_MODE to "daily",
                ReportPeriodRules.KEY_YEAR to "1299", ReportPeriodRules.KEY_MONTH to "13", ReportPeriodRules.KEY_ACTIVE_TAB to "x",
                ReportPeriodRules.KEY_BREAKDOWN_VIEW to "chart", ReportPeriodRules.KEY_CURRENT_DATE to "14050916",
                ReportPeriodRules.KEY_CUSTOM_RANGE to "{\"start\":\"1405/01/01\",\"end\":\"\"}",
            )[it]
        }
        assertEquals(ReportPeriodType.DAILY, s.periodType)
        assertEquals(ReportChartMode.COMPARE, s.chartMode) // useEffect: روزانه + روزانه ⇒ مقایسه
        assertEquals(1405, s.year)
        assertEquals(9, s.month)
        assertEquals(ReportSide.EXPENSE, s.side)
        assertEquals(ReportBreakdownView.CHART, s.breakdownView)
        assertEquals("1405/09/19", s.currentDate)
        assertEquals(ReportDateRange("1405/09/01", "1405/09/19"), s.custom)
        val t = ReportPeriodRules.initial("1405/09/19") {
            mapOf(
                ReportPeriodRules.KEY_YEAR to "1404x", ReportPeriodRules.KEY_MONTH to " 3",
                ReportPeriodRules.KEY_CUSTOM_RANGE to "{\"start\": \"1405/02/01\", \"end\": \"1405/02/10\"}",
            )[it]
        }
        assertEquals(1404, t.year)
        assertEquals(3, t.month)
        assertEquals(ReportDateRange("1405/02/01", "1405/02/10"), t.custom)
    }

    @Test
    fun calendarHelpersMatchTheCore() {
        assertEquals(0, ReportCalendar.weekdayIndex(1405, 1, 1)) // شنبه
        assertEquals(2, ReportCalendar.weekdayIndex(1405, 9, 16)) // دوشنبه ⇒ هفته از شنبه ۱۴ آذر
        assertEquals("1404/12/29", ReportCalendar.shift("1405/01/01", -1, "1405/09/19"))
        assertEquals("1405/09/19", ReportCalendar.shift("", 3, "1405/09/19"))
        assertEquals("abc", ReportCalendar.shift("abc", 3, "1405/09/19"))
        assertEquals("1405/10/01", ReportCalendar.shift("۱۴۰۵/۰۹/۳۰", 1, "1405/09/19"))
        assertEquals(null, ReportCalendar.parseInt("x1"))
        assertEquals(12, ReportCalendar.parseInt(" 12ab"))
        assertEquals("%۰.۰", SimpleReportRules.percentText(-3.0))
        assertEquals("< %۰.۱", SimpleReportRules.percentText(0.05))
        assertEquals("%۷۱.۷", SimpleReportRules.percentText(71.688))
        assertEquals(-2L, SimpleReportRules.jsRound(-2.5))
        assertEquals(3L, SimpleReportRules.jsRound(2.5))
        assertEquals("house", ReportCategoryMetaRules.meta("اجاره خانه", true).iconKey)
        assertEquals("trending-up", ReportCategoryMetaRules.meta("zzz", true).iconKey)
        assertEquals("tag", ReportCategoryMetaRules.meta("zzz", false).iconKey)
        // هش `nq` با عدد JS (نه int32): مقادیر از Node.
        assertEquals(-3097815700L, ReportCategoryMetaRules.hash("لوازم التحریر"))
        assertEquals(16265316185L, ReportCategoryMetaRules.hash("یک نام خیلی طولانی برای آزمون سرریز هش که چندین بار ادامه پیدا می‌کند"))
        assertEquals("#06b6d4", ReportCategoryMetaRules.meta("لوازم التحریر", true).color)
    }
}

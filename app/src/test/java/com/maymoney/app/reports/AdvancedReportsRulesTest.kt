package com.maymoney.app.reports

import com.maymoney.app.data.repository.ReportsAdvancedRepositoryImpl
import com.maymoney.app.domain.model.AdvancedPeriodRange
import com.maymoney.app.domain.model.ReportDateRange
import com.maymoney.app.domain.model.ReportsMode
import com.maymoney.app.domain.model.StoredValue
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.model.TransactionSortKey
import com.maymoney.app.domain.repository.ReportsAdvancedRepository
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.repository.TransactionRepository
import com.maymoney.app.domain.usecase.reports.ReportCalendar
import com.maymoney.app.domain.usecase.reports.advanced.AdvancedPeriodRules
import com.maymoney.app.domain.usecase.reports.advanced.AdvancedReportMenuRules
import com.maymoney.app.domain.usecase.reports.advanced.GetReportsModeUseCase
import com.maymoney.app.domain.usecase.reports.advanced.ReportsModeRules
import com.maymoney.app.reports.AdvancedReportsTestData.fixture
import com.maymoney.app.reports.AdvancedReportsTestData.obj
import com.maymoney.app.reports.AdvancedReportsTestData.stringOrNull
import com.maymoney.app.reports.AdvancedReportsTestData.strings
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

/**
 * پایه‌های مشترک حالت «پیشرفته» در برابر WebView: منو (و کادر جستجوی پنهان با سبک 070)، حالت ذخیره‌شده (`reportsMode`)،
 * گزینه‌های تاریخ `tU`/`sU`/`tq`/`mS` (برش‌های واقعی کد 067 در `periodFilters`) با اصلاح B6/B7، و مخزن فقط-خواندنی.
 */
class AdvancedReportsRulesTest {
    @Test
    fun menuEntriesAndHiddenSearchMatchWebView() {
        val menu = obj(fixture["menu"])
        assertEquals("none", stringOrNull(menu["searchBoxDisplay"]))
        assertFalse(AdvancedReportMenuRules.SEARCH_VISIBLE)
        assertEquals(menu[""]!!.jsonArray.map { strings(it) }, AdvancedReportMenuRules.entries.map { listOf(it.title, it.subtitle) })
        for ((query, rows) in menu) {
            if (query == "searchBoxDisplay") continue
            val expected = rows.jsonArray.map { strings(it) }
            val actual = AdvancedReportMenuRules.webViewSearch(query).map { listOf(it.title, it.subtitle) }
            if (actual.isEmpty()) assertEquals("'$query'", listOf(listOf(AdvancedReportMenuRules.NOT_FOUND_TEXT)), expected)
            else assertEquals("'$query'", expected, actual)
        }
        assertEquals(listOf("summary", "pnl", "balances", "statement", "family", "trialBalance"), AdvancedReportMenuRules.entries.map { it.id })
    }

    /** تصمیم ۸ و B14: حالت خوانده می‌شود و باز شدن آن را نمی‌نویسد؛ مقدار ناشناخته در Native «ساده» است. */
    @Test
    fun storedModeIsReadAndUnknownValuesOpenSimple() {
        val modes = obj(fixture["modes"])
        for ((raw, e) in modes) {
            val value = if (raw == "null") null else raw
            val o = e.jsonObject
            val webMode = ReportsModeRules.webViewMode(value)
            val active = strings(o["active"])
            when (webMode) {
                "simple" -> { assertEquals(listOf("ساده"), active); assertTrue(o["simple"]!!.jsonPrimitive.content == "true") }
                "advanced" -> { assertEquals(listOf("پیشرفته"), active); assertTrue(o["menu"]!!.jsonPrimitive.content == "true") }
                else -> { assertEquals(emptyList<String>(), active); assertTrue("B14 $raw", o["menu"]!!.jsonPrimitive.content == "true") }
            }
            assertEquals("no write on open", value, stringOrNull(o["storedAfterOpen"]))
            assertEquals(if (value == "advanced") ReportsMode.ADVANCED else ReportsMode.SIMPLE, ReportsModeRules.mode(value))
        }
    }

    private fun range(o: JsonObject) = AdvancedPeriodRange(stringOrNull(o["start"])!!, stringOrNull(o["end"])!!, stringOrNull(o["label"])!!)

    /**
     * B7 (تصمیم ۵): «این هفته» = شنبه تا امروز و از مرز ماه/سال می‌گذرد؛ WebView `max(1, روز − ۶)` درون همان ماه ([webViewWeek]).
     * «week» صورتحساب در WebView فقط امروز است (دکمه ندارد). بقیهٔ گزینه‌ها دقیقاً مثل WebView.
     */
    @Test
    fun periodFiltersMatchWebViewExceptTheWeekFix() {
        val pf = obj(fixture["periodFilters"])
        val custom = obj(pf["custom"])
        val start = stringOrNull(custom["start"])!!
        val end = stringOrNull(custom["end"])!!
        val reports = obj(pf["reports"])
        for ((report, byToday) in reports) {
            for ((today, byKind) in byToday.jsonObject) {
                for ((kind, e) in byKind.jsonObject) {
                    val expected = range(e.jsonObject)
                    val label = "$report $today $kind"
                    val native = when (report) {
                        "statement" -> AdvancedPeriodRules.statementFilter(kind, today, start, end)
                        "trialBalance" -> AdvancedPeriodRules.ledgerFilter(kind, today, start, end, "تمام اسناد مالی")
                        else -> AdvancedPeriodRules.ledgerFilter(kind, today, start, end, "تمام تراکنش‌ها")
                    }
                    if (kind == "week") {
                        val week = AdvancedPeriodRules.thisWeek(today)
                        assertEquals(label, AdvancedPeriodRange(week.start, week.end, expected.label), native)
                        if (report == "statement") assertEquals(label, AdvancedPeriodRange(today, today, "هفته جاری"), expected)
                        else assertEquals(label, AdvancedPeriodRules.webViewWeek(today), ReportDateRange(expected.start, expected.end))
                    } else {
                        assertEquals(label, expected, native)
                    }
                }
            }
        }
    }

    @Test
    fun b7WeekStartsOnSaturdayAcrossMonthsAndYears() {
        assertEquals(ReportDateRange("1405/09/14", "1405/09/19"), AdvancedPeriodRules.thisWeek("1405/09/19"))
        assertEquals(ReportDateRange("1405/08/30", "1405/09/03"), AdvancedPeriodRules.thisWeek("1405/09/03"))
        assertEquals(ReportDateRange("1405/09/01", "1405/09/03"), AdvancedPeriodRules.webViewWeek("1405/09/03")) // WebView: ۳ روز
        assertEquals(ReportDateRange("1405/09/07", "1405/09/13"), AdvancedPeriodRules.lastWeek("1405/09/19"))
        for (today in listOf("1406/01/02", "1405/12/29", "1403/12/30", "1405/09/30")) {
            val w = AdvancedPeriodRules.thisWeek(today)
            val p = w.start.split('/').map { it.toInt() }
            assertEquals("$today saturday", 0, ReportCalendar.weekdayIndex(p[0], p[1], p[2]))
            assertTrue(w.start <= today && ReportCalendar.shift(w.start, 6, today) >= today)
        }
        assertTrue(AdvancedPeriodRules.thisWeek("1406/01/02").start.startsWith("1405/12/"))
        val week = AdvancedPeriodRules.ledgerFilter("week", "1405/09/03", "", "", "تمام تراکنش‌ها")
        assertTrue(AdvancedPeriodRules.contains(week, "1405/08/30"))
        assertFalse(AdvancedPeriodRules.contains(week, "1405/08/29"))
        assertTrue(AdvancedPeriodRules.contains(AdvancedPeriodRange("", "", "همه"), "0000/00/00"))
    }

    /** B6: برچسب گزینهٔ سال ترازنامه از سال امروز است؛ WebView «سال ۱۴۰۵» ثابت دارد. */
    @Test
    fun b6TrialYearChipFollowsTheCurrentYear() {
        val chips = obj(fixture["periodFilters"])["trialChips"]!!.jsonArray.map { it.jsonObject }
        val year = chips.single { stringOrNull(it["id"]) == "year" }
        assertEquals("سال ۱۴۰۵", stringOrNull(year["label"])) // WebView: همیشه
        assertEquals("سال ۱۴۰۵", AdvancedPeriodRules.trialYearChipLabel("1405/09/19"))
        assertEquals("سال ۱۴۰۶", AdvancedPeriodRules.trialYearChipLabel("1406/01/02"))
        assertEquals(listOf("تمام اسناد", "امروز", "این هفته", "این ماه", "بازه دستی"),
            chips.filter { stringOrNull(it["id"]) != "year" }.map { stringOrNull(it["label"]) })
    }

    private class FakeStored(private val values: Map<String, String>) : StoredValueRepository {
        val asked = mutableListOf<String>()
        var writes = 0
        override suspend fun get(storageKey: String): StoredValue? { asked += storageKey; return values[storageKey]?.let { StoredValue(storageKey, it) } }
        override suspend fun getAll(): List<StoredValue> = error("never the whole table")
        override suspend fun save(value: StoredValue) { writes++ }
    }

    private class NoTransactions : TransactionRepository {
        val ranges = mutableListOf<Pair<String, String>>()
        override suspend fun getAll(): List<Transaction> = error("reports must never load every document")
        override suspend fun replaceAll(items: List<Transaction>) = error("read-only")
        override suspend fun count() = 0
        override suspend fun getBetweenDates(fromDate: String, toDate: String): List<Transaction> { ranges += fromDate to toDate; return emptyList() }
        override suspend fun getWithEmbeddedCheck() = error("not used")
        override suspend fun findFirstNonReversalByDocumentKey(key: String) = error("not used")
        override suspend fun getSortKeys(): List<TransactionSortKey> = error("not used")
        override suspend fun getByPositions(positions: List<Int>): List<Transaction> = error("not used")
    }

    private class NoLedger : com.maymoney.app.domain.repository.LedgerRepository {
        override suspend fun balanceAggregates(): com.maymoney.app.domain.model.LedgerBalanceAggregates = error("not used")
        override suspend fun splitAggregates(fromDate: String?, toDate: String?): com.maymoney.app.domain.model.LedgerSplitAggregates = error("not used")
        override suspend fun referencedNames(): List<String> = error("not used")
        override suspend fun documentsReferencing(
            rawNames: Collection<String>,
            includeCheckDocuments: Boolean,
            includePositiveFeeDocuments: Boolean,
        ): List<com.maymoney.app.domain.model.LedgerDocument> = error("not used")
        override suspend fun refundSourceCategory(documentNumber: String): String? = null
    }

    /** مخزن: فقط کلیدهای مجاز (هرگز `hesabno:currency`)، فقط خواندن محدود، بدون نوشتن؛ use case حالت را می‌خواند. */
    @Test
    fun repositoryIsReadOnlyAndRefusesOtherKeys() = runBlocking {
        val stored = FakeStored(mapOf("hesabno:reportsMode" to "advanced", "hesabno:currency" to "toman"))
        val transactions = NoTransactions()
        val repo: ReportsAdvancedRepository = ReportsAdvancedRepositoryImpl(transactions, NoLedger(), stored)
        assertEquals(ReportsMode.ADVANCED, GetReportsModeUseCase(repo)())
        assertEquals(listOf("hesabno:reportsMode"), stored.asked)
        try {
            repo.storedValue("hesabno:currency")
            fail("currency must never be read")
        } catch (expected: IllegalArgumentException) {
            assertTrue(expected.message!!.contains("hesabno:currency"))
        }
        assertEquals(listOf("hesabno:reportsMode"), stored.asked)
        assertTrue(repo.documentsBetween("1405/09/01", "1405/09/30").isEmpty())
        assertEquals(listOf("1405/09/01" to "1405/09/30"), transactions.ranges)
        assertEquals(0, stored.writes)
        assertEquals(ReportsMode.SIMPLE, GetReportsModeUseCase(ReportsAdvancedRepositoryImpl(transactions, NoLedger(), FakeStored(emptyMap())))())
    }
}

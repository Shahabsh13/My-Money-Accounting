package com.maymoney.app.transactions

import com.maymoney.app.data.mapper.AccountJsonMapper
import com.maymoney.app.data.mapper.TransactionJsonMapper
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.data.repository.TransactionListRepositoryImpl
import com.maymoney.app.domain.JalaliDate
import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.model.TransactionListEntry
import com.maymoney.app.domain.model.TransactionListFilter
import com.maymoney.app.domain.model.TransactionSortKey
import com.maymoney.app.domain.repository.AccountRepository
import com.maymoney.app.domain.repository.BankLogoRepository
import com.maymoney.app.domain.repository.TransactionRepository
import com.maymoney.app.domain.usecase.ledger.LedgerAccountsSource
import com.maymoney.app.domain.usecase.transactions.GetTransactionListUseCase
import com.maymoney.app.ui.feature.home.HomeSettings
import com.maymoney.app.ui.feature.transactions.TransactionListRowUi
import com.maymoney.app.ui.feature.transactions.TransactionsFormatter
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * فهرست بومی تراکنش‌ها در برابر خروجی واقعی WebView (`/transactions/seed9-list.json`، Chromium ۳۹۳px، seed9، امروز
 * ۱۶ آذر ۱۴۰۵): ترتیب روزها و اسناد، برچسب و گردش روز، عنوان، مبلغ، خط‌خوردگی و پانویس هر کارت، برای «همه»، هر زبانه
 * و چند جست‌وجو (متنی، رقم فارسی، شمارهٔ سند/مبلغ، حساب، و `/` که مثل `includes("")` همه را می‌پذیرد).
 * جست‌وجو با همان SQL واقعی روی SQLite ([JdbcTransactionDao]) اجرا می‌شود.
 */
class TransactionListWebViewReferenceTest {
    private val fixture: JsonObject by lazy {
        val text = javaClass.getResourceAsStream("/transactions/seed9-list.json")!!.bufferedReader(Charsets.UTF_8).readText()
        LegacyJson.parseToJsonElement(text).jsonObject
    }
    private val transactions: List<Transaction> by lazy {
        fixture["transactions"]!!.jsonArray.mapIndexed { i, o -> TransactionJsonMapper.fromJson(o.jsonObject, i) }
    }
    private val accounts: List<Account> by lazy {
        fixture["accounts"]!!.jsonArray.mapIndexed { i, o -> AccountJsonMapper.fromJson(o.jsonObject, i) }
    }

    private class FakeTransactions(private val items: List<Transaction>) : TransactionRepository {
        val loaded = mutableListOf<List<Int>>()
        override suspend fun getAll(): List<Transaction> = error("the list must never load every document")
        override suspend fun replaceAll(items: List<Transaction>) = error("read-only")
        override suspend fun count() = items.size
        override suspend fun getBetweenDates(fromDate: String, toDate: String) = error("not used")
        override suspend fun getWithEmbeddedCheck() = error("not used")
        override suspend fun findFirstNonReversalByDocumentKey(key: String) = error("not used")
        override suspend fun getSortKeys(): List<TransactionSortKey> = error("not used")
        override suspend fun getByPositions(positions: List<Int>): List<Transaction> {
            loaded += positions
            return items.filter { it.position in positions }
        }
    }

    private class FakeAccounts(private val items: List<Account>) : AccountRepository {
        override suspend fun getAll() = items
        override suspend fun replaceAll(items: List<Account>) = error("read-only")
        override suspend fun count() = items.size
        override suspend fun getBySource(sourceKey: String) = items.filter { it.sourceKey == sourceKey }
    }

    private val noLogos = object : BankLogoRepository {
        override suspend fun logo(shortName: String): ByteArray? = null
    }

    private val settings = HomeSettings()
    private val today = JalaliDate(1405, 9, 16)

    private fun rows(filter: TransactionListFilter, query: String, transactionsRepo: FakeTransactions = FakeTransactions(transactions)): Pair<String, List<String>> =
        runBlocking {
            val useCase = GetTransactionListUseCase(
                TransactionListRepositoryImpl(JdbcTransactionDao(transactions)), transactionsRepo, LedgerAccountsSource(FakeAccounts(accounts)), noLogos,
            )
            val index = useCase.index(filter, query)
            val items = useCase.page(index.entries.filterIsInstance<TransactionListEntry.Item>().map { it.position }).associateBy { it.position }
            val out = index.entries.map { entry ->
                when (entry) {
                    is TransactionListEntry.Header -> TransactionsFormatter.day(entry.day, today, settings).let { "DAY ${it.label} | ${it.balanceText}" }
                    is TransactionListEntry.Item -> describe(TransactionsFormatter.item(items.getValue(entry.position), settings))
                }
            }
            TransactionsFormatter.countText(index.count) to out
        }

    private fun describe(row: TransactionListRowUi.Item): String {
        val footer = listOfNotNull(row.reversalText, row.correctedNumber?.let { "اصلاح در # $it ↗" }, row.checkText).joinToString(" ")
        return "TX ${row.title} | ${row.amountText} | struck=${row.struck} | $footer"
    }

    /**
     * خطای WebView (ثبت‌شده در ممیزی ۵ج): اسکریپت‌های 101/207 متن گردش روز را در DOM جایگزین می‌کنند و React عنصر
     * اولین سرتیتر را پس از تعویض زبانه/جست‌وجو دوباره به کار می‌برد، پس WebView گردش کهنهٔ نمای قبلی را نشان می‌دهد
     * (مثلاً «−۵۰٬۰۰۰» جست‌وجوی قبلی). Native مقدار `netTotal` خود کامپوننت برای همان نما را نشان می‌دهد.
     */
    private val staleWebViewBalances = mapOf(
        "income" to ("سه\u200cشنبه، ۱۷ آذر ۱۴۰۵" to "۷۳٬۰۰۰٬۰۰۰ ریال"),
        "q:12" to ("سه\u200cشنبه، ۱۷ آذر ۱۴۰۵" to "۶۸٬۷۹۵٬۰۰۰ ریال"),
        "q:ملت" to ("سه\u200cشنبه، ۱۷ آذر ۱۴۰۵" to "۳٬۰۰۰٬۰۰۰ ریال"),
        "q:/" to ("سه\u200cشنبه، ۱۷ آذر ۱۴۰۵" to "۷۱٬۷۴۵٬۰۰۰ ریال"),
    )

    private fun expected(view: String): Pair<String, List<String>> {
        val o = fixture["views"]!!.jsonObject[view]!!.jsonObject
        val rows = o["rows"]!!.jsonArray.map { it.jsonObject }.map { r ->
            if (r.containsKey("day")) {
                val day = r["day"]!!.jsonPrimitive.content
                val fixed = staleWebViewBalances[view]?.takeIf { it.first == day }?.second
                "DAY $day | ${fixed ?: r["balance"]!!.jsonPrimitive.content}"
            } else {
                "TX ${r["title"]!!.jsonPrimitive.content} | ${r["amount"]!!.jsonPrimitive.content} | " +
                    "struck=${r["struck"]!!.jsonPrimitive.booleanOrNull} | ${r["footer"]?.jsonPrimitive?.content.orEmpty()}"
            }
        }
        return o["count"]!!.jsonPrimitive.content to rows
    }

    private fun check(view: String, filter: TransactionListFilter, query: String) {
        val (expectedCount, expectedRows) = expected(view)
        val (count, actual) = rows(filter, query)
        assertEquals("$view: count", expectedCount, count)
        assertEquals("$view: rows", expectedRows.joinToString("\n"), actual.joinToString("\n"))
    }

    @Test fun allMatchesWebView() = check("all", TransactionListFilter.All, "")
    @Test fun incomeTabMatchesWebView() = check("income", TransactionListFilter.Income, "")
    @Test fun checkTabMatchesWebView() = check("check", TransactionListFilter.Check, "")
    @Test fun reversalTabMatchesWebView() = check("reversal", TransactionListFilter.Reversal, "")
    @Test fun transferTabMatchesWebView() = check("transfer", TransactionListFilter.Transfer, "")
    @Test fun textSearchMatchesWebView() = check("q:تاکسی", TransactionListFilter.All, "تاکسی")
    @Test fun persianDigitAmountSearchMatchesWebView() = check("q:۵۰۰۰", TransactionListFilter.All, "۵۰۰۰")
    @Test fun documentNumberAndAmountSearchMatchesWebView() = check("q:12", TransactionListFilter.All, "12")
    @Test fun accountSearchMatchesWebView() = check("q:ملت", TransactionListFilter.All, "ملت")
    /**
     * مرجع WebView (مستند): جست‌وجوی فقط-نشانهٔ `/` با `qNum` خالی و `includes("")` همهٔ ۱۳ سند را نشان می‌دهد. اصلاح
     * Native (گذر ناسازگاری‌ها): `qNum` خالی شمارهٔ سند را تطبیق نمی‌دهد؛ در seed9 هیچ متن جست‌وجوشدنی‌ای `/` ندارد، پس
     * فهرست خالی است (شمارندهٔ سربرگ مثل WebView همیشه کل اسناد است).
     */
    @Test fun symbolOnlyQueryNoLongerMatchesEverything() {
        val (webCount, webRows) = expected("q:/")
        val (allCount, allRows) = expected("all")
        assertEquals(allCount, webCount)
        assertEquals(allRows.count { it.startsWith("TX") }, webRows.count { it.startsWith("TX") })
        val (count, actual) = rows(TransactionListFilter.All, "/")
        assertEquals(webCount, count)
        assertEquals(emptyList<String>(), actual)
    }

    @Test
    fun likeWildcardsAreLiteral() {
        // `includes("%")` در JS حرف به حرف است؛ هیچ سند seed9 «%» یا «_» ندارد.
        assertEquals(emptyList<String>(), rows(TransactionListFilter.All, "%").second)
        assertEquals(emptyList<String>(), rows(TransactionListFilter.All, "_").second)
    }

    @Test
    fun pagesReadOnlyTheirOwnDocuments() = runBlocking {
        val repo = FakeTransactions(transactions)
        val useCase = GetTransactionListUseCase(
            TransactionListRepositoryImpl(JdbcTransactionDao(transactions)), repo, LedgerAccountsSource(FakeAccounts(accounts)), noLogos,
        )
        val index = useCase.index(TransactionListFilter.All, "")
        assertTrue("index must not read full documents", repo.loaded.isEmpty())
        val firstPage = index.entries.take(5).filterIsInstance<TransactionListEntry.Item>().map { it.position }
        useCase.page(firstPage)
        assertEquals(listOf(firstPage), repo.loaded)
        assertEquals(1, index.reversalCount)
    }

    /**
     * گذر میانی: آیکون کارت‌ها همان شکلک اسکریپت 129 در مرجع موبایل seed9 (`transactions-dark.png`): طرف حساب غیر بانک/صندوق با
     * `picture` (خوراک 🍔)، وگرنه 📉 پرداخت و 📈 بقیه (دریافت، انتقال بانک به بانک، اصلاحیه)؛ لوگوی بانک دیگر نشان داده نمی‌شود.
     */
    @Test
    fun cardIconsFollowScript129() {
        val byTitle = transactions.associateBy { it.title }
        val icon = { title: String -> com.maymoney.app.domain.usecase.transactions.TransactionListRules.counterpartyIcon(byTitle.getValue(title), accounts) }
        assertEquals("📈", icon("هدیه"))
        assertEquals("📉", icon("نان"))
        assertEquals("📈", icon("فروش"))
        assertEquals("🍔", icon("قبض برق"))
        assertEquals("📈", icon("برگشت تاکسی"))
        assertEquals("📉", icon("تاکسی"))
        assertEquals("📈", icon("انتقال به ملی"))
        assertEquals("🍔", icon("ناهار"))
        // سند وام/قسط دست نمی‌خورد.
        val loan = byTitle.getValue("نان").copy(extraJson = "{\"isLoanTransaction\":true}")
        assertEquals(null, com.maymoney.app.domain.usecase.transactions.TransactionListRules.counterpartyIcon(loan, accounts))
        val installment = byTitle.getValue("نان").copy(extraJson = "{\"installmentId\":7}")
        assertEquals(null, com.maymoney.app.domain.usecase.transactions.TransactionListRules.counterpartyIcon(installment, accounts))
        val plain = byTitle.getValue("نان").copy(extraJson = "{\"loanId\":null,\"isLoanTransaction\":false}")
        assertEquals("📉", com.maymoney.app.domain.usecase.transactions.TransactionListRules.counterpartyIcon(plain, accounts))
    }
}

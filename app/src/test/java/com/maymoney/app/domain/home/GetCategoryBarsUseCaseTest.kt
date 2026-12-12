package com.maymoney.app.domain.home

import com.maymoney.app.data.mapper.LedgerDocumentMapper
import com.maymoney.app.domain.JalaliDate
import com.maymoney.app.domain.JalaliDays
import com.maymoney.app.domain.home.HomeCardRulesTest.Companion.check
import com.maymoney.app.domain.home.HomeCardRulesTest.Companion.transaction
import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.CategoryBarItem
import com.maymoney.app.domain.model.CategoryPeriod
import com.maymoney.app.domain.model.LedgerBalanceAggregates
import com.maymoney.app.domain.model.LedgerDocument
import com.maymoney.app.domain.model.LedgerSplitAggregates
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.repository.AccountRepository
import com.maymoney.app.domain.repository.LedgerRepository
import com.maymoney.app.domain.repository.TransactionRepository
import com.maymoney.app.domain.usecase.home.DonutPictureRules
import com.maymoney.app.domain.usecase.home.GetCategoryBarsUseCase
import com.maymoney.app.domain.usecase.home.GetCategoryDonutUseCase
import com.maymoney.app.domain.model.DonutSlice
import com.maymoney.app.domain.usecase.ledger.LedgerAccountsSource
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * نمودار افقی سرفصل‌ها؛ مقادیر مرجع از اجرای واقعی صفحهٔ WebView (Chromium، امروز ۱۴۰۵/۰۹/۱۶) با همین داده‌ها:
 * seed3 ⇒ جمع ۳۷۵٬۰۰۰ و ردیف‌های خوراک ۲۹۰٬۰۰۰ / حمل و نقل ۸۰٬۰۰۰ / کارمزد ۵٬۰۰۰ (درآمد: حقوق ۳۰٬۰۰۰٬۰۰۰)؛
 * seed4 ⇒ جمع ۵۳۴٬۷۰۰ و ردیف‌های اجاره ۳۰۰٬۰۰۰ / قسط وام مسکن ۱۵۰٬۰۰۰ / سایر هزینه‌ها ۱۲٬۰۰۰ / کارمزد بانکی ۲٬۰۰۰ /
 * هزینه کارمزد و بهره ۷۰۰ (مخرج ۴۶۴٬۷۰۰)، درآمد فروش ۷۰۰٬۰۰۰.
 */
class GetCategoryBarsUseCaseTest {
    private class FakeTransactions(private val items: List<Transaction>) : TransactionRepository {
        var fullLoads = 0
        override suspend fun getAll(): List<Transaction> { fullLoads++; return items }
        override suspend fun replaceAll(items: List<Transaction>) = error("read-only")
        override suspend fun count() = items.size
        override suspend fun getBetweenDates(fromDate: String, toDate: String) =
            items.filter { (it.date ?: "") >= fromDate && (it.date ?: "") <= toDate }
        override suspend fun getWithEmbeddedCheck() = items.filter { it.check != null }
        override suspend fun getSortKeys() = items.map { com.maymoney.app.domain.model.TransactionSortKey(it.position, it.id, it.documentNumber, it.date, it.time) }
        override suspend fun getByPositions(positions: List<Int>) = items.filter { it.position in positions }
        override suspend fun findFirstNonReversalByDocumentKey(key: String) =
            items.firstOrNull { it.isReversal != true && (it.documentNumber?.text ?: it.id?.text) == key }
    }

    private class FakeAccounts(private val items: List<Account>) : AccountRepository {
        override suspend fun getAll() = items
        override suspend fun replaceAll(items: List<Account>) = error("read-only")
        override suspend fun count() = items.size
        override suspend fun getBySource(sourceKey: String) = items.filter { it.sourceKey == sourceKey }
    }

    private class FakeLedger : LedgerRepository {
        override suspend fun balanceAggregates(): LedgerBalanceAggregates = error("not used")
        override suspend fun splitAggregates(fromDate: String?, toDate: String?): LedgerSplitAggregates = error("not used")
        override suspend fun referencedNames(): List<String> = error("not used")
        override suspend fun documentsReferencing(
            rawNames: Collection<String>,
            includeCheckDocuments: Boolean,
            includePositiveFeeDocuments: Boolean,
        ): List<LedgerDocument> = error("not used")
        override suspend fun refundSourceCategory(documentNumber: String): String? = null
    }

    private fun account(id: Int, group: String, name: String, picture: String? = null) = Account(
        sourceKey = "hesabno:accounts_v5", position = id, id = LegacyId(id.toString(), true), group = group, code = null,
        name = name, picture = picture, parentId = null, active = true, pinned = null, system = null, locked = null,
        initialBalance = null, nature = null, extraJson = null,
    )

    private val accounts = listOf(
        account(1, "bank", "ملت"), account(2, "expense", "خوراک", "🍔"), account(3, "expense", "حمل و نقل"),
        account(4, "income", "حقوق", "💰"), account(5, "cash", "صندوق"), account(6, "expense", "اجاره", "🏠"),
        account(7, "income", "فروش"), account(8, "expense", "قسط وام مسکن"), account(9, "person", "علی"),
    )

    private fun doc(
        id: Int, number: Int, category: String?, amount: Long?, type: String, date: String,
        fee: Long? = null, account: String? = "ملت",
    ) = transaction(type, null, null, amount = amount, position = id).copy(
        id = LegacyId(id.toString(), true), documentNumber = LegacyId(number.toString(), true), title = "t$id",
        category = category, account = account, feeAmount = fee, date = date,
    )

    private val seed3 = listOf(
        doc(101, 5, "خوراک", 250_000, "expense", "1405/09/16", fee = 5_000),
        doc(102, 6, "حمل و نقل", 80_000, "expense", "1405/09/16", account = "صندوق"),
        doc(103, 7, "خوراک", 40_000, "expense", "1405/09/16").copy(isReversal = true, reversalOfDocNumber = LegacyId("4", true)),
        doc(104, 8, "خوراک", 900_000, "expense", "1405/09/16").copy(method = "check", check = check("bounced", "1405/10/01")),
        doc(105, 9, "حقوق", 30_000_000, "income", "1405/09/16"),
    )

    private val seed4 = listOf(
        doc(201, 20, "خوراک", 100_000, "expense", "1405/09/10"),
        doc(202, 21, "خوراک", 30_000, "income", "1405/09/12").copy(isReversal = true, reversalOfDocNumber = LegacyId("20", true)),
        doc(203, 22, "پرداخت مرکب", 500_000, "expense", "1405/09/14", fee = 2_000, account = null).copy(
            isCompound = true, feeAccount = "کارمزد بانکی",
            compoundSourcesJson = """[{"account":"ملت","amount":502000}]""",
            compoundDestinationsJson = """[{"account":"اجاره","amount":300000},{"account":"قسط وام مسکن","amount":150000},{"account":"علی","amount":50000}]""",
        ),
        doc(204, 23, "فروش", 700_000, "income", "1405/08/20"),
        doc(205, 24, "خوراک", 999, "expense", "1405/08/10"),
        doc(206, 25, null, 5_000, "transfer", "1405/09/15", fee = 700).copy(destinationAccount = "صندوق"),
        doc(207, 26, null, 12_000, "expense", "1405/09/15", account = null),
    )

    private val today = JalaliDate(1405, 9, 16)

    private fun run(items: List<Transaction>, period: CategoryPeriod = CategoryPeriod.Days30) = runBlocking {
        val repo = FakeTransactions(items)
        val bars = GetCategoryBarsUseCase(repo, LedgerAccountsSource(FakeAccounts(accounts)), FakeLedger(), LedgerDocumentMapper::fromTransaction)(
            period, today, today,
        )
        assertEquals(0, repo.fullLoads)
        bars
    }

    @Test
    fun seed3MatchesWebView() {
        val bars = run(seed3)
        assertEquals(375_000L, bars.expense.periodTotal)
        assertEquals(375_000L, bars.expense.itemsTotal)
        assertEquals(
            listOf(
                CategoryBarItem("خوراک", 290_000, "🍔", false),
                CategoryBarItem("حمل و نقل", 80_000, null, false),
                CategoryBarItem("هزینه کارمزد و بهره", 5_000, null, false),
            ),
            bars.expense.items,
        )
        assertEquals(30_000_000L, bars.income.periodTotal)
        assertEquals(listOf(CategoryBarItem("حقوق", 30_000_000, "💰", false)), bars.income.items)
    }

    /**
     * تصمیم صاحب پروژه (۱۴۰۵/۰۹/۲۰، سؤال ۱): قاعدهٔ `Cs` هسته در نمودار افقی هم؛ چک `returned` و سند مرکب با چک
     * `debtCanceled` فقط کارمزدشان را دارند (WebView 159 فقط `bounced` ساده را حذف می‌کرد: خوراک ۲٬۲۹۰٬۰۰۰).
     */
    @Test
    fun ownerDecision1CanceledChecksOnlyKeepTheirFeeInTheBars() {
        val returned = doc(106, 10, "خوراک", 2_000_000, "expense", "1405/09/16", fee = 10_000)
            .copy(method = "check", check = check("returned", "1405/10/01"))
        val compound = doc(107, 11, "پرداخت مرکب", 500_000, "expense", "1405/09/16", fee = 2_000, account = null).copy(
            isCompound = true, feeAccount = "کارمزد بانکی", method = "check",
            check = check("issued", "1405/10/01").copy(debtCanceled = true),
            compoundSourcesJson = """[{"account":"ملت","amount":502000}]""",
            compoundDestinationsJson = """[{"account":"اجاره","amount":300000},{"account":"قسط وام مسکن","amount":200000}]""",
        )
        // رفتار WebView (سند): 159 اصل سند `returned` را هزینه می‌شمارد.
        val webView = com.maymoney.app.domain.usecase.home.CategoryScriptRules.webViewTotalsFor(LedgerDocumentMapper.fromTransaction(returned), accounts)
        assertEquals(0L to 2_010_000L, webView)
        assertEquals(0L to 10_000L, com.maymoney.app.domain.usecase.home.CategoryScriptRules.totalsFor(LedgerDocumentMapper.fromTransaction(returned), accounts))

        val bars = run(seed3 + returned + compound)
        assertEquals(387_000L, bars.expense.periodTotal)
        assertEquals(387_000L, bars.expense.itemsTotal)
        assertEquals(
            listOf(
                CategoryBarItem("خوراک", 290_000, "🍔", false),
                CategoryBarItem("حمل و نقل", 80_000, null, false),
                CategoryBarItem("هزینه کارمزد و بهره", 15_000, null, false),
                CategoryBarItem("کارمزد بانکی", 2_000, null, false),
            ),
            bars.expense.items,
        )
        assertEquals(30_000_000L, bars.income.periodTotal)
    }

    /**
     * تصمیم صاحب پروژه (۱۴۰۵/۰۹/۲۰، سؤال ۴؛ فقط Native): مبلغ غیرعددی صفر شمرده می‌شود و سند پرچم می‌خورد. WebView `bg`
     * با همین سند جمع کل دوره را NaN («۰») می‌کرد.
     */
    @Test
    fun ownerDecision4InvalidAmountCountsAsZeroAndIsFlagged() {
        val invalid = doc(108, 12, "خوراک", null, "expense", "1405/09/16", fee = 1_000)
        val docs = (seed3 + invalid).map(LedgerDocumentMapper::fromTransaction)
        val splitter = com.maymoney.app.domain.usecase.ledger.TransactionSplitter(accounts)
        val webView = com.maymoney.app.domain.usecase.home.CoreCategoryRules.compute(docs, splitter, webViewNaN = true) { null }
        assertEquals(null, webView.periodExpense) // WebView: NaN
        assertTrue(webView.invalidAmountPositions.isEmpty())
        val native = com.maymoney.app.domain.usecase.home.CoreCategoryRules.compute(docs, splitter) { null }
        assertEquals(376_000L, native.periodExpense)
        assertEquals(30_000_000L, native.periodIncome)
        assertEquals(listOf(108), native.invalidAmountPositions)

        val bars = run(seed3 + invalid)
        assertEquals(376_000L, bars.expense.periodTotal)
        assertEquals(listOf(108), bars.expense.invalidAmountPositions)
        assertEquals(376_000L, bars.expense.itemsTotal)
    }

    @Test
    fun seed4CompoundReversalTransferAndLoanLogo() {
        val bars = run(seed4)
        assertEquals(534_700L, bars.expense.periodTotal)
        assertEquals(464_700L, bars.expense.itemsTotal)
        assertEquals(
            listOf("اجاره" to 300_000L, "قسط وام مسکن" to 150_000L, "سایر هزینه‌ها" to 12_000L, "کارمزد بانکی" to 2_000L, "هزینه کارمزد و بهره" to 700L),
            bars.expense.items.map { it.name to it.amount },
        )
        assertEquals("🏠", bars.expense.items[0].picture)
        assertTrue(bars.expense.items[1].loanLogo)
        assertEquals(700_000L, bars.income.periodTotal)
        assertEquals(listOf("فروش" to 700_000L), bars.income.items.map { it.name to it.amount })
        // فهرست هسته (پشتیبان): مرتب با قدر مطلق.
        assertEquals("اجاره", bars.expense.fallback.first().name)

        val week = run(seed4, CategoryPeriod.Days7)
        assertEquals(bars.expense.items, week.expense.items)
        assertEquals(0L, week.income.periodTotal)
        assertTrue(week.income.items.isEmpty())
        assertTrue(week.income.fallback.isEmpty())
    }

    @Test
    fun jalaliDayShiftMatchesCoreNs() {
        assertEquals(JalaliDate(1405, 8, 17), JalaliDays.shift(today, -29))
        assertEquals(JalaliDate(1404, 12, 29), JalaliDays.shift(JalaliDate(1405, 1, 1), -1))
        assertEquals(JalaliDate(1405, 1, 1), JalaliDays.shift(JalaliDate(1404, 12, 29), 1))
        assertEquals(JalaliDate(1403, 12, 30), JalaliDays.shift(JalaliDate(1404, 1, 1), -1))
        assertEquals(listOf("1405/09/14", "1405/09/15", "1405/09/16"), JalaliDays.lastDays(today, 3))
    }

    /** مرجع WebView (seed4، یک ماهه): ۵۳۴٬۷۰۰ و برش‌های ۵۶/۲۸/۱۳/۲/۰/۰٪ با آیکون‌های 191. */
    @Test
    fun donutMatchesWebView() = runBlocking {
        val repo = FakeTransactions(seed4)
        val useCase = GetCategoryDonutUseCase(repo, LedgerAccountsSource(FakeAccounts(accounts)), FakeLedger(), LedgerDocumentMapper::fromTransaction)
        val donut = useCase(CategoryPeriod.Days30, today)
        assertEquals(0, repo.fullLoads)
        assertEquals(534_700L, donut.expense.total)
        assertEquals(
            listOf(
                DonutSlice("اجاره", 300_000, 56, "🏠", false),
                DonutSlice("قسط وام مسکن", 150_000, 28, null, true),
                DonutSlice("خوراک", 70_000, 13, "🍔", false),
                DonutSlice("سایر هزینه‌ها", 12_000, 2, null, false),
                DonutSlice("کارمزد بانکی", 2_000, 0, null, false),
                DonutSlice("هزینه کارمزد و بهره", 700, 0, null, false),
            ),
            donut.expense.slices,
        )
        assertEquals(listOf(DonutSlice("فروش", 700_000, 100, null, false)), donut.income.slices)
        val todayOnly = useCase(CategoryPeriod.Today, today)
        assertEquals(0L, todayOnly.expense.total)
        assertTrue(todayOnly.expense.slices.isEmpty())
    }

    @Test
    fun donutPictureMatchesScript191() {
        // نام نزدیک (۴+ نویسه، شامل) و یکسان‌سازی «ي/ك» و نیم‌فاصله.
        assertEquals("🍔", DonutPictureRules.pictureFor("خوراك", "expense", accounts))
        assertEquals("🏠", DonutPictureRules.pictureFor("اجاره دفتر", "expense", accounts))
        assertEquals(null, DonutPictureRules.pictureFor("حقوق", "expense", accounts))
        assertEquals("💰", DonutPictureRules.pictureFor("حقوق", "income", accounts))
        assertTrue(DonutPictureRules.isLoan("قسط تسهیلات"))
    }
}

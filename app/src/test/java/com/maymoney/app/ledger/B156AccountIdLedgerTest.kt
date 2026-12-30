package com.maymoney.app.ledger

import com.maymoney.app.data.mapper.AccountJsonMapper
import com.maymoney.app.data.mapper.LedgerDocumentMapper
import com.maymoney.app.data.mapper.TransactionJsonMapper
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.data.repository.LedgerRepositoryImpl
import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.BudgetPeriod
import com.maymoney.app.domain.model.LedgerDocument
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.repository.AccountRepository
import com.maymoney.app.domain.usecase.GetAccountBalancesUseCase
import com.maymoney.app.domain.usecase.GetAccountStatementUseCase
import com.maymoney.app.domain.usecase.GetMonthlyTotalsUseCase
import com.maymoney.app.domain.usecase.budgets.BudgetPageRules
import com.maymoney.app.domain.usecase.ledger.AccountStatementCalculator
import com.maymoney.app.domain.usecase.ledger.LedgerAccountsSource
import com.maymoney.app.domain.usecase.ledger.LedgerBalanceCalculator
import com.maymoney.app.domain.usecase.ledger.LedgerTotalsCalculator
import com.maymoney.app.domain.usecase.ledger.TransactionSplitter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * B156 — مانده‌ها و گزارش‌ها سند را با **شناسهٔ** سرفصل می‌شمارند (نام فقط وقتی شناسه null است). اعداد فقط وقتی با رفتار پیشین (با نام)
 * فرق دارند که دو سرفصل هم‌نام‌اند؛ هر آزمون هر دو را نشان می‌دهد: «با نام» (اسناد بی‌شناسه، همان رفتار WebView/پیش از B156) و «با
 * شناسه» (اسناد پیوندخورده).
 */
class B156AccountIdLedgerTest {
    private fun accounts(json: String): List<Account> =
        (LegacyJson.parseToJsonElement(json) as JsonArray).mapIndexed { i, o -> AccountJsonMapper.fromJson(o as JsonObject, i) }

    private fun transactions(json: String): List<Transaction> =
        (LegacyJson.parseToJsonElement(json) as JsonArray).mapIndexed { i, o -> TransactionJsonMapper.fromJson(o as JsonObject, i) }

    /** «مسکن» هزینه (۱۰) و «مسکن» درآمد (۲۰) هم‌نام؛ «سایر» زیر دو والد هزینهٔ جدا (۳۱، ۴۱)؛ دو «اسناد دریافتنی» هم‌گروه با ماندهٔ اولیه. */
    private val accountsJson = """[
      {"id":1,"group":"cash","name":"صندوق اصلی","initialBalance":50000000},
      {"id":10,"group":"expense","name":"مسکن","initialBalance":0},
      {"id":20,"group":"income","name":"مسکن","initialBalance":0},
      {"id":30,"group":"expense","name":"خودرو"},
      {"id":31,"group":"expense","name":"سایر","parentId":30},
      {"id":40,"group":"expense","name":"خانه"},
      {"id":41,"group":"expense","name":"سایر","parentId":40},
      {"id":50,"group":"asset","name":"اسناد دریافتنی","initialBalance":100},
      {"id":51,"group":"asset","name":"اسناد دریافتنی","initialBalance":200}
    ]"""

    private val documentsJson = """[
      {"id":1,"documentNumber":1,"title":"اجاره","category":"مسکن","amount":7000000,"date":"1405/01/02","type":"expense","method":"normal","account":"صندوق اصلی"},
      {"id":2,"documentNumber":2,"title":"اجارهٔ دریافتی","category":"مسکن","amount":9000000,"date":"1405/01/03","type":"income","method":"normal","account":"صندوق اصلی"},
      {"id":3,"documentNumber":3,"title":"بنزین","category":"سایر","amount":400000,"date":"1405/01/04","type":"expense","method":"normal","account":"صندوق اصلی"},
      {"id":4,"documentNumber":4,"title":"مرکب","category":"پرداخت مرکب","amount":500000,"date":"1405/01/05","type":"expense","method":"normal","account":"صندوق اصلی",
       "destinationAccount":"مسکن + سایر","isCompound":true,"feeAmount":1000,
       "compoundSources":[{"id":"s1","account":"صندوق اصلی","amount":500000}],
       "compoundDestinations":[{"id":"d1","account":"مسکن","amount":300000},{"id":"d2","account":"سایر","amount":200000}]}
    ]"""

    private val accounts get() = accounts(accountsJson)
    private val documents: List<LedgerDocument> get() = transactions(documentsJson).map(LedgerDocumentMapper::fromTransaction)

    /** پیوند صریح: سند ۱ ⇒ مسکن هزینه، ۲ ⇒ مسکن درآمد، ۳ ⇒ «سایر» زیر «خودرو»، اقلام مرکب ⇒ مسکن هزینه و «سایر» زیر «خانه». */
    private val linked: List<LedgerDocument> get() = documents.map { d ->
        when (d.id?.text) {
            "1" -> d.copy(accountId = "1", categoryId = "10")
            "2" -> d.copy(accountId = "1", categoryId = "20")
            "3" -> d.copy(accountId = "1", categoryId = "31")
            "4" -> d.copy(
                sources = d.sources.map { it.copy(accountId = "1") },
                destinations = listOf(d.destinations[0].copy(accountId = "10"), d.destinations[1].copy(accountId = "41")),
            )
            else -> d
        }
    }

    private fun balance(rows: List<com.maymoney.app.domain.model.AccountBalance>, id: String) = rows.single { it.accountId?.text == id }

    @Test
    fun sameNamedAccountsNoLongerShareDocumentsOrInitialBalances() {
        val byName = LedgerBalanceCalculator.balancesForAll(accounts, documents)
        val byId = LedgerBalanceCalculator.balancesForAll(accounts, linked)
        // با نام (پیش از B156): هر دو «مسکن» همهٔ اسناد «مسکن» را می‌گرفتند.
        assertEquals(7_000_000L + 300_000L - 9_000_000L, balance(byName, "10").balance)
        assertEquals(9_000_000L - 7_000_000L, balance(byName, "20").balance) // قلم مقصد مرکب ماندهٔ درآمد را عوض نمی‌کند
        // با شناسه: هر کدام فقط اسناد خودش.
        assertEquals(7_300_000L, balance(byId, "10").balance)
        assertEquals(2L, balance(byId, "10").transactionCount)
        assertEquals(9_000_000L, balance(byId, "20").balance)
        assertEquals(1L, balance(byId, "20").transactionCount)
        // «سایر» زیر «خودرو» فقط بنزین، زیر «خانه» فقط قلم مرکب؛ والدها هم فقط زیرحساب خودشان.
        assertEquals(400_000L, balance(byId, "31").balance)
        assertEquals(400_000L, balance(byId, "30").balance)
        assertEquals(200_000L, balance(byId, "41").balance)
        assertEquals(200_000L, balance(byId, "40").balance)
        assertEquals(600_000L, balance(byName, "30").balance) // با نام: هر دو «سایر» قاطی
        // صندوق در هر دو حالت یکی است (نام یکتا).
        assertEquals(balance(byName, "1").balance, balance(byId, "1").balance)
        assertEquals(50_000_000L - 7_000_000L + 9_000_000L - 400_000L - 500_000L - 1000L, balance(byId, "1").balance)
        // ماندهٔ اولیهٔ دو «اسناد دریافتنی» هم‌نام: هر کدام فقط مال خودش (پیش از B156 با نام ۳۰۰ برای هر دو).
        assertEquals(100L, balance(byId, "50").initialBalance)
        assertEquals(200L, balance(byId, "51").initialBalance)
        assertEquals(100L, balance(byName, "50").balance)
        assertEquals(200L, balance(byName, "51").balance)
    }

    @Test
    fun aStaleIdWhoseAccountNoLongerHasTheFieldNameFallsBackToTheName() {
        // سندی که در حافظه دستهٔ تازه گرفته ولی شناسهٔ قبلی را دارد ⇒ شناسه نامعتبر ⇒ با نام.
        val stale = linked.map { if (it.id?.text == "3") it.copy(category = "خودرو") else it }
        val rows = LedgerBalanceCalculator.balancesForAll(accounts, stale)
        assertEquals(400_000L, balance(rows, "30").balance)
        assertEquals(0L, balance(rows, "31").balance)
    }

    @Test
    fun statementSplitterAndMonthlyTotalsUseTheLinkedAccount() {
        val statement = AccountStatementCalculator.statement(accounts, linked, LegacyId("20", true), null, null)!!
        assertEquals(listOf("2"), statement.entries.map { it.id?.text })
        val nameStatement = AccountStatementCalculator.statement(accounts, documents, LegacyId("20", true), null, null)!!
        assertEquals(listOf("1", "2", "4"), nameStatement.entries.map { it.id?.text })

        // گروه با نام = آخرین هم‌نام (درآمد)؛ با شناسه = خود سرفصل.
        val splitter = TransactionSplitter(accounts)
        val expenseDoc = linked.single { it.id?.text == "1" }
        assertEquals("income", splitter.groupOf("مسکن"))
        assertEquals("expense", splitter.groupOf("مسکن", "10"))
        assertEquals(7_000_000L, splitter.split(expenseDoc, false) { null }.expense)
        assertEquals(-7_000_000L, splitter.split(documents.single { it.id?.text == "1" }, false) { null }.income)

        val byId = LedgerTotalsCalculator.monthly(accounts, linked).single()
        val byName = LedgerTotalsCalculator.monthly(accounts, documents).single()
        assertEquals(7_000_000L + 400_000L + 300_000L + 200_000L + 1000L, byId.expense)
        assertEquals(9_000_000L, byId.income)
        assertEquals(400_000L + 200_000L + 1000L, byName.expense) // با نام «مسکن» هزینه درآمد منفی شمرده می‌شد
        assertEquals(9_000_000L - 7_000_000L, byName.income)
    }

    @Test
    fun refundOfAnExpenseResolvesTheSameNamedCategoryLikeTheExpenseDocument() {
        val refund = documents.single { it.id?.text == "2" }.copy(
            id = LegacyId("9", true), category = "مسکن", categoryId = null, isRefundReceipt = true, reversalOfDocNumber = LegacyId("1", true),
        )
        val split = TransactionSplitter(accounts).split(refund, false) { "مسکن" }
        assertEquals(-9_000_000L, split.expense)
        assertEquals(0L, split.income)
    }

    @Test
    fun budgetUsageCountsOnlyTheLinkedCategoryTree() {
        val splitter = TransactionSplitter(accounts)
        val descendants = BudgetPageRules.descendantsByNameLower(accounts)
        val period = BudgetPeriod("1405", "01", 5)
        fun spent(docs: List<LedgerDocument>, category: String, id: String?) =
            BudgetPageRules.spent(category, docs, period, splitter, descendants, categoryId = id)
        val gas = linked.single { it.id?.text == "3" } // «سایر» زیر «خودرو» (۳۱)
        val repair = gas.copy(id = LegacyId("5", true), amount = 250_000L, categoryId = "41") // «سایر» زیر «خانه» (۴۱)
        val unlinked = gas.copy(id = LegacyId("6", true), amount = 70_000L, categoryId = null) // «سایر» مبهم (با نام)
        val docs = listOf(gas, repair, unlinked)
        // بودجهٔ «خانه» (۴۰): با شناسه فقط «سایر» زیر خانه + سند بی‌شناسه با نام؛ پیش از B156 (با نام) بنزین خودرو هم شمرده می‌شد.
        assertEquals(250_000L + 70_000L, spent(docs, "خانه", "40"))
        assertEquals(400_000L + 250_000L + 70_000L, spent(docs.map { it.copy(categoryId = null) }, "خانه", "40"))
        // بودجهٔ «خودرو» (۳۰): فقط بنزین + سند بی‌شناسه.
        assertEquals(400_000L + 70_000L, spent(docs, "خودرو", "30"))
        // بودجهٔ بی‌شناسه (قدیمی/مبهم): مثل پیش با نام — هر سرفصلی که نامش زیر «خانه» است.
        assertEquals(400_000L + 250_000L + 70_000L, spent(docs, "خانه", null))
        // «کل هزینه‌ها» همه.
        assertEquals(720_000L, spent(docs, BudgetPageRules.ALL_EXPENSES, null))
    }

    private class FakeAccounts(private val items: List<Account>) : AccountRepository {
        override suspend fun getBySource(sourceKey: String) = items.filter { it.sourceKey == sourceKey }
        override suspend fun getAll() = items
        override suspend fun replaceAll(items: List<Account>) = error("read-only")
        override suspend fun count() = items.size
    }

    @Test
    fun sqlAggregatePathCountsByIdExactlyLikeThePureReference() = runBlocking {
        val list = accounts.map { it.copy(sourceKey = LedgerAccountsSource.ACCOUNTS_KEY) }
        val dao = JdbcLedgerDao(transactions(documentsJson), list)
        val counts = dao.linkByName()
        assertTrue(counts.linked > 0)
        val source = LedgerAccountsSource(FakeAccounts(list))
        val repository = LedgerRepositoryImpl(dao, Dispatchers.Unconfined)
        val sql = GetAccountBalancesUseCase(source, repository, Dispatchers.Unconfined)()
        val linkedDocs = dao.documentsReferencing(listOf("صندوق اصلی")).let { rows ->
            val legs = dao.legsFor(rows.map { it.rowId }).groupBy { it.transactionId }
            rows.map { LedgerDocumentMapper.fromEntity(it, legs[it.rowId].orEmpty()) }
        }
        assertEquals(LedgerBalanceCalculator.balancesForAll(list, linkedDocs), sql)
        // پیوند از نام: «مسکن» سند هزینه ⇒ هزینه، سند درآمد ⇒ درآمد؛ «سایر» هزینه دو سرفصل هم‌گروه دارد ⇒ مبهم (با نام، مثل پیش).
        assertEquals(7_300_000L, balance(sql, "10").balance)
        assertEquals(9_000_000L, balance(sql, "20").balance)
        assertEquals(balance(LedgerBalanceCalculator.balancesForAll(list, documents), "31").balance, balance(sql, "31").balance)
        val monthly = GetMonthlyTotalsUseCase(source, repository, Dispatchers.Unconfined)().single()
        assertEquals(LedgerTotalsCalculator.monthly(list, linkedDocs).single(), monthly)
        val statement = GetAccountStatementUseCase(source, repository, Dispatchers.Unconfined)(LegacyId("20", true), null, null)!!
        assertEquals(listOf("2"), statement.entries.map { it.id?.text })
    }
}

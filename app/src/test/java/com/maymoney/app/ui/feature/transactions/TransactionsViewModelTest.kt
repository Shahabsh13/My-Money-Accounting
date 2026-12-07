package com.maymoney.app.ui.feature.transactions

import androidx.paging.testing.asSnapshot
import com.maymoney.app.domain.JalaliDate
import com.maymoney.app.domain.home.HomeCardRulesTest.Companion.transaction
import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.StoredValue
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.model.TransactionListFilter
import com.maymoney.app.domain.model.TransactionListKey
import com.maymoney.app.domain.model.TransactionSortKey
import com.maymoney.app.domain.repository.AccountRepository
import com.maymoney.app.domain.repository.BankLogoRepository
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.repository.TransactionListRepository
import com.maymoney.app.domain.repository.TransactionRepository
import com.maymoney.app.domain.usecase.ledger.LedgerAccountsSource
import com.maymoney.app.domain.usecase.transactions.GetTransactionListUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TransactionsViewModelTest {
    private fun doc(position: Int, type: String, title: String, amount: Long, date: String, reversal: Boolean = false): Transaction =
        transaction(type, null, null, amount = amount, position = position).copy(
            id = LegacyId((position + 1).toString(), true), documentNumber = LegacyId((position + 1).toString(), true),
            title = title, date = date, isReversal = if (reversal) true else null,
        )

    private val docs = listOf(
        doc(0, "income", "حقوق", 50_000_000, "1405/09/14"),
        doc(1, "expense", "نان", 50_000, "1405/09/16"),
        doc(2, "expense", "ناهار", 350_000, "1405/09/15"),
        doc(3, "income", "برگشت نان", 50_000, "1405/09/16", reversal = true),
    )

    private class FakeList(private val docs: List<Transaction>) : TransactionListRepository {
        override suspend fun getListKeys() = docs.map {
            TransactionListKey(it.position, it.id, it.documentNumber, it.date, it.time, it.type, it.amount, it.feeAmount, it.method, it.isReversal, false, null, null)
        }
        override suspend fun searchPositions(raw: String, ascii: String, num: String) =
            docs.filter { it.title.orEmpty().lowercase().contains(raw) }.map { it.position }.toSet()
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

    private class NoAccounts : AccountRepository {
        override suspend fun getAll() = emptyList<Account>()
        override suspend fun replaceAll(items: List<Account>) = error("read-only")
        override suspend fun count() = 0
        override suspend fun getBySource(sourceKey: String) = emptyList<Account>()
    }

    private class Stored(private val values: Map<String, String>) : StoredValueRepository {
        var writes = 0
        override suspend fun get(storageKey: String) = values[storageKey]?.let { StoredValue(storageKey, it) }
        override suspend fun getAll() = values.map { StoredValue(it.key, it.value) }
        override suspend fun save(value: StoredValue) { writes++ }
    }

    private val noLogos = object : BankLogoRepository {
        override suspend fun logo(shortName: String): ByteArray? = null
    }

    private val transactions = FakeTransactions(docs)
    private val stored = Stored(mapOf("hesabno:currency" to "rial", "hesabno:theme" to "light"))

    private fun viewModel(pageSize: Int = TransactionsViewModel.PAGE_SIZE) = TransactionsViewModel(
        GetTransactionListUseCase(FakeList(docs), transactions, LedgerAccountsSource(NoAccounts()), noLogos),
        stored,
        { JalaliDate(1405, 9, 16) },
        pageSize,
    )

    private fun describe(rows: List<TransactionListRowUi>) = rows.map {
        when (it) {
            is TransactionListRowUi.Day -> "D:${it.label}"
            is TransactionListRowUi.Item -> "T:${it.title}"
        }
    }

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    @Test
    fun loadsDaysAndCardsInWebViewOrderWithHeaderState() = runTest {
        val vm = viewModel()
        val rows = vm.rows.asSnapshot()
        assertEquals(
            listOf("D:امروز، ۱۶ آذر ۱۴۰۵", "T:برگشت نان", "T:نان", "D:دیروز، ۱۵ آذر ۱۴۰۵", "T:ناهار", "D:شنبه، ۱۴ آذر ۱۴۰۵", "T:حقوق"),
            describe(rows),
        )
        val state = vm.state.value
        assertEquals("۴ سند مالی ثبت‌شده در سیستم", state.countText)
        assertEquals("۱", state.reversalCount)
        assertEquals("light", state.themeRaw)
        assertEquals(TransactionListFilter.All, state.filter)
        assertEquals(0, stored.writes)
    }

    @Test
    fun filterAndSearchRebuildTheListButKeepTheTotalCount() = runTest {
        val vm = viewModel()
        vm.selectFilter(TransactionListFilter.Income)
        assertEquals(listOf("D:امروز، ۱۶ آذر ۱۴۰۵", "T:برگشت نان", "D:شنبه، ۱۴ آذر ۱۴۰۵", "T:حقوق"), describe(vm.rows.asSnapshot()))
        assertEquals(TransactionListFilter.Income, vm.state.value.filter)
        vm.selectFilter(TransactionListFilter.All)
        vm.search("ناهار")
        assertEquals(listOf("D:دیروز، ۱۵ آذر ۱۴۰۵", "T:ناهار"), describe(vm.rows.asSnapshot()))
        assertEquals("ناهار", vm.state.value.query)
        assertEquals("۴ سند مالی ثبت‌شده در سیستم", vm.state.value.countText)
    }

    @Test
    fun pagesLoadOnlyTheirOwnDocuments() = runTest {
        val vm = viewModel(pageSize = 2)
        val rows = vm.rows.asSnapshot { appendScrollWhile { true } }
        assertEquals(7, rows.size)
        assertTrue("every page reads at most its own documents", transactions.loaded.all { it.size <= 2 })
        assertEquals(listOf(3, 1, 2, 0), transactions.loaded.flatten())
    }
}

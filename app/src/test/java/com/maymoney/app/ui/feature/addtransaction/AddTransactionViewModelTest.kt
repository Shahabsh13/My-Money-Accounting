package com.maymoney.app.ui.feature.addtransaction

import com.maymoney.app.domain.JalaliDate
import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.StoredValue
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.model.TransactionListKey
import com.maymoney.app.domain.repository.AccountRepository
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.repository.TransactionListRepository
import com.maymoney.app.domain.repository.TransactionWriteRepository
import com.maymoney.app.domain.usecase.ledger.LedgerAccountsSource
import com.maymoney.app.domain.usecase.transactions.AddTransactionUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AddTransactionViewModelTest {
    private fun account(id: Int, group: String, name: String, active: Boolean = true) = Account(
        sourceKey = "hesabno:accounts_v5", position = id, id = LegacyId(id.toString(), true), group = group, code = null,
        name = name, picture = null, parentId = null, active = active, pinned = null, system = null, locked = null,
        initialBalance = null, nature = null, extraJson = null,
    )

    private val accounts = listOf(
        account(1, "bank", "ملت"), account(2, "cash", "صندوق"), account(3, "bank", "بسته", active = false),
        account(10, "expense", "خوراک"), account(11, "income", "حقوق"), account(20, "person", "علی"),
    )

    private class Accounts(private val items: List<Account>) : AccountRepository {
        override suspend fun getAll() = items
        override suspend fun replaceAll(items: List<Account>) = error("read-only")
        override suspend fun count() = items.size
        override suspend fun getBySource(sourceKey: String) = items.filter { it.sourceKey == sourceKey }
    }

    private class Keys : TransactionListRepository {
        override suspend fun getListKeys() = (1..13).map {
            TransactionListKey(it - 1, LegacyId(it.toString(), true), LegacyId(it.toString(), true), "1405/09/16", null, "expense", 1, null, null, null, false, null, null)
        }
        override suspend fun searchPositions(raw: String, ascii: String, num: String) = emptySet<Int>()
    }

    private class Writer : TransactionWriteRepository {
        val written = mutableListOf<Transaction>()
        override suspend fun append(transaction: Transaction): Transaction = transaction.copy(position = 13).also { written += it }
    }

    private class Stored : StoredValueRepository {
        var writes = 0
        override suspend fun get(storageKey: String) = if (storageKey == "hesabno:currency") StoredValue(storageKey, "rial") else null
        override suspend fun getAll() = emptyList<StoredValue>()
        override suspend fun save(value: StoredValue) { writes++ }
    }

    private val writer = Writer()
    private val stored = Stored()
    private val today = JalaliDate(1405, 9, 17)
    private fun viewModel() = AddTransactionViewModel(
        AddTransactionUseCase(Keys(), LedgerAccountsSource(Accounts(accounts)), writer, { 1796682320297 }, { "09:05:07" }),
        stored,
        { today },
    )

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    @Test
    fun openShowsTheWebViewHeaderDateAndOptions() {
        val vm = viewModel()
        vm.open("expense")
        val s = vm.state.value
        assertEquals("ثبت پرداخت", s.title)
        assertEquals("سند #۱۴", s.documentBadge)
        assertEquals("(امروز) سه\u200cشنبه ۱۷ آذر ۱۴۰۵", s.dateLabel)
        assertFalse(s.canGoNext)
        assertEquals(listOf("خوراک", "علی"), s.partyOptions.map { it.name })
        // حساب غیرفعال در انتخابگر نیست.
        assertEquals(listOf("ملت", "صندوق"), s.walletOptions.map { it.name })
        assertEquals("ثبت سند هزینه", s.submitLabel)
        vm.previousDay()
        assertEquals("دوشنبه ۱۶ آذر ۱۴۰۵", vm.state.value.dateLabel)
        assertTrue(vm.state.value.canGoNext)
        vm.nextDay()
        vm.nextDay()
        assertEquals("1405/09/17", vm.state.value.dateRaw)
    }

    @Test
    fun submitShowsErrorsWithoutWritingThenSavesOnlyThroughTheNativeWriter() {
        val vm = viewModel()
        vm.open("expense")
        vm.submit()
        assertTrue(vm.state.value.showErrors)
        assertEquals(listOf("مبلغ تراکنش مشخص نشده است.", "پرداخت به: انتخاب نشده است.", "از حساب: انتخاب نشده است."), vm.state.value.errors)
        assertTrue(writer.written.isEmpty())

        vm.setAmount("۲۵۰۰۰۰")
        assertEquals("۲۵۰،۰۰۰", vm.state.value.amountText)
        vm.openPicker(1)
        vm.choose(0)
        vm.openPicker(2)
        vm.choose(0)
        assertEquals("خوراک", vm.state.value.partyName)
        assertEquals("ملت", vm.state.value.walletName)
        vm.toggleFee()
        vm.submit()
        assertEquals(listOf("مبلغ کارمزد مشخص نشده است."), vm.state.value.errors)
        vm.setFee("5000")
        vm.setDescription("نان")
        vm.submit()
        assertTrue(vm.state.value.saved)
        val saved = writer.written.single()
        assertEquals(250_000L, saved.amount)
        assertEquals(5_000L, saved.feeAmount)
        assertEquals("نان", saved.title)
        assertEquals("14", saved.documentNumber?.text)
        assertEquals("1405/09/17", saved.date)
        assertEquals(0, stored.writes)
    }
}

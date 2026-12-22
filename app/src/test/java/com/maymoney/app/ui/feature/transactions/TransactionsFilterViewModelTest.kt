package com.maymoney.app.ui.feature.transactions

import androidx.paging.testing.asSnapshot
import com.maymoney.app.domain.JalaliDate
import com.maymoney.app.domain.home.HomeCardRulesTest.Companion.transaction
import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.ReportRangeStep
import com.maymoney.app.domain.model.StoredValue
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.model.TransactionAdvancedFilter
import com.maymoney.app.domain.model.TransactionFilterFields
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

/**
 * «فیلتر تراکنش» فهرست تراکنش‌ها (فاز C، C-1c) در [TransactionsViewModel]: برگه با پیش‌نویس فیلتر اعمال‌شده و گزینه‌های
 * پروژه/عضو، کادرهای انتخاب، مبلغ با `Ot`، انتخابگر بازهٔ دومرحله‌ای، «اعمال فیلتر» (نوار بنفش و شمار `he`، «N سند مالی» بی‌تغییر)،
 * «ریست»، بستن بی‌اعمال و «پاک کردن فیلترها». هیچ چیز در `stored_values` یا پایگاه داده نوشته نمی‌شود (همه فقط حافظه).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class TransactionsFilterViewModelTest {
    private fun doc(position: Int, type: String, title: String, amount: Long, date: String, account: String, project: String? = null): Transaction =
        transaction(type, null, null, amount = amount, position = position).copy(
            id = LegacyId((position + 1).toString(), true), documentNumber = LegacyId((position + 1).toString(), true),
            title = title, date = date, account = account, project = project,
        )

    private val docs = listOf(
        doc(0, "income", "حقوق", 50_000_000, "1405/09/14", "ملت", project = "بازسازی"),
        doc(1, "expense", "نان", 50_000, "1405/09/16", "صندوق"),
        doc(2, "transfer", "انتقال", 2_000_000, "1405/09/16", "ملت"),
        doc(3, "expense", "ناهار", 350_000, "1405/09/15", "ملت", project = "سفر"),
        doc(4, "expense", "قبض قدیمی", 700_000, "1405/08/01", "ملت", project = "بازسازی"),
    )

    private class FakeList(private val docs: List<Transaction>) : TransactionListRepository {
        var filterReads = 0
        override suspend fun getListKeys() = docs.map {
            TransactionListKey(it.position, it.id, it.documentNumber, it.date, it.time, it.type, it.amount, it.feeAmount, it.method, it.isReversal, false, null, null)
        }
        override suspend fun searchPositions(raw: String, ascii: String, num: String) =
            docs.filter { it.title.orEmpty().contains(raw) }.map { it.position }.toSet()
        override suspend fun getFilterFields(): List<TransactionFilterFields> {
            filterReads++
            return docs.map {
                TransactionFilterFields(
                    it.position, it.type, it.method, it.check != null, it.account, it.destinationAccount, it.category, it.date, it.amount,
                    it.title, it.description, it.project, it.familyMember, it.attachment,
                )
            }
        }
    }

    private class FakeTransactions(private val items: List<Transaction>) : TransactionRepository {
        override suspend fun getAll(): List<Transaction> = error("the list must never load every document")
        override suspend fun replaceAll(items: List<Transaction>) = error("read-only")
        override suspend fun count() = items.size
        override suspend fun getBetweenDates(fromDate: String, toDate: String) = error("not used")
        override suspend fun getWithEmbeddedCheck() = error("not used")
        override suspend fun findFirstNonReversalByDocumentKey(key: String) = error("not used")
        override suspend fun getSortKeys(): List<TransactionSortKey> = error("not used")
        override suspend fun getByPositions(positions: List<Int>): List<Transaction> = items.filter { it.position in positions }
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

    private val list = FakeList(docs)
    private val stored = Stored(mapOf("hesabno:theme" to "light"))

    private fun viewModel() = TransactionsViewModel(
        GetTransactionListUseCase(list, FakeTransactions(docs), LedgerAccountsSource(NoAccounts()), noLogos),
        stored,
        { JalaliDate(1405, 9, 16) },
    )

    private fun titles(rows: List<TransactionListRowUi>) = rows.filterIsInstance<TransactionListRowUi.Item>().map { it.title }

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    @Test
    fun noFilterNeverReadsTheFilterColumns() = runTest {
        val vm = viewModel()
        assertEquals(5, titles(vm.rows.asSnapshot()).size)
        assertEquals(0, list.filterReads)
        assertEquals(0, vm.state.value.filterCount)
        assertNull(vm.state.value.filterBanner)
    }

    @Test
    fun sheetOpensWithTheAppliedFilterAndProjectOptions() = runTest {
        val vm = viewModel()
        vm.openFilter()
        val panel = vm.state.value.filterPanel
        assertNotNull(panel)
        assertEquals(false, panel!!.advanced)
        assertEquals(TransactionAdvancedFilter.DEFAULT, panel.draft)
        assertEquals(listOf("بازسازی", "سفر"), panel.projects)
        vm.filterMode(true)
        assertEquals(true, vm.state.value.filterPanel!!.advanced)
        vm.filterBack()
        assertEquals(false, vm.state.value.filterPanel!!.advanced)
        vm.filterBack()
        assertNull(vm.state.value.filterPanel)
    }

    @Test
    fun applyFiltersTheListShowsTheBannerAndKeepsTheTotalCount() = runTest {
        val vm = viewModel()
        vm.rows.asSnapshot()
        vm.openFilter()
        vm.toggleFilter(TransactionFilterActions.TRANSFER)
        // بستن بی‌اعمال پیش‌نویس را دور می‌ریزد.
        vm.closeFilter()
        vm.openFilter()
        assertEquals(true, vm.state.value.filterPanel!!.draft.transfer)
        vm.toggleFilter(TransactionFilterActions.TRANSFER)
        vm.openRange()
        val picker = vm.state.value.filterPanel!!.picker
        assertNotNull(picker)
        assertEquals(ReportRangeStep.START, picker!!.step)
        assertEquals("آذر", picker.monthName)
        vm.rangeDay(10)
        assertEquals(ReportRangeStep.END, vm.state.value.filterPanel!!.picker!!.step)
        vm.rangeDay(16)
        val draft = vm.state.value.filterPanel!!.draft
        assertNull(vm.state.value.filterPanel!!.picker)
        assertEquals("1405/09/10", draft.startDate)
        assertEquals("1405/09/16", draft.endDate)
        vm.applyFilter()
        val state = vm.state.value
        assertNull(state.filterPanel)
        assertEquals(2, state.filterCount)
        assertEquals("۲ فیلتر روی لیست اسناد اعمال شده است", state.filterBanner)
        assertEquals(listOf("نان", "ناهار", "حقوق"), titles(vm.rows.asSnapshot()))
        assertEquals("۵ سند مالی ثبت‌شده در سیستم", vm.state.value.countText)
        // «پاک کردن فیلترها».
        vm.clearFilters()
        assertEquals(0, vm.state.value.filterCount)
        assertNull(vm.state.value.filterBanner)
        assertEquals(5, titles(vm.rows.asSnapshot()).size)
        assertEquals(0, stored.writes)
    }

    @Test
    fun advancedFieldsAmountsProjectAndReset() = runTest {
        val vm = viewModel()
        vm.openFilter()
        vm.filterMode(true)
        vm.filterText(TransactionFilterActions.MIN_AMOUNT, "100000")
        vm.filterText(TransactionFilterActions.MAX_AMOUNT, "-5")
        assertEquals("۱۰۰،۰۰۰", vm.state.value.filterPanel!!.draft.minAmount)
        assertEquals("", vm.state.value.filterPanel!!.draft.maxAmount)
        vm.filterProject("بازسازی")
        vm.filterText(TransactionFilterActions.RECEIVED_FROM, "ملت")
        vm.applyFilter()
        assertEquals(3, vm.state.value.filterCount)
        assertEquals(listOf("حقوق", "قبض قدیمی"), titles(vm.rows.asSnapshot()))
        // ویرایش دوباره از همان فیلتر؛ «ریست» فقط پیش‌نویس را پاک می‌کند.
        vm.openFilter()
        assertEquals("بازسازی", vm.state.value.filterPanel!!.draft.project)
        vm.resetFilter()
        assertEquals(TransactionAdvancedFilter.DEFAULT, vm.state.value.filterPanel!!.draft)
        assertEquals(3, vm.state.value.filterCount)
        vm.toggleFilter(TransactionFilterActions.ATTACHMENT)
        vm.applyFilter()
        assertEquals(1, vm.state.value.filterCount)
        assertEquals(emptyList<String>(), titles(vm.rows.asSnapshot()))
        assertEquals(0, stored.writes)
    }

    @Test
    fun rangeCancelKeepsTheDraftAndConfirmOrdersTheDates() = runTest {
        val vm = viewModel()
        vm.openFilter()
        vm.openRange()
        vm.rangeCancel()
        assertNull(vm.state.value.filterPanel!!.picker)
        assertEquals("", vm.state.value.filterPanel!!.draft.startDate)
        vm.openRange()
        vm.rangeMonthStart()
        vm.rangeConfirm()
        assertEquals("1405/09/01", vm.state.value.filterPanel!!.draft.startDate)
        assertEquals("1405/09/16", vm.state.value.filterPanel!!.draft.endDate)
    }
}

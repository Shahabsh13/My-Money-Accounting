package com.maymoney.app.ui.feature.accounts

import com.maymoney.app.domain.JalaliDate
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.model.TransactionListKey
import com.maymoney.app.domain.repository.TransactionListRepository
import com.maymoney.app.domain.repository.TransactionWriteRepository
import com.maymoney.app.domain.usecase.accounts.AccountWriteRules
import com.maymoney.app.domain.usecase.ledger.LedgerAccountsSource
import com.maymoney.app.domain.usecase.transactions.AddTransactionUseCase
import com.maymoney.app.ui.feature.addtransaction.AddTransactionViewModel
import com.maymoney.app.ui.feature.addtransaction.AccountPickerUiState
import com.maymoney.app.ui.feature.addtransaction.PickerItemUi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * فاز C (C-3): سنجاق و «افزودن …» انتخابگر حساب فرم سند (`_e`/`Oe` و `ke` در `Mr`) روی مخزن واقعی و DAO درون‌حافظه: فقط
 * همان قلم سنجاق می‌شود (B71)، پیام‌های کوتاه 067، فرم `wk` با پیش‌نویس انتخابگر، پس از ذخیره زبانهٔ گروه رکورد، سرگروه باز،
 * جست‌وجوی پاک و فهرست تازه؛ تنظیمات/`kv_store` نوشته نمی‌شوند.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class PickerAccountActionsViewModelTest {
    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    private object Keys : TransactionListRepository {
        override suspend fun getListKeys() = emptyList<TransactionListKey>()
        override suspend fun searchPositions(raw: String, ascii: String, num: String) = emptySet<Int>()
    }

    private object Writer : TransactionWriteRepository {
        override suspend fun append(transaction: Transaction): Transaction = transaction
    }

    private fun documentForm(store: AccountActionsTestStore) = AddTransactionViewModel(
        AddTransactionUseCase(Keys, LedgerAccountsSource(store.accountRepository()), Writer, { 1796682320297 }, { "09:05:07" }),
        store.stored,
        { JalaliDate(1405, 9, 17) },
        store.pickerAccounts(),
        editAccounts = store.editAccounts,
    )

    private fun rows(p: AccountPickerUiState): List<PickerItemUi> = p.pinned + p.flat + p.parents.flatMap { listOf(it.item) + it.children }

    private fun key(vm: AddTransactionViewModel, name: String): Int = rows(vm.state.value.pickerState!!).first { it.name == name }.key

    @Test
    fun pinTogglesOnlyTheTappedAccountWithThePickerToasts() {
        val store = AccountActionsTestStore()
        val vm = documentForm(store)
        vm.open("expense")
        vm.openPicker(1)
        vm.pickerToggle(key(vm, "اغذیه"))
        vm.pickerPin(key(vm, "گوشت و پروتئین"))
        assertEquals(AccountWriteRules.PICKER_PIN_TOAST, vm.state.value.toast!!.text)
        assertEquals(true, store.accounts().first { it.name == "گوشت و پروتئین" }.pinned)
        assertTrue(vm.state.value.pickerState!!.pinned.any { it.name == "گوشت و پروتئین" })
        // انتخابگر باز می‌ماند و سرگروه باز همان است.
        assertTrue(vm.state.value.pickerState!!.parents.first { it.item.name == "اغذیه" }.expanded)
        assertEquals(1, store.accounts().count { it.name == "گوشت و پروتئین" && it.pinned == true })
        vm.consumeToast()
        vm.pickerPin(key(vm, "گوشت و پروتئین"))
        assertEquals(AccountWriteRules.PICKER_UNPIN_TOAST, vm.state.value.toast!!.text)
        assertEquals(false, store.accounts().first { it.name == "گوشت و پروتئین" }.pinned)
        assertEquals(0, store.stored.writes)
    }

    @Test
    fun pinLimitShowsTheToastAndWritesNothing() {
        val store = AccountActionsTestStore()
        val vm = documentForm(store)
        vm.open("expense")
        vm.openPicker(1)
        val pinnedBefore = store.accounts().count { it.pinned == true }
        val candidates = store.accounts().filter { it.group == "expense" && it.parentId != null && it.active != false && it.pinned != true }
        candidates.take(AccountWriteRules.PIN_LIMIT - pinnedBefore).forEach { store.editAccounts.let { use -> kotlinx.coroutines.runBlocking { use.togglePin(it.position) } } }
        assertEquals(AccountWriteRules.PIN_LIMIT, store.accounts().count { it.pinned == true })
        vm.pickerTab("expense")
        vm.pickerToggle(key(vm, "خودرو"))
        val target = rows(vm.state.value.pickerState!!).first { !it.pinned && it.name == "کارواش و نظافت" }
        vm.pickerPin(target.key)
        assertEquals(AccountWriteRules.PICKER_PIN_LIMIT_TOAST, vm.state.value.toast!!.text)
        assertEquals(AccountWriteRules.PIN_LIMIT, store.accounts().count { it.pinned == true })
    }

    @Test
    fun addDetailFromThePickerSavesAndOpensItsParent() {
        val store = AccountActionsTestStore()
        val vm = documentForm(store)
        val accounts = store.viewModel()
        vm.open("expense")
        vm.openPicker(1)
        vm.pickerSearch("کافه")
        val before = store.accounts().size
        vm.pickerAdd(key(vm, "اغذیه")) { group, parent -> accounts.openPickerForm(group, parent, vm::pickerAccountSaved) }
        val form = accounts.state.value.form!!
        assertEquals("تعریف تفضیلی جدید", form.title)
        assertEquals("اغذیه", form.parentName)
        assertFalse("B197: فرم کد حساب را نشان نمی‌دهد", form.toString().contains("50107"))
        accounts.submit()
        assertTrue(accounts.state.value.form!!.nameInvalid)
        assertEquals(before, store.accounts().size)
        accounts.setName("آجیل و خشکبار")
        accounts.submit()
        assertNull(accounts.state.value.form)
        val added = store.accounts().last()
        assertEquals("آجیل و خشکبار", added.name)
        assertEquals("50107", added.code)
        assertEquals(LegacyId("1", true), added.parentId)
        val picker = vm.state.value.pickerState!!
        assertEquals("", picker.query)
        val parent = picker.parents.first { it.item.name == "اغذیه" }
        assertTrue(parent.expanded)
        assertTrue(parent.children.any { it.name == "آجیل و خشکبار" })
        assertEquals("حساب «آجیل و خشکبار» با موفقیت ثبت شد ✨", vm.state.value.toast!!.text)
        assertEquals(0, store.stored.writes)
    }

    @Test
    fun addRootInAFlatGroupHasNoParentAndSwitchesToTheRecordGroup() {
        val store = AccountActionsTestStore()
        val vm = documentForm(store)
        val accounts = store.viewModel()
        vm.open("expense")
        vm.openPicker(2)
        val tab = vm.state.value.pickerState!!.tabs.first { !it.active }.id
        vm.pickerTab(tab)
        vm.pickerAdd(null) { group, parent ->
            assertEquals(tab, group)
            assertNull(parent)
            accounts.openPickerForm(group, parent, vm::pickerAccountSaved)
        }
        val form = accounts.state.value.form!!
        assertNull(form.parentName)
        if (form.bank) {
            accounts.closeForm()
            assertNull(accounts.state.value.form)
            return
        }
        accounts.setName("صندوق دوم")
        accounts.submit()
        val added = store.accounts().last()
        assertEquals(tab, added.group)
        assertEquals("صندوق دوم", added.name)
        val picker = vm.state.value.pickerState!!
        assertTrue(picker.tabs.first { it.id == tab }.active)
        assertTrue(rows(picker).any { it.name == "صندوق دوم" })
        assertFalse(rows(picker).isEmpty())
    }

    @Test
    fun formWithoutWriteUseCaseDoesNothing() {
        val store = AccountActionsTestStore()
        val vm = AddTransactionViewModel(
            AddTransactionUseCase(Keys, LedgerAccountsSource(store.accountRepository()), Writer, { 1796682320297 }, { "09:05:07" }),
            store.stored,
            { JalaliDate(1405, 9, 17) },
            store.pickerAccounts(),
        )
        vm.open("expense")
        vm.openPicker(1)
        vm.pickerToggle(key(vm, "اغذیه"))
        vm.pickerPin(key(vm, "گوشت و پروتئین"))
        var opened = false
        vm.pickerAdd(null) { _, _ -> opened = true }
        assertFalse(opened)
        assertNull(vm.state.value.toast)
        assertEquals(false, store.accounts().first { it.name == "گوشت و پروتئین" }.pinned)
    }
}

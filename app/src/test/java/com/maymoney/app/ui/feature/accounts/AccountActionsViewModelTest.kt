package com.maymoney.app.ui.feature.accounts

import com.maymoney.app.data.mapper.AccountJsonMapper
import com.maymoney.app.domain.usecase.accounts.AccountFormRules
import com.maymoney.app.domain.usecase.accounts.AccountWriteRules
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.jsonPrimitive
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * کنش‌های نوشتن «سرفصل حساب‌ها» (فاز C، C-3) در [AccountsViewModel] روی مخزن واقعی و DAO درون‌حافظه: سنجاق، فعال/غیرفعال، افزودن
 * تفضیلی، ویرایش، فرم بانکی (B73)، حذف با دو پرسش و «برگرداندن» (B70/B74)، قفل و سقف سنجاق؛ `kv_store`/تنظیمات نوشته نمی‌شوند.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class AccountActionsViewModelTest {
    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    private fun keyOf(vm: AccountsViewModel, name: String): Int {
        val s = vm.state.value
        val rows = s.pinned + s.flat + s.parents.flatMap { listOf(it.item) + it.children }
        return rows.first { it.name == name }.key
    }

    @Test
    fun pinAndActivateWriteOnlyTheTappedAccount() {
        val store = AccountActionsTestStore()
        val vm = store.viewModel()
        val food = keyOf(vm, "اغذیه")
        vm.toggle(food)
        val fruit = keyOf(vm, "میوه و سبزیجات")
        vm.pin(fruit)
        assertTrue(vm.state.value.parents.first().children.first { it.name == "میوه و سبزیجات" }.pinned)
        assertEquals(true, store.accounts().first { it.name == "میوه و سبزیجات" }.pinned)
        vm.toggleActive(keyOf(vm, "میوه و سبزیجات"))
        assertFalse(vm.state.value.parents.first().children.first { it.name == "میوه و سبزیجات" }.dimmed)
        assertEquals(0, store.stored.writes)
    }

    @Test
    fun addDetailValidatesThenAppendsAndKeepsTheParentOpen() {
        val store = AccountActionsTestStore()
        val vm = store.viewModel()
        val before = store.accounts().size
        vm.toggle(keyOf(vm, "اغذیه"))
        vm.add(keyOf(vm, "اغذیه"))
        var form = vm.state.value.form!!
        assertEquals("تعریف تفضیلی جدید", form.title)
        assertEquals("اغذیه", form.parentName)
        assertFalse("B197: فرم کد حساب را نشان نمی‌دهد", form.toString().contains("50107"))
        assertEquals("۰/۲۵", form.nameCount)
        vm.submit()
        form = vm.state.value.form!!
        assertTrue(form.nameInvalid)
        assertEquals(before, store.accounts().size)
        vm.setName("شیرینی‌فروشی محله")
        vm.setPicture("🍰")
        vm.submit()
        assertNull(vm.state.value.form)
        val added = store.accounts().last()
        assertEquals("شیرینی‌فروشی محله", added.name)
        assertEquals("50107", added.code)
        assertEquals("🍰", added.picture)
        assertTrue(vm.state.value.parents.first { it.item.name == "اغذیه" }.children.any { it.name == "شیرینی‌فروشی محله" })
    }

    @Test
    fun editRootKeepsItsPlaceAndUnknownKeys() {
        val store = AccountActionsTestStore()
        val vm = store.viewModel()
        val key = keyOf(vm, "تست بی‌فرزند")
        val position = store.accounts().first { it.name == "تست بی‌فرزند" }.position
        vm.edit(key)
        val form = vm.state.value.form!!
        assertEquals("ویرایش حساب", form.title)
        assertEquals("نام سرفصل اصلی / گروه", form.nameLabel)
        vm.setName("تست تازه")
        vm.submit()
        assertEquals("تست تازه", store.accounts()[position].name)
        assertEquals(store.accounts().size, store.accounts().map { it.position }.distinct().size)
    }

    @Test
    fun bankFormNeedsBankAndNumberAndNamesTheAccountWithLatinDigits() {
        val store = AccountActionsTestStore()
        val vm = store.viewModel()
        vm.selectTab("bank")
        vm.add(null)
        assertEquals("تعریف حساب بانکی جدید", vm.state.value.form!!.title)
        vm.submit()
        assertEquals(AccountFormRules.ERROR_BANK, vm.state.value.form!!.error)
        assertTrue(vm.state.value.form!!.bankInvalid)
        vm.openBankPicker()
        assertEquals("۴۳ بانک و مؤسسه مالی", vm.state.value.bankPicker!!.countText)
        vm.bankSearch("ملت")
        assertEquals(listOf("بانک ملت"), vm.state.value.bankPicker!!.banks.map { it.name })
        vm.selectBank("بانک ملت")
        assertNull(vm.state.value.bankPicker)
        vm.submit()
        assertEquals(AccountFormRules.ERROR_ACCOUNT_NUMBER, vm.state.value.form!!.error)
        // B73: ارقام فارسی تایپ‌شده لاتین می‌شوند.
        vm.setAccountNumber("۰۰۹۹۱۲۳۴۵۶")
        vm.setTitle("حقوق")
        vm.openKeypad()
        "2500000".forEach { vm.keypadDigits(it.toString()) }
        vm.keypadConfirm()
        assertEquals("2,500,000", vm.state.value.form!!.balanceText)
        assertEquals("۱۰ رقم", vm.state.value.form!!.accountDigits)
        vm.submit()
        assertNull(vm.state.value.form)
        val saved = AccountJsonMapper.toJson(store.accounts().last())
        assertEquals("بانک ملت (حقوق) - ۱۲۳۴۵۶", saved["name"]!!.jsonPrimitive.content)
        assertEquals("0099123456", saved["accountNumber"]!!.jsonPrimitive.content)
        assertEquals("2500000", saved["initialBalance"]!!.jsonPrimitive.content)
        assertEquals("🏦", saved["picture"]!!.jsonPrimitive.content)
    }

    @Test
    fun b70DeleteAsksTwiceThenDeletesAndUndoRestoresInPlace() {
        val store = AccountActionsTestStore()
        val vm = store.viewModel()
        val before = store.accounts().map { it.name }
        vm.selectTab("person")
        vm.delete(keyOf(vm, "علی رضایی"))
        assertTrue(vm.state.value.dialog is AccountDialogUi.Delete)
        vm.dialogConfirm()
        assertEquals(AccountDialogUi.Confirm(AccountWriteRules.DELETE_CONFIRM), vm.state.value.dialog)
        vm.dialogConfirm()
        assertNull(vm.state.value.dialog)
        assertFalse("علی رضایی" in store.accounts().map { it.name })
        val toast = vm.state.value.toast!!
        assertEquals("حساب یا سرفصل حذف شد", toast.text)
        assertTrue(toast.hasUndo)
        vm.undo()
        assertEquals(before, store.accounts().map { it.name })
        assertNull(vm.state.value.toast)
    }

    @Test
    fun usedAccountIsDeactivatedAndLockedAccountOnlyAlerts() {
        val store = AccountActionsTestStore(used = listOf("علی رضایی"))
        val vm = store.viewModel()
        vm.selectTab("person")
        vm.delete(keyOf(vm, "علی رضایی"))
        vm.dialogConfirm()
        assertEquals(AccountDialogUi.Confirm(AccountWriteRules.USED_CONFIRM), vm.state.value.dialog)
        vm.dialogConfirm()
        val ali = store.accounts().first { it.name == "علی رضایی" }
        assertEquals(false, ali.active)
        assertEquals(false, ali.pinned)
        assertNull(vm.state.value.toast)

        vm.selectTab("expense")
        vm.toggle(keyOf(vm, "اغذیه"))
        val count = store.accounts().size
        vm.delete(keyOf(vm, "خرید روزانه و سوپرمارکت"))
        vm.dialogConfirm()
        assertEquals(AccountDialogUi.Alert(AccountWriteRules.LOCKED_ALERT), vm.state.value.dialog)
        vm.dialogConfirm()
        assertNull(vm.state.value.dialog)
        assertEquals(count, store.accounts().size)
    }

    @Test
    fun backClosesTheTopLayerFirst() {
        val store = AccountActionsTestStore()
        val vm = store.viewModel()
        vm.selectTab("bank")
        vm.add(null)
        vm.openBankPicker()
        vm.openKeypad()
        assertNotNull(vm.state.value.keypad)
        assertTrue(vm.back())
        assertNull(vm.state.value.keypad)
        assertTrue(vm.back())
        assertNull(vm.state.value.bankPicker)
        assertTrue(vm.back())
        assertNull(vm.state.value.form)
        assertFalse(vm.back())
    }
}

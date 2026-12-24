package com.maymoney.app.ui.feature.addtransaction

import com.maymoney.app.data.mapper.AccountExtraFields
import com.maymoney.app.domain.JalaliDate
import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.StoredValue
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.model.TransactionListKey
import com.maymoney.app.domain.repository.AccountRepository
import com.maymoney.app.domain.repository.BankLogoRepository
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.repository.TransactionListRepository
import com.maymoney.app.domain.repository.TransactionWriteRepository
import com.maymoney.app.domain.usecase.ledger.LedgerAccountsSource
import com.maymoney.app.domain.usecase.transactions.AddTransactionUseCase
import com.maymoney.app.domain.usecase.transactions.GetPickerAccountsUseCase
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
 * روش «چک صیادی» فرم سند (فاز C، C-4b): زبانهٔ روش، 096 (سررسید امروز)، 136 (کارمزد خاموش)، «+N ماه» (`lr`)، انتخابگر «انتخاب بانک دسته
 * چک»، خطاهای درون‌فیلد و ثبت فقط با نویسندهٔ Native (رکورد `Xs` با شیء `check`). هیچ نوشتنی در `stored_values` نیست.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class CheckFormViewModelTest {
    private fun account(id: Int, group: String, name: String, system: Boolean? = null, picture: String? = null) = Account(
        sourceKey = "hesabno:accounts_v5", position = id, id = LegacyId(id.toString(), true), group = group, code = "5$id",
        name = name, picture = picture, parentId = null, active = true, pinned = null,
        system = system, locked = null, initialBalance = null, nature = null, extraJson = "{\"parentId\":null}",
    )

    private val accounts = listOf(
        account(1, "bank", "ملت"), account(2, "cash", "صندوق"), account(10, "expense", "اجاره"), account(20, "person", "علی"),
        account(22, "asset", "اسناد دریافتنی", system = true, picture = "📄"), account(23, "liability", "اسناد پرداختنی", system = true, picture = "🧾"),
    )

    private object NoLogos : BankLogoRepository {
        override suspend fun logo(shortName: String): ByteArray? = null
    }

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
        override suspend fun append(transaction: Transaction): Transaction = transaction.copy(position = 0).also { written += it }
    }

    private class Stored : StoredValueRepository {
        var writes = 0
        override suspend fun get(storageKey: String): StoredValue? = null
        override suspend fun getAll() = emptyList<StoredValue>()
        override suspend fun save(value: StoredValue) { writes++ }
    }

    private val writer = Writer()
    private val stored = Stored()
    private val today = JalaliDate(1405, 9, 16)
    private fun viewModel() = AddTransactionViewModel(
        AddTransactionUseCase(Keys(), LedgerAccountsSource(Accounts(accounts)), writer, { 1796682320297 }, { "11:00:00" }),
        stored,
        { today },
        GetPickerAccountsUseCase(
            LedgerAccountsSource(Accounts(accounts)), NoLogos,
            AccountExtraFields::isExplicitRoot, AccountExtraFields::description, AccountExtraFields::bankName,
        ),
    )

    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    private fun AddTransactionViewModel.pick(which: Int, group: String, name: String) {
        openPicker(which)
        pickerTab(group)
        val picker = state.value.pickerState!!
        choose((picker.parents.map { it.item } + picker.flat).single { it.name == name }.key)
    }

    @Test
    fun checkTabShowsTheSectionWithTodayDueAndHidesTheFee() {
        val vm = viewModel()
        vm.open("expense")
        vm.keypadClose()
        vm.toggleFee()
        vm.keypadClose()
        assertTrue(vm.state.value.feeEnabled)
        vm.setMethod("check")
        val s = vm.state.value
        assertEquals("check", s.method)
        assertEquals("ثبت هزینه‌ها و مبالغ پرداختی (با چک صیادی)", s.subtitle)
        assertEquals("ثبت سند هزینه", s.submitLabel)
        assertFalse("136: fee off", s.feeEnabled)
        val check = s.check!!
        assertEquals("چک صادرشده (پرداختی)", check.chip)
        assertEquals("اسناد پرداختنی", check.systemName)
        assertEquals(null, check.systemHint)
        assertEquals("🧾", check.systemPicture)
        assertEquals("در جریان", check.statusLabel)
        assertEquals("سررسید: ۱۴۰۵/۰۹/۱۶", check.dueBadge)
        assertEquals("(امروز) دوشنبه ۱۶ آذر ۱۴۰۵", check.dueLabel)
        vm.quickDue(6)
        assertEquals("سررسید: ۱۴۰۶/۰۳/۱۶", vm.state.value.check!!.dueBadge)
        vm.dueShift(1)
        assertEquals("سررسید: ۱۴۰۶/۰۳/۱۷", vm.state.value.check!!.dueBadge)
        vm.openDuePicker()
        assertTrue(vm.state.value.datePicker!!.due)
        vm.setDate(JalaliDate(1405, 12, 1))
        assertEquals("سررسید: ۱۴۰۵/۱۲/۰۱", vm.state.value.check!!.dueBadge)
        assertEquals("1405/09/16", vm.state.value.dateRaw)
        vm.setMethod("normal")
        assertNull(vm.state.value.check)
        assertEquals("ثبت هزینه‌ها و مبالغ پرداختی", vm.state.value.subtitle)
    }

    @Test
    fun incomeHasNoChipAndTheReceivableSystemAccount() {
        val vm = viewModel()
        vm.open("income")
        vm.setMethod("check")
        val check = vm.state.value.check!!
        assertNull(check.chip)
        assertEquals("اسناد دریافتنی", check.systemName)
        assertEquals(CheckFormUi.SYSTEM_HINT, check.systemHint)
        assertEquals("ثبت وجوه دریافتی یا واریزی به حساب‌ها (با چک صیادی)", vm.state.value.subtitle)
    }

    @Test
    fun emptySubmitShowsTheCheckErrorsAndWritesNothing() {
        val vm = viewModel()
        vm.open("expense")
        vm.setMethod("check")
        vm.submit()
        val s = vm.state.value
        assertEquals(
            listOf("مبلغ چک وارد نشده است.", "پرداخت به: انتخاب نشده است.", "شماره سریال برگ چک وارد نشده است.", "حساب بانکی صاحب دسته‌چک انتخاب نشده است."),
            s.errors,
        )
        assertEquals("لطفاً مبلغ چک را وارد فرمایید.", s.fieldErrors["amount"])
        assertEquals("شماره برگ چک الزامی است.", s.fieldErrors["checkNumber"])
        assertEquals("لطفاً حساب بانکی صاحب دسته‌چک را انتخاب فرمایید.", s.fieldErrors["checkBank"])
        assertTrue(writer.written.isEmpty())
        // زبانهٔ روش خطاهای نشان‌داده را پاک می‌کند (`Et(!1)`).
        vm.setMethod("normal")
        assertFalse(vm.state.value.showErrors)
    }

    @Test
    fun validExpenseCheckIsWrittenWithTheCheckObject() {
        val vm = viewModel()
        vm.open("expense")
        vm.setAmount("12500000")
        vm.pick(1, "expense", "اجاره")
        vm.setMethod("check")
        vm.openPicker(4)
        val picker = vm.state.value.pickerState!!
        assertEquals("انتخاب بانک دسته چک", picker.title)
        assertEquals(listOf("bank"), picker.tabs.map { it.id })
        vm.choose(picker.flat.single { it.name == "ملت" }.key)
        assertEquals("ملت", vm.state.value.check!!.checkBankName)
        vm.setCheckNumber(" 123 ")
        vm.setSayadiId("12345678901234567890")
        assertEquals("1234567890123456", vm.state.value.check!!.sayadiId)
        vm.quickDue(1)
        vm.submit()
        val t = writer.written.single()
        assertEquals("check", t.method)
        assertEquals("اسناد پرداختنی", t.account)
        assertEquals("اجاره", t.title)
        assertEquals(12500000L, t.amount)
        assertNull(t.feeAmount)
        val c = t.check!!
        assertEquals("123", c.number)
        assertEquals("1234567890123456", c.sayadiId)
        assertEquals("1405/10/16", c.dueDate)
        assertEquals("ملت", c.bank)
        assertEquals("ملت", c.linkedBank)
        assertEquals("in_progress", c.status)
        assertEquals(0, stored.writes)
    }

    @Test
    fun incomeCheckRequiresTheIssuerBank_B85() {
        val vm = viewModel()
        vm.open("income")
        vm.setAmount("300000")
        vm.pick(1, "person", "علی")
        vm.setMethod("check")
        vm.setCheckNumber("8899")
        vm.submit()
        assertEquals(listOf("بانک و شعبه صادرکنندهٔ چک وارد نشده است."), vm.state.value.errors)
        assertEquals("بانک و شعبه صادرکنندهٔ چک الزامی است.", vm.state.value.fieldErrors["checkIssuerBank"])
        assertTrue(writer.written.isEmpty())
        vm.setIssuerBank("بانک تجارت")
        vm.submit()
        val t = writer.written.single()
        assertEquals("اسناد دریافتنی", t.account)
        assertEquals("بانک تجارت", t.check!!.bank)
        assertNull(t.check!!.linkedBank)
    }

    @Test
    fun transferAndCompoundIgnoreTheCheckMethod() {
        val vm = viewModel()
        vm.open("transfer")
        vm.setMethod("check")
        assertEquals("normal", vm.state.value.method)
        assertNull(vm.state.value.check)
        val vm2 = viewModel()
        vm2.open("expense")
        vm2.setMethod("check")
        vm2.setCompound(true)
        assertNull(vm2.state.value.check)
        vm2.setCompound(false)
        assertEquals("ثبت هزینه‌ها و مبالغ پرداختی (با چک صیادی)", vm2.state.value.subtitle)
    }
}

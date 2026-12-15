package com.maymoney.app.ui.feature.addtransaction

import com.maymoney.app.domain.JalaliDate
import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.StoredValue
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.model.TransactionListKey
import com.maymoney.app.data.mapper.AccountExtraFields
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AddTransactionViewModelTest {
    /** سرفصل ریشه مثل WebView `parentId: null` صریح دارد (در extraJson). */
    private fun account(id: Int, group: String, name: String, active: Boolean = true, parent: Int? = null) = Account(
        sourceKey = "hesabno:accounts_v5", position = id, id = LegacyId(id.toString(), true), group = group, code = "5$id",
        name = name, picture = null, parentId = parent?.let { LegacyId(it.toString(), true) }, active = active, pinned = null,
        system = null, locked = null, initialBalance = null, nature = null, extraJson = if (parent == null) "{\"parentId\":null}" else null,
    )

    private val accounts = listOf(
        account(1, "bank", "ملت"), account(2, "cash", "صندوق"), account(3, "bank", "بسته", active = false),
        account(10, "expense", "خوراک"), account(12, "expense", "نان", parent = 10), account(11, "income", "حقوق"),
        account(20, "person", "علی"),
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
        GetPickerAccountsUseCase(
            LedgerAccountsSource(Accounts(accounts)), NoLogos,
            AccountExtraFields::isExplicitRoot, AccountExtraFields::description, AccountExtraFields::bankName,
        ),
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
        assertEquals("ثبت سند هزینه", s.submitLabel)
        // انتخابگر درختی (۵ه-۱): زبانه‌های `sl` مجاز، سرگروه بسته با «تفصیلی»، باز شدن با لمس.
        vm.openPicker(1)
        val picker = vm.state.value.pickerState!!
        assertEquals("پرداخت به:", picker.title)
        assertEquals(listOf("هزینه‌ها", "اشخاص", "دارایی‌ها", "بدهی‌ها", "سرمایه"), picker.tabs.map { it.label })
        assertEquals("expense", picker.tabs.single { it.active }.id)
        assertEquals("۲ سرفصل/حساب", picker.countText)
        assertEquals(listOf("خوراک"), picker.parents.map { it.item.name })
        assertFalse(picker.parents.single().expanded)
        vm.pickerToggle(picker.parents.single().item.key)
        assertEquals(listOf("نان"), vm.state.value.pickerState!!.parents.single().children.map { it.name })
        vm.pickerTab("person")
        assertEquals(listOf("علی"), vm.state.value.pickerState!!.flat.map { it.name })
        vm.openPicker(0)
        assertEquals(null, vm.state.value.pickerState)
        // حساب غیرفعال در انتخابگر نیست.
        vm.openPicker(2)
        assertEquals(listOf("ملت"), vm.state.value.pickerState!!.flat.map { it.name })
        vm.pickerTab("cash")
        assertEquals(listOf("صندوق"), vm.state.value.pickerState!!.flat.map { it.name })
        vm.pickerSearch("zz")
        assertTrue(vm.state.value.pickerState!!.flat.isEmpty())
        vm.openPicker(0)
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
        // خطاهای درون‌فیلد WebView و فوکوس نخستین خطا (مبلغ) که صفحه‌کلید مبلغ را باز می‌کند (`Bt` در 067 + 214).
        assertEquals(
            mapOf("amount" to "لطفاً مبلغ تراکنش را وارد فرمایید.", "party" to "لطفاً پرداخت به: را انتخاب کنید.", "wallet" to "لطفاً از حساب: را مشخص کنید."),
            vm.state.value.fieldErrors,
        )
        assertEquals(1, vm.state.value.keypad?.field)
        vm.keypadClose()

        vm.setAmount("۲۵۰۰۰۰")
        assertEquals("۲۵۰،۰۰۰", vm.state.value.amountText)
        vm.openPicker(1)
        // سرگروه کلی انتخاب نمی‌شود؛ لمس آن فقط بازش می‌کند.
        val root = vm.state.value.pickerState!!.parents.single().item
        vm.pickerToggle(root.key)
        vm.choose(vm.state.value.pickerState!!.parents.single().children.single().key)
        assertEquals(null, vm.state.value.pickerState)
        vm.openPicker(2)
        vm.choose(vm.state.value.pickerState!!.flat.single().key)
        assertEquals("نان", vm.state.value.partyName)
        assertEquals("ملت", vm.state.value.walletName)
        // باز کردن دوباره: انتخاب‌شده علامت دارد و والدش باز است.
        vm.openPicker(1)
        val reopened = vm.state.value.pickerState!!.parents.single()
        assertTrue(reopened.expanded)
        assertTrue(reopened.children.single().selected)
        vm.openPicker(0)
        vm.toggleFee()
        vm.submit()
        assertEquals(listOf("مبلغ کارمزد مشخص نشده است."), vm.state.value.errors)
        assertEquals(mapOf("fee" to "لطفاً مبلغ کارمزد را وارد کنید."), vm.state.value.fieldErrors)
        assertEquals(2, vm.state.value.keypad?.field)
        vm.keypadClose()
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

    /** ۵ه-۲: میانبر خانه فرم را با نوع، مبلغ، شرح و دو حساب قالب باز می‌کند (`initialShortcut`). */
    @Test
    fun shortcutTemplatePrefillsTheForm() {
        val vm = viewModel()
        vm.open("expense", com.maymoney.app.domain.model.TransactionTemplate("income", "1200000", "حقوق", "صندوق", "حقوق آذر", "حقوق ماهانه"))
        val s = vm.state.value
        assertEquals("income", s.type)
        assertEquals("ثبت دریافت", s.title)
        assertEquals("۱،۲۰۰،۰۰۰", s.amountText)
        assertEquals("حقوق", s.partyName)
        assertEquals("صندوق", s.walletName)
        assertEquals("حقوق آذر", s.description)
        vm.submit()
        assertEquals("حقوق آذر", writer.written.single().title)
        assertEquals(1_200_000L, writer.written.single().amount)
    }

    /** ۵ه-۳: صفحه‌کلید مبلغ با باز شدن فرم باز است؛ پیش‌نویس فقط با «تأیید» در فیلد می‌نشیند. */
    @Test
    fun amountKeypadCommitsTheDraftOnlyOnConfirm() {
        val vm = viewModel()
        vm.open("expense")
        assertEquals(AmountKeypadUiState(1, "۰", "ریال"), vm.state.value.keypad)
        listOf("1", "2", "000").forEach(vm::keypadDigits)
        assertEquals("۱۲٬۰۰۰", vm.state.value.keypad!!.display)
        assertEquals("", vm.state.value.amountText)
        vm.keypadBackspace()
        assertEquals("۱٬۲۰۰", vm.state.value.keypad!!.display)
        // بستن پیش‌نویس را دور می‌ریزد.
        vm.keypadClose()
        assertEquals(null, vm.state.value.keypad)
        assertEquals("", vm.state.value.amountText)
        vm.openKeypad(1)
        listOf("2", "5", "0", "000").forEach(vm::keypadDigits)
        vm.keypadConfirm()
        assertEquals(null, vm.state.value.keypad)
        assertEquals("۲۵۰،۰۰۰", vm.state.value.amountText)
        // باز کردن دوباره از مقدار فیلد شروع می‌کند؛ C پاک می‌کند ولی فیلد تا تأیید عوض نمی‌شود.
        vm.openKeypad(1)
        assertEquals("۲۵۰٬۰۰۰", vm.state.value.keypad!!.display)
        vm.keypadClear()
        assertEquals("۰", vm.state.value.keypad!!.display)
        assertEquals("۲۵۰،۰۰۰", vm.state.value.amountText)
        // کارمزد: همان صفحه‌کلید برای فیلد دوم.
        vm.toggleFee()
        // روشن کردن کارمزد صفحه‌کلید را برای «مبلغ کارمزد» باز می‌کند (فوکوس خودکار WebView).
        assertEquals(2, vm.state.value.keypad!!.field)
        vm.keypadClose()
        vm.openKeypad(2)
        assertEquals(2, vm.state.value.keypad!!.field)
        vm.keypadDigits("5")
        vm.keypadConfirm()
        assertEquals("۵", vm.state.value.feeText)
        assertEquals("۲۵۰،۰۰۰", vm.state.value.amountText)
        // باز شدن انتخابگر حساب صفحه‌کلید را می‌بندد.
        vm.openKeypad(1)
        vm.openPicker(1)
        assertEquals(null, vm.state.value.keypad)
        assertEquals(0, stored.writes)
        assertTrue(writer.written.isEmpty())
    }

    /** ۵ه-۳ب: حد تاریخ سند = پایان سال مالی فعال پیش از امروز؛ انتخابگر تقویمی فقط با «تأیید تاریخ» تاریخ را عوض می‌کند. */
    @Test
    fun fiscalLimitBoundsTheDateAndThePickerConfirmsIt() {
        val years = object : com.maymoney.app.domain.repository.FiscalYearRepository {
            override suspend fun getAll() = listOf(
                com.maymoney.app.domain.model.FiscalYear(
                    0, LegacyId("fy-1405", false), "سال مالی ۱۴۰۵", "1405/01/01", "1405/09/10", false, "active",
                    null, null, null, null, null, null,
                ),
            )
            override suspend fun replaceAll(items: List<com.maymoney.app.domain.model.FiscalYear>) = error("read-only")
            override suspend fun count() = 1
        }
        val vm = AddTransactionViewModel(
            AddTransactionUseCase(Keys(), LedgerAccountsSource(Accounts(accounts)), writer, { 1796682320297 }, { "09:05:07" }),
            stored,
            { today },
            GetPickerAccountsUseCase(
                LedgerAccountsSource(Accounts(accounts)), NoLogos,
                AccountExtraFields::isExplicitRoot, AccountExtraFields::description, AccountExtraFields::bankName,
            ),
            com.maymoney.app.domain.usecase.transactions.GetTransactionDateLimitUseCase(years, stored),
        )
        vm.open("expense")
        assertEquals("1405/09/10", vm.state.value.dateRaw)
        assertFalse(vm.state.value.canGoNext)
        vm.nextDay()
        assertEquals("1405/09/10", vm.state.value.dateRaw)
        vm.previousDay()
        assertTrue(vm.state.value.canGoNext)
        vm.openDatePicker()
        val picker = vm.state.value.datePicker!!
        assertEquals(JalaliDate(1405, 9, 9), picker.value)
        assertEquals(today, picker.today)
        assertEquals(JalaliDate(1405, 9, 10), picker.maxDate)
        // باز شدن تقویم صفحه‌کلید مبلغ را می‌بندد.
        assertEquals(null, vm.state.value.keypad)
        vm.closeDatePicker()
        assertEquals(null, vm.state.value.datePicker)
        assertEquals("1405/09/09", vm.state.value.dateRaw)
        vm.openDatePicker()
        vm.setDate(JalaliDate(1405, 9, 1))
        assertEquals(null, vm.state.value.datePicker)
        assertEquals("1405/09/01", vm.state.value.dateRaw)
        assertEquals("یکشنبه ۱ آذر ۱۴۰۵", vm.state.value.dateLabel)
        assertEquals(0, stored.writes)
    }
}

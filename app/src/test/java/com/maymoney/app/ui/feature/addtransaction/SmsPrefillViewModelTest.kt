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
/**
 * B178 (دریافت پیامک با برنامهٔ بسته، رفتار تازه): فرم سند از اعلان پیامک تاریخ و ساعت پیامک را می‌گیرد (تاریخ دیرتر از حد ⇒ حد)
 * و حساب ردیف دوم برای به خاطر سپردن (B177) خوانده می‌شود؛ فرم عادی همان ساعت لحظهٔ ثبت را دارد.
 */
class SmsPrefillViewModelTest {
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

    // سرفصل را کاربر انتخاب می‌کند؛ آزمون آن را با `to` می‌دهد تا سند معتبر باشد (زیرسرفصل «نان»؛ سرگروه «خوراک» انتخاب‌پذیر نیست).
    private fun smsTemplate(date: String?, time: String?, to: String = "نان") = com.maymoney.app.domain.model.TransactionTemplate(
        type = "expense", amount = "1200000", to = to, from = "ملت", description = "بانک ملت - برداشت", name = "", date = date, time = time,
    )

    @Test
    fun smsDateAndTimeReachTheSavedDocument() {
        val vm = viewModel()
        vm.open("expense", smsTemplate("1405/09/15", "16:36:40"))
        assertEquals("ملت", vm.state.value.walletName)
        assertEquals("ملت", vm.walletAccount()?.name)
        assertEquals("بانک ملت - برداشت", vm.state.value.description)
        assertTrue(vm.state.value.canGoNext)
        vm.submit()
        val t = writer.written.single()
        assertEquals("1405/09/15", t.date)
        assertEquals("16:36:40", t.time)
        assertEquals(1_200_000L, t.amount)
    }

    @Test
    fun futureSmsDateIsClampedAndPlainFormsKeepTheSaveTime() {
        val vm = viewModel()
        vm.open("expense", smsTemplate("1405/10/01", null))
        assertFalse(vm.state.value.canGoNext)
        vm.open("expense")
        assertEquals(null, vm.walletAccount())
        vm.open("expense", com.maymoney.app.domain.model.TransactionTemplate("expense", "5000", "نان", "ملت", "", ""))
        vm.submit()
        assertEquals("1405/09/17", writer.written.single().date)
        assertEquals("09:05:07", writer.written.single().time)
    }
}

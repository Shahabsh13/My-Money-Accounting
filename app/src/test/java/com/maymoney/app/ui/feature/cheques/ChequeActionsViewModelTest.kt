package com.maymoney.app.ui.feature.cheques

import com.maymoney.app.data.local.db.TransactionRunner
import com.maymoney.app.data.mapper.ChequeRecordMapper
import com.maymoney.app.data.mapper.TransactionJsonMapper
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.data.mapper.toDomain
import com.maymoney.app.data.repository.ChequeWriteRepositoryImpl
import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.ChequeRecord
import com.maymoney.app.domain.model.ChequeReplacementPayment
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.PickerAccount
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.repository.AccountRepository
import com.maymoney.app.domain.repository.ChequePageRepository
import com.maymoney.app.domain.usecase.cheques.ChequeWriteRules
import com.maymoney.app.domain.usecase.cheques.EditChequesUseCase
import com.maymoney.app.domain.usecase.cheques.GetChequePageUseCase
import com.maymoney.app.domain.usecase.ledger.LedgerAccountsSource
import com.maymoney.app.transactions.JdbcTransactionDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * کنش‌های نوشتن «مدیریت چک‌ها» در [ChequesViewModel] (فاز C، برش C-4) روی SQLite واقعی با اسناد fixture C-4
 * (`cheques/js-cheque-write-fixtures.json`): پنجرهٔ پاس با تاریخ 142، انتخابگر وصول، پنجرهٔ «وضعیت چک N»، قفل 143 (پیام کهربایی بی
 * نوشتن)، تأیید 004 «لغو ثبت پرداخت با حساب دیگر»، «برگشت به در جریان» (135)، «برگشت زدن» چک دریافتی (B82) و «پیگیری برگشت چک» با
 * «ثبت پرداخت جایگزین» (خطای مبلغ پیش از نوشتن). هر نوشتن فقط از مسیر [EditChequesUseCase] است.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ChequeActionsViewModelTest {
    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    private val documents: List<Transaction> by lazy {
        val text = javaClass.getResourceAsStream("/cheques/js-cheque-write-fixtures.json")!!.bufferedReader(Charsets.UTF_8).readText()
        LegacyJson.parseToJsonElement(text).jsonObject["transactions"]!!.jsonArray.mapIndexed { i, o -> TransactionJsonMapper.fromJson(o.jsonObject, i) }
    }

    private object DirectRunner : TransactionRunner {
        override suspend fun inTransaction(block: suspend () -> Unit) = block()
    }

    private class FakeAccounts(private val list: List<Account>) : AccountRepository {
        override suspend fun getAll(): List<Account> = list
        override suspend fun getBySource(sourceKey: String): List<Account> = list
        override suspend fun count(): Int = list.size
        override suspend fun replaceAll(items: List<Account>) = error("read-only")
    }

    private class PageRepo(private val dao: JdbcTransactionDao) : ChequePageRepository {
        private suspend fun rows() = dao.rows().map { it.toDomain() }
        override suspend fun getChequeRecords(): List<ChequeRecord> = rows().mapNotNull(ChequeRecordMapper::record)
        override suspend fun getReplacementPayments(): List<ChequeReplacementPayment> = rows().mapNotNull(ChequeRecordMapper::replacement)
    }

    private fun account(position: Int, group: String, name: String, active: Boolean? = true) =
        Account("hesabno:accounts_v5", position, LegacyId("${100 + position}", true), group, null, name, null, null, active, null, null, null, null, null, null)

    private val accounts = listOf(account(0, "cash", "صندوق"), account(1, "bank", "بانک ملت"), account(2, "bank", "بانک بسته", false), account(3, "expense", "خرید"))

    private fun setup(): Pair<JdbcTransactionDao, ChequesViewModel> {
        val dao = JdbcTransactionDao(documents)
        val stored = ChequesTestData.Stored(mutableMapOf())
        val edit = EditChequesUseCase(
            ChequeWriteRepositoryImpl(dao, DirectRunner, Dispatchers.Unconfined),
            LedgerAccountsSource(FakeAccounts(accounts)),
            clock = { 1_796_977_805_000L },
            timeOfDay = { "12:00:05" },
        )
        val vm = ChequesViewModel(
            getChequePage = GetChequePageUseCase(PageRepo(dao), ChequesTestData.logos),
            storedValues = stored,
            editCheques = edit,
            pickerAccounts = { accounts.map { PickerAccount(it, false, null, null) } },
            today = { "1405/09/20" },
        )
        return dao to vm
    }

    private suspend fun JdbcTransactionDao.doc(position: Int) = rows()[position].toDomain()

    @Test
    fun passDialogClearsAPaidChequeWithTheSettlementDate() = kotlinx.coroutines.runBlocking {
        val (dao, vm) = setup()
        vm.onCardAction(ChequeUnwiredAction.CONFIRM, 1)
        val pass = vm.state.value.pass!!
        assertEquals("۲۰۰", pass.numberText)
        assertEquals("بانک صادرات", pass.bankText)
        // سررسید ۱۴۰۵/۰۹/۲۵ پس از امروز: تاریخ پیش‌فرض همان سررسید است و «روز قبل» بسته است (142).
        val settlement = vm.state.value.settlement!!
        assertEquals("وصول: ۱۴۰۵/۰۹/۲۵", settlement.badge)
        assertTrue(!settlement.canPrevious)
        vm.settlementShift(1)
        assertEquals("وصول: ۱۴۰۵/۰۹/۲۶", vm.state.value.settlement!!.badge)
        vm.passConfirm()
        val doc = dao.doc(1)
        assertEquals("cleared", doc.check?.status)
        assertEquals("بانک صادرات", doc.account)
        assertNull(vm.state.value.pass)
        assertEquals("چک شماره 200 پاس شد", vm.state.value.toast?.text)
        assertEquals(1, vm.state.value.writeCount)
    }

    @Test
    fun receivedChequeOpensThePickerAndClearsToTheChosenAccount() = kotlinx.coroutines.runBlocking {
        val (dao, vm) = setup()
        vm.cardPass(0)
        val picker = vm.state.value.picker!!
        assertEquals("تایید وصول چک به حساب", picker.title)
        assertTrue(vm.state.value.pickerSubtitle!!.startsWith("انتخاب حساب بانکی جهت واریز و افزایش موجودی به مبلغ "))
        assertNotNull(vm.state.value.settlement)
        vm.pickerChoose(1)
        val doc = dao.doc(0)
        assertEquals("cleared", doc.check?.status)
        assertEquals("بانک ملت", doc.account)
        assertNull(vm.state.value.picker)
        assertNull(vm.state.value.settlement)
        assertEquals("چک شماره 100 وصول شد", vm.state.value.toast?.text)
    }

    @Test
    fun statusSheetAndLockNotice() = kotlinx.coroutines.runBlocking {
        val (dao, vm) = setup()
        vm.onCardAction(ChequeUnwiredAction.CHANGE_STATUS, 11)
        val sheet = vm.state.value.statusSheet!!
        assertEquals("۱۲۰۰", sheet.numberText)
        assertEquals("in_bank", sheet.current)
        vm.statusOption("in_progress")
        assertNull(vm.state.value.statusSheet)
        assertEquals("in_progress", dao.doc(11).check?.status)

        // سند ۸ (چک با پرداخت جایگزین) قفل 143 دارد: فقط پیام کهربایی، بی پنجره و بی نوشتن.
        val before = dao.rows()
        vm.onCardAction(ChequeUnwiredAction.CHANGE_STATUS, 7)
        assertNull(vm.state.value.statusSheet)
        assertTrue(vm.state.value.notice!!.text.startsWith("تغییر وضعیت این چک انجام نشد."))
        vm.cardPass(7)
        assertNull(vm.state.value.pass)
        assertEquals(before, dao.rows())
        vm.consumeNotice()
        assertNull(vm.state.value.notice)
    }

    @Test
    fun confirmDialogsForCancelResolutionAndResume() = kotlinx.coroutines.runBlocking {
        val (dao, vm) = setup()
        vm.onCardAction(ChequeUnwiredAction.CANCEL_RESOLUTION, 6)
        assertEquals(ChequeWriteRules.CANCEL_RESOLUTION_CONFIRM, vm.state.value.confirm?.message)
        vm.confirmNo()
        assertEquals("cleared", dao.doc(6).check?.status)
        vm.onCardAction(ChequeUnwiredAction.CANCEL_RESOLUTION, 6)
        vm.confirmYes()
        assertNull(vm.state.value.confirm)
        assertEquals("bounced", dao.doc(6).check?.status)
        assertEquals("اسناد پرداختنی", dao.doc(6).account)

        // «برگشت به در جریان» کارت تراکنش برای چک برگشت‌خورده تأیید 135 می‌خواهد.
        vm.cardResume(4)
        assertEquals(ChequeWriteRules.RESUME_CONFIRM, vm.state.value.confirm?.message)
        vm.confirmYes()
        assertEquals("in_progress", dao.doc(4).check?.status)
    }

    @Test
    fun receivedChequeBouncesDirectly() = kotlinx.coroutines.runBlocking {
        val (dao, vm) = setup()
        vm.cardReturn(14)
        assertNull(vm.state.value.returnFlow)
        assertEquals("bounced", dao.doc(14).check?.status)
    }

    @Test
    fun returnFlowRegistersAReplacementPayment() = kotlinx.coroutines.runBlocking {
        val (dao, vm) = setup()
        vm.onCardAction(ChequeUnwiredAction.SETTLE_REMAINDER, 4)
        val flow = vm.state.value.returnFlow!!
        assertEquals(4, flow.position)
        assertTrue(!flow.settled)
        vm.returnAccount()
        val form = vm.state.value.returnFlow!!.payment!!
        assertEquals("بانک ملت", form.accountName)
        assertTrue(form.canSave)
        vm.paymentAmount("99999999999")
        vm.paymentSave()
        assertEquals(ChequeWriteRules.PAYMENT_AMOUNT_ERROR, vm.state.value.returnFlow!!.payment!!.error)
        assertEquals(documents.size, dao.rows().size)
        vm.paymentAmount("۲۰۰۰۰۰۰")
        assertNull(vm.state.value.returnFlow!!.payment!!.error)
        vm.paymentSave()
        assertNull(vm.state.value.returnFlow)
        val rows = dao.rows().map { it.toDomain() }
        assertEquals(documents.size + 1, rows.size)
        assertEquals(2_000_000L, rows.last().amount)
        assertEquals("بانک ملت", rows.last().account)
        assertEquals(1, vm.state.value.writeCount)
    }
}

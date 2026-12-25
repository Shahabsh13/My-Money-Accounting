package com.maymoney.app.ui.feature.loans

import com.maymoney.app.data.mapper.LoanWriteMapper
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.LoanDocumentDraft
import com.maymoney.app.domain.model.LoanPageTab
import com.maymoney.app.domain.usecase.loans.LoanWriteRules
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * کنش‌های نوشتن صفحهٔ وام‌ها (فاز C، C-5) در [LoansViewModel]: پنجرهٔ «پرداخت و تسویه قسط» (تاریخ امروز با سقف، حساب پیش‌فرض `Oe[0]`،
 * شرح)، لغو پرداخت، «ثبت دریافت وجه قرعه»، حذف با قفل 194 و قفل ویرایش؛ صفحه پس از هر نوشتن از انبار دوباره ساخته می‌شود.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class LoanActionsViewModelTest {
    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    @Test
    fun payWritesInstallmentAndDocumentThenRerenders() {
        val store = LoanActionsTestStore()
        val vm = LoanActionsTestStore.viewModel(store)
        vm.openSchedule(LegacyId("1", true))
        val row = vm.state.value.rows.first { !it.row.paid }
        assertEquals(5, row.row.position)
        vm.openPay(row.row.position)
        val pay = vm.state.value.pay!!
        assertEquals("وام مسکن", pay.loanName)
        assertEquals("قسط ۶ از ۱۲", pay.numberText)
        assertEquals("۱۰،۰۰۰،۰۰۰ ریال", pay.amountText)
        assertTrue(pay.dateLabel.startsWith("(امروز) "))
        assertEquals(false, pay.canNext)
        assertEquals("بانک ملی", pay.account.name)
        vm.payShift(1)
        assertEquals(LoansTestData.today, vm.state.value.pay!!.date.toStorageString())
        vm.payShift(-1)
        assertTrue(vm.state.value.pay!!.canNext)
        vm.payNotes("  کارت  ")
        vm.confirmPay()
        val s = vm.state.value
        assertNull(s.pay)
        assertEquals(1, s.writeCount)
        assertEquals("سند شماره #۱ با موفقیت ثبت شد ✓", s.toast!!.text)
        val paid = store.installments[5]
        assertEquals("paid", paid.status)
        assertEquals("1405/09/18", paid.paidDate)
        assertEquals("بانک ملی", paid.paidFromAccount)
        val doc = store.transactions.single()
        assertEquals("پرداخت قسط ۶ از ۱۲ وام مسکن", doc.title)
        assertEquals("کارت", doc.notes)
        assertEquals("پرداخت قسط وام", doc.category)
        assertTrue(vm.state.value.rows.first { it.row.position == 5 }.row.paid)
    }

    @Test
    fun cancelPaymentResetsInstallmentAndRemovesItsExpense() {
        val store = LoanActionsTestStore(
            mutableListOf(
                LoanWriteMapper.transaction(
                    LoanDocumentDraft(LegacyId("9", true), LegacyId("1", true), 10_000_000, "expense", "بانک ملی", "پرداخت قسط وام", "1405/02/08",
                        "پرداخت قسط ۱ از ۱۲ وام مسکن", LegacyId("1", true), LegacyId("1000", true)), 0,
                ),
            ),
        )
        val vm = LoanActionsTestStore.viewModel(store)
        vm.openSchedule(LegacyId("1", true))
        vm.openCancel(0)
        val c = vm.state.value.confirm!!
        assertEquals("لغو وضعیت پرداخت قسط", c.title)
        assertEquals("آیا از بازگرداندن قسط شماره ۱ به وضعیت «در انتظار پرداخت» اطمینان دارید؟", c.message)
        vm.confirmYes()
        assertNull(vm.state.value.confirm)
        assertEquals("pending", store.installments[0].status)
        assertNull(store.installments[0].paidDate)
        assertTrue(store.transactions.isEmpty())
    }

    @Test
    fun deleteIsLockedWhileADocumentIsLinkedAndOtherwiseConfirmed() {
        val store = LoanActionsTestStore(
            mutableListOf(
                LoanWriteMapper.transaction(
                    LoanDocumentDraft(LegacyId("9", true), LegacyId("1", true), 1, "income", "بانک ملی", "x", "1405/01/10", "وام مسکن - وام دریافتی",
                        LegacyId("1", true), null), 0,
                ),
            ),
        )
        val vm = LoanActionsTestStore.viewModel(store)
        vm.openDelete(0)
        assertEquals(LoanWriteRules.DELETE_LOCKED, vm.state.value.alert)
        assertNull(vm.state.value.confirm)
        vm.closeAlert()
        vm.requestEdit(0)
        assertEquals(LoanWriteRules.EDIT_LOCKED, vm.state.value.alert)
        vm.closeAlert()
        val loan3 = vm.state.value.cards.first { it.card.name == "قرض از علی" }.card.position
        vm.requestEdit(loan3)
        assertNull(vm.state.value.alert)
        vm.openDelete(loan3)
        assertEquals("حذف قرض از علی", vm.state.value.confirm!!.title)
        vm.confirmYes()
        assertTrue(store.loans.none { it.name == "قرض از علی" })
        assertTrue(store.installments.none { it.loanId?.text == "3" })
        assertEquals(listOf("وام مسکن"), vm.state.value.cards.map { it.card.name })
        assertEquals(1, store.applied)
    }

    @Test
    fun lotteryReceivedWritesFlagsAndIncomeDocument() {
        val store = LoanActionsTestStore()
        val vm = LoanActionsTestStore.viewModel(store)
        vm.selectTab(LoanPageTab.PURCHASES)
        val card = vm.state.value.cards.first { it.card.name == "صندوق فامیلی" }
        vm.openLottery(card.card.position)
        val l = vm.state.value.lottery!!
        assertEquals("۶۰،۰۰۰،۰۰۰ ریال", l.amountText)
        assertEquals(LoansTestData.today, l.dateText)
        assertEquals("بانک ملی", l.account.name)
        vm.openLotteryPicker()
        assertEquals("انتخاب حساب واریز قرعه‌کشی", vm.state.value.picker!!.title)
        vm.pickerTab("cash")
        vm.pickerChoose(2)
        assertNull(vm.state.value.picker)
        assertEquals("صندوق", vm.state.value.lottery!!.account.name)
        vm.confirmLottery()
        val loan = store.loans[card.card.position]
        assertEquals(true, loan.isLotteryReceived)
        assertEquals("صندوق", loan.lotteryReceivedAccount)
        val doc = store.transactions.single()
        assertEquals("income", doc.type)
        assertEquals("دریافت کل وجه قرعه‌کشی صندوق فامیلی", doc.description)
        assertEquals(60_000_000L, doc.amount)
    }

    @Test
    fun b90FiscalRefusalWritesNothing() {
        val store = LoanActionsTestStore()
        val vm = LoanActionsTestStore.viewModel(store, fiscalEnd = "1405/06/31")
        vm.openSchedule(LegacyId("1", true))
        vm.openPay(5)
        vm.confirmPay()
        assertEquals("تاریخ سند نمی‌تواند بعد از پایان دوره مالی فعال (۱۴۰۵/۰۶/۳۱) باشد.", vm.state.value.alert)
        assertTrue(vm.state.value.pay != null)
        assertEquals(0, store.applied)
        assertEquals("pending", store.installments[5].status)
    }
}

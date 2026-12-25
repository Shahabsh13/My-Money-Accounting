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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * فرم افزودن/ویرایش وام (فاز C، C-5b) در [LoansViewModel]: «ثبت وام جدید» / «ثبت قسط جدید»، ویرایش وام آزاد و قفل 194، صفحه‌کلید
 * مبلغ، انتخابگرهای حساب، «توجه حسابداری»، خطاها و حلقه‌ها، ذخیره با اسناد و B93 (رد کامل پس از پایان سال مالی).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class LoanFormViewModelTest {
    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    private fun typeAmount(vm: LoansViewModel, field: String, digits: String) {
        vm.formOpenKeypad(field)
        assertNotNull(vm.state.value.keypad)
        // صفحه‌کلید با ارقام فعلی فیلد باز می‌شود (214)؛ «C» سپس ارقام تازه.
        vm.keypadClear()
        vm.keypadDigits(digits)
        vm.keypadConfirm()
        assertNull(vm.state.value.keypad)
    }

    @Test
    fun newBankLoanSavesLoanScheduleAndIncomeDocument() {
        val store = LoanActionsTestStore()
        val vm = LoanActionsTestStore.viewModel(store)
        vm.openAdd()
        val form = vm.state.value.form!!
        assertEquals("وام بانکی", form.title)
        assertEquals("ثبت وام و زمان‌بندی اقساط", form.submitLabel)
        assertEquals("۱۲", form.countText)
        assertEquals("انتخاب حساب دریافت وام...", form.bank!!.destination!!.placeholder)
        assertNull(form.bank!!.destination!!.name)
        assertTrue(form.receiveDate.label.startsWith("(امروز) "))
        assertEquals(false, form.receiveDate.canNext)
        assertEquals(true, form.firstDue.canNext)
        assertEquals(listOf("مبلغ هر قسط:", "کل بازپرداخت (۱۲ قسط):"), form.preview.map { it.label })

        vm.formSubmit()
        assertEquals("لطفاً نام وام یا تسهیلات را وارد کنید.", vm.state.value.form!!.error)
        assertTrue(vm.state.value.form!!.nameInvalid)
        assertTrue(vm.state.value.form!!.principalInvalid)
        assertEquals(0, store.applied)

        vm.formName("وام خودرو")
        typeAmount(vm, "principal", "120000000")
        assertEquals("۱۲۰،۰۰۰،۰۰۰", vm.state.value.form!!.principalText)
        assertEquals("۱۲۰،۰۰۰،۰۰۰ ریال", vm.state.value.form!!.principalSummary)
        assertEquals("۱۰،۰۰۰،۰۰۰", vm.state.value.form!!.installmentText)
        vm.formSubmit()
        assertEquals("لطفاً حساب دریافت وام را انتخاب کنید.", vm.state.value.form!!.error)
        vm.formOpenPicker("destination")
        assertEquals("انتخاب حساب واریز وام", vm.state.value.picker!!.title)
        assertEquals("بانک یا حسابی که مبلغ وام به آن واریز شده است", vm.state.value.pickerSubtitle)
        vm.pickerChoose(1)
        assertNull(vm.state.value.picker)
        assertEquals("بانک ملی", vm.state.value.form!!.bank!!.destination!!.name)
        vm.formCount("۶")
        assertEquals("۲۰،۰۰۰،۰۰۰", vm.state.value.form!!.installmentText)
        vm.formTogglePeriods()
        assertTrue(vm.state.value.form!!.periodOpen)
        vm.formPeriod(2)
        assertEquals("۳ ماه (فصلی)", vm.state.value.form!!.periodText)
        vm.formSubmit()

        val s = vm.state.value
        assertNull(s.form)
        assertEquals(1, store.applied)
        assertEquals("سند شماره #۱ با موفقیت ثبت شد ✓", s.toast!!.text)
        val loan = store.loans[0]
        assertEquals("وام خودرو", loan.name)
        assertEquals(120_000_000L, loan.amount)
        assertEquals(6L, loan.installmentsCount)
        assertEquals(3L, loan.periodInterval)
        assertEquals("active", loan.status)
        assertEquals(LoansTestData.today, loan.createdAt)
        val rows = store.installments.filter { it.loanId == loan.id }
        assertEquals(6, rows.size)
        assertEquals(listOf("1405/10/19", "1406/01/19"), rows.take(2).map { it.dueDate })
        val doc = store.transactions.single()
        assertEquals("وام خودرو - وام دریافتی", doc.title)
        assertEquals("income", doc.type)
        assertEquals("تسهیلات و وام بانکی", doc.category)
        assertEquals("بانک ملی", doc.account)
    }

    @Test
    fun purchaseDownPaymentAndSpentDialog() {
        val store = LoanActionsTestStore()
        val vm = LoanActionsTestStore.viewModel(store)
        vm.selectTab(LoanPageTab.PURCHASES)
        vm.openAdd()
        var form = vm.state.value.form!!
        assertEquals("اقساط", form.title)
        assertNull(form.bank)
        assertEquals(true, form.down!!.on)
        assertEquals("بانک ملی", form.down!!.account.name)
        vm.formName("لپ‌تاپ")
        typeAmount(vm, "principal", "60000000")
        typeAmount(vm, "down", "12000000")
        form = vm.state.value.form!!
        assertEquals("۴۸،۰۰۰،۰۰۰ ریال", form.down!!.financed)
        assertEquals("۱۲،۰۰۰،۰۰۰", form.installmentText)
        assertEquals("پیش‌پرداخت اولیه نقدی:", form.preview[2].label)
        vm.formSubmit()
        assertEquals(1, store.applied)
        assertEquals("پیش‌پرداخت نقدی لپ‌تاپ", store.transactions.single().title)
        assertEquals("پیش‌پرداخت خرید اقساطی", store.transactions.single().category)

        vm.selectTab(LoanPageTab.LOANS)
        vm.openAdd()
        vm.formToggleSpent()
        assertTrue(vm.state.value.form!!.spentDialog)
        vm.formDismissSpent()
        assertEquals(false, vm.state.value.form!!.bank!!.spent)
        vm.formToggleSpent()
        vm.formConfirmSpent()
        form = vm.state.value.form!!
        assertEquals(true, form.bank!!.spent)
        assertNull(form.bank!!.destination)
        assertEquals(false, form.bank!!.feeToggle)
        vm.closeForm()
        assertNull(vm.state.value.form)
    }

    @Test
    fun editFreeLoanRewritesScheduleAndLockedLoanShowsAlert() {
        val store = LoanActionsTestStore()
        val vm = LoanActionsTestStore.viewModel(store)
        val free = vm.state.value.cards.first { it.card.name == "قرض از علی" }.card.position
        vm.requestEdit(free)
        val form = vm.state.value.form!!
        assertEquals("قرض شخصی", form.title)
        assertEquals("ذخیره تغییرات", form.submitLabel)
        assertEquals("قرض از علی", form.name)
        vm.formCount("2")
        typeAmount(vm, "installment", "5000000")
        vm.formSubmit()
        // وام مرجع حساب واریز ندارد: مثل WebView خطای «حساب دریافت وام».
        assertEquals("لطفاً حساب دریافت وام را انتخاب کنید.", vm.state.value.form!!.error)
        vm.formOpenPicker("destination")
        vm.pickerChoose(2)
        vm.formSubmit()
        assertNull(vm.state.value.form)
        assertEquals(1, store.applied)
        val loan = store.loans[free]
        assertEquals(2L, loan.installmentsCount)
        assertEquals(10_000_000L, loan.totalRepaymentAmount)
        assertEquals(2, store.installments.count { it.loanId == loan.id })
        assertEquals("صندوق", loan.destinationAccount)
        assertTrue("edit creates no document", store.transactions.isEmpty())

        val locked = LoanActionsTestStore(
            mutableListOf(
                LoanWriteMapper.transaction(
                    LoanDocumentDraft(LegacyId("9001", true), LegacyId("1", true), 1, "expense", "بانک ملی", "پرداخت قسط وام", "1405/02/08", "x",
                        LegacyId("1", true), null), 0,
                ),
            ),
        )
        val vm2 = LoanActionsTestStore.viewModel(locked)
        vm2.requestEdit(vm2.state.value.cards.first { it.card.name == "وام مسکن" }.card.position)
        assertNull(vm2.state.value.form)
        assertEquals(LoanWriteRules.EDIT_LOCKED, vm2.state.value.alert)
    }

    @Test
    fun b93FiscalEndKeepsTheFormOpenAndWritesNothing() {
        val store = LoanActionsTestStore()
        val vm = LoanActionsTestStore.viewModel(store, fiscalEnd = "1405/06/31")
        vm.openAdd()
        vm.formName("وام")
        typeAmount(vm, "principal", "30000000")
        vm.formOpenPicker("destination")
        vm.pickerChoose(2)
        vm.formSubmit()
        assertNotNull(vm.state.value.form)
        assertEquals("تاریخ سند نمی‌تواند بعد از پایان دوره مالی فعال (۱۴۰۵/۰۶/۳۱) باشد.", vm.state.value.alert)
        assertEquals(0, store.applied)
    }

    @Test
    fun datesAndKeypadClose() {
        val vm = LoanActionsTestStore.viewModel(LoanActionsTestStore())
        vm.openAdd()
        vm.formShiftDate("receive", 1)
        assertTrue(vm.state.value.form!!.receiveDate.label.startsWith("(امروز) "))
        vm.formShiftDate("receive", -1)
        assertEquals(true, vm.state.value.form!!.receiveDate.canNext)
        vm.formOpenDate("firstDue")
        assertNull(vm.state.value.datePicker!!.max)
        vm.closeDatePicker()
        vm.formOpenKeypad("principal")
        vm.keypadDigits("5")
        vm.keypadClose()
        assertEquals("", vm.state.value.form!!.principalText)
        vm.formToggleIcons()
        assertTrue(vm.state.value.form!!.iconsOpen)
        vm.formIcon("🚗")
        assertEquals("🚗", vm.state.value.form!!.icon)
        assertEquals(false, vm.state.value.form!!.iconsOpen)
    }
}

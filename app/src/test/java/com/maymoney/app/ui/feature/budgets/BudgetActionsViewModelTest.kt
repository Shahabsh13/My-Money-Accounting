package com.maymoney.app.ui.feature.budgets

import com.maymoney.app.data.mapper.toDomain
import com.maymoney.app.domain.model.TransactionTemplate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * ViewModel «بودجه‌بندی هوشمند» با دکمه‌های نوشتن (فاز C، C-6): فرم تازه/ویرایش، حلقهٔ خطا (B50)، پیشنهاد، صفحه‌کلید مبلغ،
 * انتخابگر سرفصل با «کل هزینه‌ها»، حذف همان قلم (B52)، مدل ۵۰-۳۰-۲۰ و «ثبت هزینه در این سرفصل»؛ پیام‌ها همان متن‌های WebView.
 * نوشتن فقط در DAO بودجه‌ها؛ `stored_values`/حساب‌ها هرگز نوشته نمی‌شوند و `hesabno:currency` خوانده نمی‌شود.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class BudgetActionsViewModelTest {
    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    @Test
    fun newBudgetFormValidatesThenSavesFirstWithTheWebViewToast() {
        val f = BudgetActionsTestData.viewModel()
        val vm = f.vm
        vm.openAdd()
        val form = vm.state.value.form!!
        assertFalse(form.editing)
        assertEquals("تعریف بودجه‌بندی جدید", form.headerTitle)
        assertEquals("ثبت و اعمال بودجه‌بندی", form.submitLabel)
        assertEquals(6, form.suggestions.size)
        assertEquals("🌐 کل هزینه‌ها (سقف کلی ماهانه)", form.categoryLabel)
        assertNull(form.categoryPicture)
        assertEquals("monthly", form.period)
        assertEquals("ماهانه", form.periodLabel)
        assertEquals("09", form.month)
        assertEquals("آذر", form.monthLabel)
        assertEquals("1405", form.year)
        assertEquals("۸۰٪", form.thresholdText)
        assertEquals("", form.limitText)
        assertFalse(form.titleInvalid || form.limitInvalid)

        // «ثبت» خالی: حلقهٔ عنوان و (B50) سقف؛ هیچ نوشتن.
        vm.submit()
        val invalid = vm.state.value.form!!
        assertTrue(invalid.titleInvalid)
        assertTrue(invalid.limitInvalid)
        assertEquals(8, f.dao.rows.size)

        // پیشنهاد «رستوران و فست‌فود» و سقف با صفحه‌کلید.
        vm.suggestion(2)
        assertEquals("رستوران و فست‌فود", vm.state.value.form!!.title)
        assertFalse(vm.state.value.form!!.titleInvalid)
        assertEquals("رستوران و فست‌فود", vm.state.value.form!!.categoryLabel)
        vm.openKeypad()
        vm.keypadDigits("15")
        vm.keypadDigits("00000")
        assertEquals("۱٬۵۰۰٬۰۰۰", vm.state.value.keypad!!.display)
        vm.keypadConfirm()
        assertNull(vm.state.value.keypad)
        assertEquals("۱،۵۰۰،۰۰۰", vm.state.value.form!!.limitText)
        assertFalse(vm.state.value.form!!.limitInvalid)
        vm.setThreshold(73)
        assertEquals("۷۵٪", vm.state.value.form!!.thresholdText)
        vm.setRollover(true)
        vm.setNotes("  شام  ")
        vm.submit()
        val s = vm.state.value
        assertNull(s.form)
        assertEquals("بودجه‌بندی جدید با موفقیت ثبت شد 🎯", s.toast!!.text)
        assertEquals("رستوران و فست‌فود", f.titles().first())
        val row = runBlocking { f.dao.getAll().first().toDomain() }
        assertEquals(1_500_000L, row.limitAmount)
        assertEquals(75L, row.alertThresholdPercent)
        assertEquals("شام", row.notes)
        assertEquals("1405/09/20", row.createdAt)
        assertEquals("۸ مورد", s.countText)
        assertEquals("رستوران و فست‌فود", s.cards.first().card.title)
        vm.consumeToast()
        assertNull(vm.state.value.toast)
        assertEquals(0, f.stored.writes)
        assertEquals(0, f.accounts.writes)
    }

    @Test
    fun editKeepsPositionDeleteRemovesOnlyTheTappedBudget() {
        val f = BudgetActionsTestData.viewModel()
        val vm = f.vm
        val food = vm.state.value.cards.first { it.card.title == "خوراک و سوپرمارکت" }.card
        assertEquals(1, food.position)
        vm.openEdit(food.position)
        val form = vm.state.value.form!!
        assertTrue(form.editing)
        assertEquals("ویرایش بودجه‌بندی", form.headerTitle)
        assertEquals("ذخیره تغییرات بودجه", form.submitLabel)
        assertTrue(form.suggestions.isEmpty())
        assertEquals("خوراک", form.categoryLabel)
        assertEquals("🍔", form.categoryPicture)
        assertEquals("۱،۵۰۰،۰۰۰", form.limitText)
        assertTrue(form.rollover)
        vm.setTitle("خوراک ماهانه")
        vm.setPeriod("yearly")
        vm.submit()
        assertEquals("بودجه با موفقیت بروزرسانی شد", vm.state.value.toast!!.text)
        assertEquals("خوراک ماهانه", f.titles()[1])
        val edited = runBlocking { f.dao.getAll()[1].toDomain() }
        assertEquals("yearly", edited.period)
        assertEquals("1405", edited.periodLabel)

        // سطل کارت «اجاره» (بی پنجره، مثل WebView).
        val rent = vm.state.value.cards.first { it.card.title == "اجاره" }.card
        vm.delete(rent.position)
        assertEquals("بودجه حذف شد", vm.state.value.toast!!.text)
        assertFalse(f.titles().contains("اجاره"))
        assertEquals(7, f.dao.rows.size)
        assertEquals((0..6).toList(), runBlocking { f.dao.getAll().map { it.position } })
    }

    @Test
    fun pickerSpecialOptionAndAccountChoice() {
        val f = BudgetActionsTestData.viewModel()
        val vm = f.vm
        vm.openAdd()
        vm.openPicker()
        val picker = vm.state.value.picker!!
        assertEquals("انتخاب سرفصل هزینه برای بودجه‌بندی", picker.title)
        assertTrue(vm.state.value.specialSelected)
        assertTrue(picker.hierarchical)
        val transport = picker.parents.first { it.item.name == "حمل و نقل" }.item
        vm.pickerChoose(transport.key)
        assertNull(vm.state.value.picker)
        assertEquals("حمل و نقل", vm.state.value.form!!.categoryLabel)
        assertFalse(vm.state.value.specialSelected)
        vm.openPicker()
        assertTrue(vm.state.value.picker!!.parents.first { it.item.name == "حمل و نقل" }.item.selected)
        vm.pickerSpecial()
        assertEquals("🌐 کل هزینه‌ها (سقف کلی ماهانه)", vm.state.value.form!!.categoryLabel)
        vm.closeForm()
        assertNull(vm.state.value.form)
    }

    @Test
    fun modelReplacesThisMonthAndAddExpenseOpensTheExpenseForm() {
        val f = BudgetActionsTestData.viewModel()
        val vm = f.vm
        vm.openModel()
        assertTrue(vm.state.value.modelOpen)
        vm.closeModel()
        assertFalse(vm.state.value.modelOpen)
        vm.openModel()
        vm.applyModel()
        val s = vm.state.value
        assertFalse(s.modelOpen)
        assertEquals("بودجه‌بندی هوشمند بر اساس مدل ۵۰-۳۰-۲۰ با موفقیت اعمال شد ✨", s.toast!!.text)
        // ماه قبل («ماه قبل»)، سالانه («درمان سالانه») می‌مانند؛ بودجه‌های آذر (عددی هم، B55) جای خود را به چهار بودجهٔ مدل می‌دهند.
        assertEquals(
            listOf("درمان سالانه", "ماه قبل", "سقف کل هزینه‌های ماهانه", "خوراک و سوپرمارکت (نیازهای ضروری)", "رستوران و کافه (خواسته‌ها و تفریح)", "خودرو و بنزین"),
            f.titles(),
        )
        // B58 (تصمیم مالک 2026-12-22، تفاوت عمدی با WebView): پایهٔ مدل درآمد ماه جاری است، نه جمع درآمد همهٔ زمان‌ها.
        val income = BudgetActionsTestData.monthIncome
        assertTrue(income > 0L)
        assertTrue(income < BudgetActionsTestData.incomeTotal)
        val h = Math.round(income * 0.5)
        val ke = Math.round(income * 0.3)
        assertEquals(h + ke, runBlocking { f.dao.getAll()[2].toDomain().limitAmount })
        assertEquals("۵ مورد", s.countText)

        var opened: TransactionTemplate? = TransactionTemplate("x", null, null, null, null, null)
        val all = s.cards.first { it.card.title == "سقف کل هزینه‌های ماهانه" }.card
        vm.requestAddExpense(all.position) { opened = it }
        assertNull(opened)
        val food = s.cards.first { it.card.title == "خوراک و سوپرمارکت (نیازهای ضروری)" }.card
        vm.requestAddExpense(food.position) { opened = it }
        assertNotNull(opened)
        assertEquals("خرید روزانه و سوپرمارکت", opened!!.to)
        assertEquals("کارت شتاب", opened!!.from)
        assertEquals("expense", opened!!.type)
        assertEquals(0, f.stored.writes)
    }
}

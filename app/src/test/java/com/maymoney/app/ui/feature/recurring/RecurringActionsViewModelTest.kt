package com.maymoney.app.ui.feature.recurring

import com.maymoney.app.domain.usecase.recurring.RecurringWriteRules
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
 * کنش‌های نوشتن صفحهٔ دوره‌ای (فاز C، C-7) از راه [RecurringViewModel] روی انبار درون‌حافظه‌ای fixture `recurring-actions.json`:
 * فرم `Eq` (پیش‌فرض‌ها، الگو، نوع، صفحه‌کلید مبلغ، انتخابگر، تاریخ، گزینه‌ها، اعتبارسنجی)، توقف، حذف، «ثبت نوبت جاری» و رد آن،
 * و فرم/کلید/جابه‌جایی/حذف میانبر. هر کنش فقط همان قلم را تغییر می‌دهد (B103).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class RecurringActionsViewModelTest {
    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    @Test
    fun newRuleFormDefaultsValidationAndSave() {
        val f = RecurringActionsTestStore.viewModel()
        val vm = f.vm
        vm.openNewRule()
        var form = vm.state.value.form!!
        assertFalse(form.editing)
        assertEquals("expense", form.draft.type)
        assertEquals("اجاره خانه", form.category.name)
        assertEquals("بانک ملت", form.from.name)
        assertEquals("1101", form.from.code)
        assertNotNull(form.from.logo)
        assertEquals("ماهانه", form.frequencyLabel)
        assertEquals("۲ روز قبل", form.reminderLabel)
        assertEquals("(امروز) جمعه ۲۰ آذر ۱۴۰۵", form.dateLabel)
        // «ثبت» خالی ⇒ حلقه‌ها و هیچ نوشتن.
        vm.submitForm()
        form = vm.state.value.form!!
        assertTrue(form.submitted)
        assertTrue(form.errors.title && form.errors.amount)
        assertEquals(0, f.store.writes)
        // الگو «پس‌انداز منظم» ⇒ انتقال هفتگی؛ صفحه‌کلید مبلغ.
        vm.applyTemplate(RecurringWriteRules.TEMPLATES[5])
        form = vm.state.value.form!!
        assertEquals("transfer", form.draft.type)
        assertEquals("هفتگی", form.frequencyLabel)
        vm.openKeypad(false)
        vm.keypadDigits("5")
        vm.keypadDigits("000")
        assertEquals("۵,۰۰۰", vm.state.value.keypad!!.display)
        vm.keypadConfirm()
        assertNull(vm.state.value.keypad)
        assertEquals("5000", vm.state.value.form!!.draft.amountDigits)
        // B107: مقصد برابر مبدأ نامعتبر؛ انتخابگر مقصد ⇒ «صندوق».
        vm.openPicker(RecurringPickerTarget.TO)
        val picker = vm.state.value.picker!!
        assertEquals("انتخاب حساب مقصد انتقال", picker.title)
        assertEquals("حساب بانکی یا صندوق مقصد را انتخاب کنید", vm.state.value.pickerSubtitle)
        val cash = RecurringActionsTestStore.accounts.indexOfFirst { it.account.name == "صندوق" }
        vm.pickerChoose(cash)
        assertNull(vm.state.value.picker)
        assertEquals("صندوق", vm.state.value.form!!.to.name)
        // گزینهٔ «دوره تکرار» ⇒ ماهانه؛ روز ماه ۴۰ ⇒ ۳۱؛ تاریخ روز بعد.
        vm.openSelect(RecurringSelectUi.Kind.FREQUENCY)
        assertEquals(1, vm.state.value.select!!.selected)
        vm.chooseSelect(3)
        vm.setDayOfMonth("۴۰")
        assertEquals(31L, vm.state.value.form!!.draft.dayOfMonth)
        vm.shiftStartDate(1)
        assertEquals("1405/09/21", vm.state.value.form!!.draft.startDate)
        vm.setMaxExecutions("۱۲a")
        assertEquals("۱۲", vm.state.value.form!!.maxText)
        vm.submitForm()
        val s = vm.state.value
        assertNull(s.form)
        assertEquals("تراکنش دوره‌ای جدید با موفقیت فعال شد ✨", s.toast!!.text)
        assertEquals(1, s.writeCount)
        val saved = f.store.rules[0]
        assertEquals("پس‌انداز هفتگی طلا / صندوق", saved.title)
        assertEquals(5000L, saved.amount)
        assertEquals("صندوق", saved.toAccount)
        assertEquals(12L, saved.maxExecutions)
        assertEquals("1405/10/21", saved.nextDueDate)
        assertEquals(13, s.view!!.allCount)
    }

    @Test
    fun editKeepsUnknownKeysTypeSwitchResetsCategory() {
        val f = RecurringActionsTestStore.viewModel()
        val vm = f.vm
        vm.openEditRule(0)
        val form = vm.state.value.form!!
        assertTrue(form.editing)
        assertEquals("15000000", form.draft.amountDigits)
        assertEquals("۱۵,۰۰۰,۰۰۰", form.amountText)
        // B108: «درآمد» ⇒ سرفصل درآمد.
        vm.setType("income")
        assertEquals("حقوق", vm.state.value.form!!.draft.category)
        vm.setType("expense")
        assertEquals("اجاره خانه", vm.state.value.form!!.draft.category)
        vm.setTitle("اجاره ۱۴۰۶")
        vm.submitForm()
        assertEquals("تراکنش دوره‌ای با موفقیت بروزرسانی شد", vm.state.value.toast!!.text)
        val rule = f.store.rules[0]
        assertEquals("اجاره ۱۴۰۶", rule.title)
        assertEquals(3L, rule.totalExecutions)
        assertEquals(12, f.store.rules.size)
    }

    @Test
    fun toggleDeleteAndRegister() {
        val f = RecurringActionsTestStore.viewModel()
        val vm = f.vm
        vm.toggleRule(0)
        assertEquals("paused", f.store.rules[0].status)
        assertEquals("تراکنش دوره‌ای «اجاره خانه» موقتاً متوقف شد", vm.state.value.toast!!.text)
        vm.toggleRule(0)
        assertEquals("active", f.store.rules[0].status)
        // B102: بی‌وضعیت ⇒ متوقف.
        vm.toggleRule(11)
        assertEquals("paused", f.store.rules[11].status)
        vm.registerRule(1)
        assertEquals("نوبت جاری «حقوق ماهانه» با موفقیت در تراکنش‌ها ثبت شد 🎉", vm.state.value.toast!!.text)
        assertEquals(1, f.store.documents.size)
        assertEquals("حقوق ماهانه (نوبت دوره‌ای ۹)", f.store.documents[0].title)
        assertEquals("1", f.store.documents[0].documentNumber?.text)
        assertEquals(9L, f.store.rules[1].totalExecutions)
        assertEquals("1405/10/25", f.store.rules[1].nextDueDate)
        vm.deleteRule(4)
        assertEquals("تراکنش دوره‌ای حذف شد", vm.state.value.toast!!.text)
        assertEquals(11, f.store.rules.size)
        assertFalse(f.store.rules.any { it.title == "شارژ ساختمان" })
    }

    /** B99: «ثبت نوبت» بیرون سال مالی ⇒ پیام و هیچ نوشتن. */
    @Test
    fun registerOutsideFiscalYearWritesNothing() {
        val f = RecurringActionsTestStore.viewModel(fiscalEnd = "1405/06/31")
        f.vm.registerRule(0)
        assertEquals("تاریخ سند نمی‌تواند بعد از پایان دوره مالی فعال (۱۴۰۵/۰۶/۳۱) باشد.", f.vm.state.value.alert)
        assertEquals(0, f.store.writes)
        assertTrue(f.store.documents.isEmpty())
        f.vm.closeAlert()
        assertNull(f.vm.state.value.alert)
    }

    @Test
    fun shortcutFormToggleMoveDelete() {
        val f = RecurringActionsTestStore.viewModel()
        val vm = f.vm
        vm.selectTab(RecurringTab.SHORTCUTS)
        vm.openNewShortcut()
        vm.saveShortcut()
        var form = vm.state.value.shortcutForm!!
        // B229: «از حساب/به حساب» اختیاری.
        assertTrue(form.submitted && form.errors.name && form.errors.to && !form.errors.from)
        assertEquals("انتخاب سرفصل هزینه یا شخص...", form.to.placeholder)
        vm.setShortcutType("income")
        assertEquals("انتخاب سرفصل درآمد یا شخص...", vm.state.value.shortcutForm!!.to.placeholder)
        vm.openPicker(RecurringPickerTarget.SHORTCUT_TO)
        assertEquals("دریافت از:", vm.state.value.picker!!.title)
        assertEquals(listOf("income", "debtors", "creditors", "person").filter { g -> vm.state.value.picker!!.tabs.any { it.id == g } }, vm.state.value.picker!!.tabs.map { it.id })
        vm.pickerChoose(RecurringActionsTestStore.accounts.indexOfFirst { it.account.name == "یارانه" })
        vm.openPicker(RecurringPickerTarget.SHORTCUT_FROM)
        vm.pickerChoose(RecurringActionsTestStore.accounts.indexOfFirst { it.account.name == "بانک ملی" })
        vm.setShortcutName(" یارانه ")
        vm.openKeypad(true)
        vm.keypadDigits("7")
        vm.keypadConfirm()
        form = vm.state.value.shortcutForm!!
        assertEquals("۷", form.amountText)
        vm.clearShortcutFrom()
        assertNull(vm.state.value.shortcutForm!!.draft.from)
        vm.openPicker(RecurringPickerTarget.SHORTCUT_FROM)
        vm.pickerChoose(RecurringActionsTestStore.accounts.indexOfFirst { it.account.name == "بانک ملی" })
        vm.saveShortcut()
        assertNull(vm.state.value.shortcutForm)
        val added = f.store.shortcutList.last()
        assertEquals("یارانه", added.name)
        assertEquals("income", added.type)
        assertEquals("7", added.amount)
        assertEquals(true, added.enabled)
        assertEquals(7, vm.state.value.shortcuts!!.rows.size)
        // ویرایش ردیف ۲ (درآمد با شرح).
        vm.openEditShortcut(1)
        form = vm.state.value.shortcutForm!!
        assertTrue(form.editing)
        assertEquals("حقوق ماه", form.draft.description)
        vm.setShortcutDescription("")
        vm.saveShortcut()
        assertNull(f.store.shortcutList[1].description)
        // کلید، جابه‌جایی، حذف.
        vm.toggleShortcut(2)
        assertEquals(true, f.store.shortcutList[2].enabled)
        vm.moveShortcut(0, 1)
        assertEquals(listOf("حقوق", "خرید نان"), f.store.shortcutList.take(2).map { it.name })
        vm.moveShortcut(0, -1)
        assertEquals("حقوق", f.store.shortcutList[0].name)
        vm.askDeleteShortcut(0)
        assertEquals(0, vm.state.value.shortcutDelete)
        vm.cancelDeleteShortcut()
        assertNull(vm.state.value.shortcutDelete)
        vm.askDeleteShortcut(0)
        vm.confirmDeleteShortcut()
        assertNull(vm.state.value.shortcutDelete)
        assertEquals(6, f.store.shortcutList.size)
        assertEquals("خرید نان", f.store.shortcutList[0].name)
    }
}

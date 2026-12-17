package com.maymoney.app.ui.feature.reports

import com.maymoney.app.domain.model.FinancialSummaryChart
import com.maymoney.app.domain.model.FinancialSummaryPeriodKind
import com.maymoney.app.reports.AdvancedReportsTestData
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
 * «خلاصه گزارش مالی» (بند 9-3) از راه [FinancialSummaryViewModel]: حالت خالی، برگهٔ کدینگ، صفحهٔ کامل «کل هزینه‌ها» (متن‌های مرجع
 * `reports-summary` با اصلاح تصمیم ۶: کارمزدها در جمع)، بازه‌ها و بازهٔ دلخواه، رفتن به معین و بازگشت، «مشاهده بیشتر»، نمای افقی،
 * گردش علامت‌دار بانک (تصمیم مالک ۲۰۲۶-۱۲-۱۷)، نشان مبلغ نامعتبر و فقط-خواندنی بودن.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class FinancialSummaryViewModelTest {
    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    @Test
    fun emptyStateAndPickerMatchTheReference() {
        val setup = FinancialSummaryUiTestData.viewModel()
        val vm = setup.viewModel
        var s = vm.state.value
        assertTrue(s.loaded)
        assertFalse(s.selected)
        assertEquals("انتخاب حساب", s.selectionName)
        assertEquals("این ماه", s.periodLabel)
        assertEquals("آذر ۱۴۰۵", s.periodSub)
        assertEquals("۳۰ روز", s.daysText)
        assertNull(s.picker)
        vm.openPicker()
        val picker = vm.state.value.picker!!
        assertEquals("خلاصه گزارشات", picker.title)
        assertEquals("از سرگروه کل تا گروه‌های اصلی و حساب‌های تفصیلی", picker.subtitle)
        assertEquals(listOf("هزینه‌ها", "درآمدها", "بانک‌ها", "صندوق‌ها", "اشخاص", "دارایی‌ها", "بدهی‌ها", "سرمایه"), picker.tabs.map { it.label })
        assertEquals("expense", picker.tabs.single { it.active }.id)
        assertEquals("گزارش تجمیعی کل هزینه‌ها", picker.topTitle)
        assertEquals("سرفصل‌های معین و حساب‌های تفصیلی هزینه‌ها:", picker.heading)
        assertEquals(listOf("خوراک", "حمل و نقل", "اجاره خانه", "پزشکی و دارو", "کارمزد بانکی", "لوازم التحریر", "قبض برق"), picker.rows.map { it.name })
        assertEquals(listOf("تفصیلی ۱", "کد • ۰ زیرمجموعه"), picker.rows.take(2).map { it.subtitle })
        assertEquals(listOf(false, true), picker.rows.take(2).map { it.moeinBadge })
        assertEquals("هیچ حسابی انتخاب نشده", picker.footerName)
        assertFalse(picker.canConfirm)
        // ردیف معین باز می‌شود (فقط یکی)، زیرحساب انتخاب می‌شود و «انصراف» چیزی را اعمال نمی‌کند.
        vm.pickerToggle(picker.rows[0].key)
        val food = vm.state.value.picker!!.rows[0]
        assertTrue(food.expanded)
        assertEquals(listOf("نان و لبنیات"), food.children.map { it.name })
        vm.pickerSelect(food.children[0].key, parent = false)
        assertEquals("نان و لبنیات", vm.state.value.picker!!.footerName)
        vm.closePicker()
        s = vm.state.value
        assertNull(s.picker)
        assertFalse(s.selected)
        // B17: جست‌وجو (WebView با اولین حرف از کار می‌افتد).
        vm.openPicker()
        vm.pickerSearch("خو")
        assertEquals(listOf("خوراک"), vm.state.value.picker!!.rows.map { it.name })
        assertTrue(vm.state.value.picker!!.rows[0].expanded)
        vm.pickerTab("cash")
        vm.pickerSearch("zz")
        assertEquals("حسابی در این دسته یافت نشد.", vm.state.value.picker!!.emptyText)
        assertEquals(0, setup.stored.writes)
        assertFalse(setup.advanced.keysRead.contains("hesabno:currency"))
    }

    @Test
    fun expenseSummaryShowsTheFeeInclusiveTotalsAndWebViewTexts() {
        val setup = FinancialSummaryUiTestData.viewModel()
        val vm = setup.viewModel
        FinancialSummaryUiTestData.selectExpenses(vm)
        val s = vm.state.value
        assertTrue(s.selected)
        assertNull(s.picker)
        assertEquals("کل هزینه‌ها", s.selectionName)
        // تصمیم ۶: ۲۵٬۸۲۵٬۰۰۰ (WebView ۲۵٬۸۰۰٬۰۰۰، بی ۲۵٬۰۰۰ کارمزد)
        assertEquals("۲۵،۸۲۵،۰۰۰ ریال", s.balanceText)
        assertEquals("۲۱ قلم سند ثبت‌شده", s.countText)
        assertEquals(listOf("سند 29 - خوراک", "سند 27 - کتاب و کلاس زبان", "سند 23", "سند 22", "خوراک"), s.rows.map { it.title })
        assertEquals(listOf("🍔", "📄", "📄", "📄", "🍔"), s.rows.map { it.mark })
        assertEquals("دوشنبه، ۳۰ آذر ۱۴۰۵", s.rows[0].dateText)
        assertEquals("۹۰،۰۰۰ ریال", s.rows[0].amountText)
        assertEquals("مشاهده بیشتر اسناد ↓", s.moreText)
        assertEquals("top", s.hintKind)
        assertEquals(FinancialSummaryChart.ADJUSTMENTS, s.chart)
        assertTrue(s.chartMessage.startsWith("به‌دلیل تعدیلات اصلاحی"))
        // B18 و تصمیم ۷: «علی» در ستون‌ها نیست، «کارمزد بانکی» هست؛ فقط سهم‌های مثبت.
        assertEquals(
            listOf("اجاره خانه", "لوازم التحریر", "پزشکی و دارو", "خوراک", "کتاب و کلاس زبان", "قبض برق", "سایر سرفصل‌ها", "کارمزد بانکی"),
            s.bars.map { it.name },
        )
        assertEquals(listOf(100f, 31f, 19f, 12f, 5f, 5f, 4f, 4f), s.bars.map { it.heightPercent })
        // B22: پنج برچسب محور (ستونی در Native)
        assertEquals(listOf("۱۵٬۰۰۰٬۰۰۰", "۱۱٬۲۵۰٬۰۰۰", "۷٬۵۰۰٬۰۰۰", "۳٬۷۵۰٬۰۰۰", "۰"), s.axis)
        assertEquals("مقایسه با ماه قبل", s.compareTitle)
        assertEquals("۱۶،۲۵۲،۰۰۰ ریال", s.previousText)
        assertEquals("↑ +۹،۵۷۳،۰۰۰ ریال", s.changeText)
        assertEquals("rose", s.changeRole)
        assertEquals("(۵۹٪)", s.changePercentText)
        assertEquals("متوسط مصرف روزانه", s.averageTitle)
        assertEquals("۸۶۰،۸۳۳ ریال", s.averageText)
        assertEquals("میانگین در ۳۰ روز", s.averageDaysText)
        // «مشاهده بیشتر»: همهٔ ۲۱ ردیف؛ برگشتی و برگشت‌خورده
        vm.toggleStatement()
        val all = vm.state.value
        assertEquals(21, all.rows.size)
        assertEquals("بستن ریز اسناد ↑", all.moreText)
        val reversal = all.rows.single { it.title == "برگشت حمل - حمل و نقل" }
        assertEquals("اصلاحیه #۱۴", reversal.reversalBadge)
        assertEquals("amber", reversal.tone)
        assertEquals("- ۶۰۰،۰۰۰ ریال", reversal.amountText)
        assertTrue(all.rows.single { it.title == "سند 14 - حمل و نقل" }.reversed)
        // لمس ردیف: فقط ثبت (فاز C)
        vm.tapDocument(all.rows[0].position)
        assertEquals(listOf(ReportsUnwiredAction.DOCUMENT_ROW), vm.unwired)
        vm.selectHorizontal(true)
        assertTrue(vm.state.value.horizontal)
        assertEquals(0, setup.stored.writes)
    }

    @Test
    fun drillToParentBackToTopResetAndPeriods() {
        val vm = FinancialSummaryUiTestData.viewModel().viewModel
        FinancialSummaryUiTestData.selectExpenses(vm)
        vm.drill("خوراک")
        var s = vm.state.value
        assertEquals("خوراک", s.selectionName)
        assertEquals("parent", s.hintKind)
        assertEquals("بازگشت به کل هزینه", s.backText)
        assertEquals("۱،۷۹۰،۰۰۰ ریال", s.balanceText)
        assertEquals(FinancialSummaryChart.DRAWN, s.chart)
        assertEquals(s.slices.size, s.legend.size)
        assertEquals(1f, s.slices.sumOf { it.sweep.toDouble() }.toFloat(), 0.001f)
        assertFalse(s.drillable)
        vm.drill("سند 11")
        assertEquals("خوراک", vm.state.value.selectionName)
        vm.backToTop()
        s = vm.state.value
        assertEquals("کل هزینه", s.selectionName)
        assertEquals("۲۵،۸۲۵،۰۰۰ ریال", s.balanceText)
        // بازه‌ها: برگه، «این هفته» از شنبه (تصمیم ۵)، امروز
        vm.openPeriodSheet()
        assertTrue(vm.state.value.periodSheetOpen)
        vm.selectPeriod(FinancialSummaryPeriodKind.THIS_WEEK)
        s = vm.state.value
        assertFalse(s.periodSheetOpen)
        assertEquals("این هفته", s.periodLabel)
        assertEquals("از شنبه، ۱۴ آذر ۱۴۰۵ تا امروز", s.periodSub)
        assertEquals("مقایسه با هفته قبل", s.compareTitle)
        vm.selectPeriod(FinancialSummaryPeriodKind.TODAY)
        s = vm.state.value
        assertEquals("امروز، ۱۹ آذر ۱۴۰۵", s.periodSub)
        assertEquals("۰ قلم سند ثبت‌شده", s.countText)
        assertTrue(s.rows.isEmpty())
        assertEquals(FinancialSummaryChart.EMPTY, s.chart)
        assertEquals("داده‌ای برای مقایسه جزیی وجود ندارد.", s.detailEmptyText)
        // بازهٔ دلخواه: انتخابگر 9-2؛ B20 تعداد روز واقعی
        vm.selectPeriod(FinancialSummaryPeriodKind.CUSTOM)
        assertNotNull(vm.state.value.rangePicker)
        vm.rangeCancel()
        assertNull(vm.state.value.rangePicker)
        assertEquals("انتخاب بازه تاریخ در تقویم", vm.state.value.customRangeText)
        vm.openRange()
        vm.rangeMonthStart()
        vm.rangeConfirm()
        s = vm.state.value
        assertNull(s.rangePicker)
        assertEquals("بازه دلخواه", s.periodLabel)
        assertEquals("از ۱۴۰۵/۰۹/۰۱ تا ۱۴۰۵/۰۹/۱۹", s.customRangeText)
        assertEquals("۱۹ روز", s.daysText)
        assertEquals("مقایسه با دوره مشابه قبل", s.compareTitle)
        // «تغییر حساب»: حالت خالی
        vm.resetSelection()
        assertFalse(vm.state.value.selected)
        // ورود دوباره از منو: وضعیت تازه
        vm.open()
        assertEquals("این ماه", vm.state.value.periodLabel)
        assertFalse(vm.state.value.selected)
    }

    @Test
    fun bankBalanceIsTheSignedMovementAndInvalidAmountsAreFlagged() {
        // تصمیم مالک ۲۰۲۶-۱۲-۱۷ (B21): «مانده حساب» بانک = ورودی − خروجی؛ WebView ۱۰۴٬۸۰۴٬۰۰۰ (جمع ناخالص).
        val vm = FinancialSummaryUiTestData.viewModel().viewModel
        vm.openPicker()
        vm.pickerTab("bank")
        val mellat = vm.state.value.picker!!.rows.first { it.name == "ملت" }
        assertEquals("کد ۱۱۰۱", mellat.subtitle)
        vm.pickerSelect(mellat.key, parent = false)
        vm.pickerConfirm()
        val s = vm.state.value
        assertEquals("۲۲،۳۷۵،۰۰۰ ریال", s.balanceText)
        assertEquals(null, s.hintKind)
        assertTrue(s.rows.any { it.amountText.startsWith("- ") && it.tone == "amber" })
        assertTrue(s.rows.any { it.amountText.startsWith("+ ") && it.tone == "emerald" })
        // تصمیم ۷/۴: سند با مبلغ غیرعددی ۰ و نشان دار است.
        val bad = FinancialSummaryUiTestData.viewModel(items = AdvancedReportsTestData.transactionsWithInvalid).viewModel
        FinancialSummaryUiTestData.selectExpenses(bad)
        bad.toggleStatement()
        val row = bad.state.value.rows.single { it.invalidAmount }
        assertEquals("مبلغ خراب - خوراک", row.title)
        assertEquals("۰ ریال", row.amountText)
        assertEquals("۲۵،۸۲۵،۰۰۰ ریال", bad.state.value.balanceText)
    }
}

package com.maymoney.app.ui.feature.reports

import com.maymoney.app.domain.model.ReportChartMode
import com.maymoney.app.domain.model.ReportPeriodType
import com.maymoney.app.domain.model.ReportRangeDayKind
import com.maymoney.app.domain.model.ReportRangeStep
import com.maymoney.app.domain.model.ReportSide
import com.maymoney.app.domain.model.ReportTooltipAnchor
import com.maymoney.app.domain.model.ReportsMode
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
 * بند ۹-۲ («گزارش‌ها»: حالت پیشرفته، حباب ستون، بازهٔ دلخواه، ریز سرفصل) با دادهٔ مرجع بند ۹ و متن‌های مرجع WebView:
 * همه در حافظه؛ `hesabno:reportsMode` فقط خوانده می‌شود (تصمیم ۸، B1، B14)، هیچ نوشتنی در `stored_values` و `hesabno:currency`
 * هرگز خوانده نمی‌شود. اصلاح‌ها: B13 (عنوان ریز سرفصل)، B16 (توضیح = کل عنوان)، تصمیم ۷ (نشان مبلغ نامعتبر).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ReportsAdvancedViewModelTest {
    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    @Test
    fun storedModeIsReadNeverWrittenAndSwitchingStaysInMemory() {
        val advanced = ReportsAdvancedUiTestData.viewModel(ReportsAdvancedUiTestData.m09().apply { put("hesabno:reportsMode", "advanced") })
        val vm = advanced.viewModel
        assertTrue(vm.state.value.advanced)
        assertEquals(listOf("خلاصه گزارش مالی", "گزارش هزینه و درآمد", "گزارش مانده و دارایی‌ها", "گزارش صورتحساب و گردش",
            "اعضای خانواده و پروژه‌ها", "ترازنامه آزمایشی استاندارد"), vm.state.value.menu.map { it.title })
        vm.selectMode(ReportsMode.SIMPLE)
        assertFalse(vm.state.value.advanced)
        vm.selectMode(ReportsMode.ADVANCED)
        assertTrue(vm.state.value.advanced)
        // ردیف منو: هر شش گزارش پیشرفته (9-3 … 9-6) صفحهٔ خودشان را دارند (در حافظه، بی نوشتن)؛ ردیف وصل‌نشده‌ای نمانده، پس شناسهٔ
        // ناشناخته مسیر «فقط ثبت» را نگه می‌دارد.
        vm.openAdvancedReport("unknown-report")
        assertEquals(listOf(ReportsUnwiredAction.ADVANCED_REPORT), vm.unwired)
        assertNull(vm.state.value.advancedReport)
        assertEquals(vm.state.value.menu.map { it.id }.toSet(), ReportsViewModel.OPEN_REPORTS)
        vm.openAdvancedReport("family")
        assertEquals("family", vm.state.value.advancedReport)
        vm.closeAdvancedReport()
        vm.openAdvancedReport("trialBalance")
        assertEquals("trialBalance", vm.state.value.advancedReport)
        vm.closeAdvancedReport()
        assertEquals(listOf(ReportsUnwiredAction.ADVANCED_REPORT), vm.unwired)
        vm.openAdvancedReport("balances")
        assertEquals("balances", vm.state.value.advancedReport)
        vm.closeAdvancedReport()
        vm.openAdvancedReport("statement")
        assertEquals("statement", vm.state.value.advancedReport)
        vm.closeAdvancedReport()
        assertEquals(listOf(ReportsUnwiredAction.ADVANCED_REPORT), vm.unwired)
        assertNull(vm.state.value.advancedReport)
        vm.openAdvancedReport("summary")
        assertEquals("summary", vm.state.value.advancedReport)
        assertEquals(listOf(ReportsUnwiredAction.ADVANCED_REPORT), vm.unwired)
        vm.closeAdvancedReport()
        assertNull(vm.state.value.advancedReport)
        vm.openAdvancedReport("pnl")
        assertEquals("pnl", vm.state.value.advancedReport)
        assertEquals(listOf(ReportsUnwiredAction.ADVANCED_REPORT), vm.unwired)
        vm.closeAdvancedReport()
        assertNull(vm.state.value.advancedReport)
        assertTrue(vm.state.value.advanced)
        vm.openAdvancedReport("summary")
        vm.open()
        assertTrue("mode is kept for the session", vm.state.value.advanced)
        assertNull("entering the tab again shows the menu", vm.state.value.advancedReport)
        assertEquals(0, advanced.stored.writes)
        assertFalse(advanced.advanced.keysRead.contains("hesabno:currency"))
        assertEquals(1, advanced.advanced.keysRead.count { it == "hesabno:reportsMode" })

        // B14: مقدار ناشناخته «ساده» باز می‌شود (WebView منو را بی دکمهٔ فعال نشان می‌دهد).
        val unknown = ReportsAdvancedUiTestData.viewModel(ReportsAdvancedUiTestData.m09().apply { put("hesabno:reportsMode", "foo") })
        assertFalse(unknown.viewModel.state.value.advanced)
        assertFalse(ReportsAdvancedUiTestData.viewModel().viewModel.state.value.advanced)
    }

    @Test
    fun dayColumnBubbleTogglesAndClosesOnPeriodSideAndChartChanges() {
        val setup = ReportsAdvancedUiTestData.viewModel(ReportsAdvancedUiTestData.m09(mapOf("chartMode" to "daily")))
        val vm = setup.viewModel
        assertNull(vm.state.value.tooltip)
        vm.selectDay("1405/09/03")
        val tip = vm.state.value.tooltip!!
        // مرجع `reports-tooltip`: ستون سوم، «۳ آذر»، «۱،۲۰۰،۰۰۰ ریال»، ثلث اول ⇒ از چپ ستون.
        assertEquals(2, tip.index)
        assertEquals("۳ آذر", tip.label)
        assertEquals("۱،۲۰۰،۰۰۰ ریال", tip.amountText)
        assertEquals(ReportTooltipAnchor.LEFT, tip.anchor)
        assertEquals(73f, tip.bubbleBottomPercent)
        vm.selectDay("1405/09/03")
        assertNull(vm.state.value.tooltip)
        // `reports-tooltip-first`: روز ۱ بی مبلغ ⇒ «۰» و خط از ۴٪.
        vm.selectDay("1405/09/01")
        assertEquals("۰", vm.state.value.tooltip!!.amountText)
        assertEquals(4f, vm.state.value.tooltip!!.lineBottomPercent)
        vm.selectBreakdown(com.maymoney.app.domain.model.ReportBreakdownView.CHART)
        assertNotNull("breakdown view keeps the bubble", vm.state.value.tooltip)
        vm.selectSide(ReportSide.INCOME)
        assertNull(vm.state.value.tooltip)
        // `reports-tooltip-last`: درآمد، ۳۰ آذر ⇒ ثلث آخر.
        vm.selectDay("1405/09/30")
        assertEquals(ReportTooltipAnchor.RIGHT, vm.state.value.tooltip!!.anchor)
        assertEquals("۳۰ آذر", vm.state.value.tooltip!!.label)
        vm.next()
        assertNull(vm.state.value.tooltip)
        vm.selectDay("1405/10/02")
        vm.selectChartMode(ReportChartMode.COMPARE)
        assertNull(vm.state.value.tooltip)
        assertEquals(0, setup.stored.writes)
    }

    @Test
    fun customRangePickerAppliesOnlyOnConfirmation() {
        val setup = ReportsAdvancedUiTestData.viewModel()
        val vm = setup.viewModel
        vm.openSheet()
        vm.selectPeriodType(ReportPeriodType.CUSTOM)
        val p = vm.state.value.picker!!
        assertFalse(vm.state.value.sheetOpen)
        // مرجع `reports-custom-sheet`: از اول ماه تا امروز، مرحلهٔ ۱، تقویم آذر ۱۴۰۵.
        assertEquals(ReportRangeStep.START, p.step)
        assertEquals("مرحله ۱ از ۲: انتخاب «از تاریخ»", p.title)
        assertEquals("یکشنبه، ۱ آذر ۱۴۰۵", p.startLabel)
        assertEquals("امروز، ۱۹ آذر ۱۴۰۵", p.endLabel)
        assertEquals("۱۴۰۵", p.yearText)
        assertEquals("آذر", p.monthName)
        assertEquals(1, p.leadingBlanks)
        assertEquals(ReportRangeDayKind.START, p.days[0].kind)
        assertEquals(ReportRangeDayKind.IN_RANGE, p.days[1].kind)
        assertEquals(ReportRangeDayKind.END, p.days[18].kind)
        assertEquals(ReportRangeDayKind.FRIDAY, p.days[19].kind)
        assertEquals(ReportPeriodType.MONTHLY, vm.state.value.periodType)
        vm.pickerNextMonth()
        assertEquals("دی", vm.state.value.picker!!.monthName)
        vm.pickerPreviousMonth()
        vm.pickerDay(5)
        assertEquals(ReportRangeStep.END, vm.state.value.picker!!.step)
        assertEquals(ReportPeriodType.MONTHLY, vm.state.value.periodType)
        vm.pickerDay(15)
        // روز دوم بی‌درنگ تأیید و بسته می‌کند؛ مرجع `reports-custom`.
        assertNull(vm.state.value.picker)
        assertEquals(ReportPeriodType.CUSTOM, vm.state.value.periodType)
        assertEquals("۰۹/۰۵ تا ۰۹/۱۵", vm.state.value.periodLabel)
        assertEquals("۵،۴۷۲،۰۰۰ ریال", vm.state.value.valueText)
        // انصراف هیچ چیز را عوض نمی‌کند.
        vm.selectPeriodType(ReportPeriodType.CUSTOM)
        vm.pickerToday()
        vm.pickerCancel()
        assertNull(vm.state.value.picker)
        assertEquals("۰۹/۰۵ تا ۰۹/۱۵", vm.state.value.periodLabel)
        assertEquals(0, setup.stored.writes)
    }

    @Test
    fun drillDownIsReadOnlyWithItsOwnPeriodAndNativeFixes() {
        val setup = ReportsAdvancedUiTestData.viewModel()
        val vm = setup.viewModel
        vm.openDrill("خوراک")
        val d = vm.state.value.drill!!
        // مرجع `reports-drill`.
        assertEquals("🍔", d.emoji)
        assertEquals("تراکنش‌های «خوراک»", d.title)
        assertEquals("۳ مورد", d.countText)
        assertEquals("آذر ۱۴۰۵", d.chart.periodLabel)
        assertEquals("هزینه آذر ۱۴۰۵", d.chart.caption)
        assertEquals("۱،۳۷۰،۰۰۰ ریال", d.chart.valueText)
        assertEquals("اختلاف با ماه قبل", d.chart.summaryText)
        assertEquals("۱،۳۷۰،۰۰۰ ریال", d.chart.summaryAmount)
        assertEquals("amber", d.chart.diffAmountRole)
        assertEquals(listOf("دوشنبه، ۳۰ آذر ۱۴۰۵", "پنجشنبه، ۱۲ آذر ۱۴۰۵", "سه\u200cشنبه، ۳ آذر ۱۴۰۵"), d.rows.map { it.dateHeading })
        assertEquals(listOf("صندوق", "بدون حساب", "صندوق"), d.rows.map { it.bank })
        assertEquals(listOf("💵", "💵", "💵"), d.rows.map { it.glyph })
        assertEquals(listOf("۹۰،۰۰۰ ریال", "۵۰۰،۰۰۰ ریال", "۷۸۰،۰۰۰ ریال"), d.rows.map { it.amountText })
        // B16: کل عنوان (WebView «29»).
        assertEquals(listOf("سند 29", "سند 20", "سند 11"), d.rows.map { it.description })
        // `reports-drill-daily`.
        vm.drillChartMode(ReportChartMode.DAILY)
        assertEquals("میانگین روزانه ", vm.state.value.drill!!.chart.summaryText)
        assertEquals("۴۵۶،۶۶۷ ریال", vm.state.value.drill!!.chart.summaryAmount)
        vm.selectDay("1405/09/03")
        assertEquals("۷۸۰،۰۰۰ ریال", vm.state.value.drill!!.chart.tooltip!!.amountText)
        assertNull("the simple report keeps its own bubble state", vm.state.value.tooltip)
        // B13: عنوان دورهٔ جاری (WebView «هزینه آذر ۱۴۰۵» می‌ماند).
        vm.drillPrevious()
        assertEquals("هزینه آبان ۱۴۰۵", vm.state.value.drill!!.chart.caption)
        assertNull(vm.state.value.drill!!.chart.tooltip)
        assertTrue(vm.state.value.drill!!.rows.isEmpty())
        // بازهٔ دلخواه از برگهٔ دورهٔ صفحه.
        vm.openDrillSheet()
        assertTrue(vm.state.value.drillSheetOpen)
        vm.drillPeriodType(ReportPeriodType.CUSTOM)
        assertFalse(vm.state.value.drillSheetOpen)
        vm.pickerDay(1)
        vm.pickerDay(19)
        assertEquals("هزینه ۰۹/۰۱ تا ۰۹/۱۹", vm.state.value.drill!!.chart.caption)
        assertEquals(ReportPeriodType.MONTHLY, vm.state.value.periodType)
        // لمس سند: فاز A وصل نیست.
        vm.tapDocument(vm.state.value.drill!!.rows.first().position)
        assertEquals(listOf(ReportsUnwiredAction.DOCUMENT_ROW), vm.unwired)
        vm.closeDrill()
        assertNull(vm.state.value.drill)
        assertEquals("آذر ۱۴۰۵", vm.state.value.periodLabel)
        assertEquals(0, setup.stored.writes)
        assertFalse(setup.advanced.keysRead.contains("hesabno:currency"))
    }

    @Test
    fun incomeDrillDownShowsTheBankLogoAndNegativeAmount() {
        val vm = ReportsAdvancedUiTestData.viewModel(ReportsAdvancedUiTestData.m09(mapOf("activeTab" to "income"))).viewModel
        vm.openDrill("حقوق")
        val d = vm.state.value.drill!!
        assertEquals("درآمد آذر ۱۴۰۵", d.chart.caption)
        assertEquals("۴۴،۸۷۰،۰۰۰ ریال", d.chart.valueText)
        assertEquals(listOf("-۱۳۰،۰۰۰ ریال", "۴۵،۰۰۰،۰۰۰ ریال"), d.rows.map { it.amountText })
        assertEquals(listOf("اصلاح حقوق", "سند 9"), d.rows.map { it.description })
        assertTrue(d.rows.all { it.bank == "ملت" && it.logo != null })
        assertEquals(null, d.emoji)
        assertNotNull(d.icon)
    }

    @Test
    fun ownerDecision7InvalidAmountRowIsFlaggedAndCountsZero() {
        val vm = ReportsAdvancedUiTestData.viewModel(items = AdvancedReportsTestData.transactionsWithInvalid).viewModel
        vm.openDrill("خوراک")
        val d = vm.state.value.drill!!
        assertEquals("۴ مورد", d.countText)
        val invalid = d.rows.single { it.invalidAmount }
        assertEquals("۰ ریال", invalid.amountText)
        assertEquals("مبلغ خراب", invalid.description)
        assertEquals("۱،۳۷۰،۰۰۰ ریال", d.chart.valueText)
        // سند ۱۰۹ و سند ۲۰ هم‌روزند: سرگروه فقط یک بار.
        assertEquals(3, d.rows.count { it.dateHeading != null })
    }
}

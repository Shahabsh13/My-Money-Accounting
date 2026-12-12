package com.maymoney.app.ui.feature.reports

import com.maymoney.app.domain.JalaliDate
import com.maymoney.app.domain.model.ReportBreakdownView
import com.maymoney.app.domain.model.ReportChartMode
import com.maymoney.app.domain.model.ReportPeriodType
import com.maymoney.app.domain.model.ReportSide
import com.maymoney.app.ui.components.Lucide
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

/**
 * صفحهٔ «گزارش‌ها» (۵h-2): متن‌ها برابر مرجع WebView (آذر ۱۴۰۵ با دادهٔ ۵h-1)، جابه‌جایی دوره، زبانه، نمودار، نمای
 * تفکیک و برگهٔ دوره فقط در حافظه؛ هیچ نوشتنی در `stored_values` و هیچ خواندن کل اسناد.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ReportsViewModelTest {
    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    /**
     * تصمیم صاحب پروژه (۱۴۰۵/۰۹/۲۰، سؤال ۷): روز ۱۶ آذر فقط «حقوق» منفی (−۱۳۰٬۰۰۰) در درآمد دارد؛ WebView «%۱۰۰.۰»، نوار پر
     * و دایرهٔ کامل نشان می‌داد. Native ردیف و مبلغ را نشان می‌دهد ولی درصد، نوار سهم و نمودار دایره‌ای را نه.
     */
    @Test
    fun ownerDecision7NonPositiveTotalHidesChartAndPercentages() {
        val repo = ReportsTestData.Transactions(ReportsTestData.transactions)
        val stored = ReportsTestData.Stored(
            mutableMapOf(
                "hesabno:simpleReports_periodType" to "daily",
                "hesabno:simpleReports_currentDateStr" to "1405/09/16",
                "hesabno:simpleReports_activeTab" to "income",
                "hesabno:simpleReports_breakdownView" to "chart",
            ),
        )
        val today = JalaliDate(1405, 9, 19)
        val vm = ReportsViewModel(ReportsTestData.useCase(repo, stored), stored, { today }, { today })
        val s = vm.state.value
        assertEquals(ReportBreakdownView.CHART, s.breakdownView)
        assertEquals(listOf("حقوق"), s.rows.map { it.name })
        assertEquals("-۱۳۰،۰۰۰ ریال", s.rows[0].totalText)
        assertEquals(null, s.rows[0].percentText)
        assertEquals(null, s.rows[0].widthPercent)
        assertTrue(s.slices.isEmpty())
        assertEquals(0, stored.writes)
    }

    @Test
    fun readsTheStoredSelectionAndNeverWrites() {
        val repo = ReportsTestData.Transactions(ReportsTestData.transactions)
        val stored = ReportsTestData.Stored(
            mutableMapOf(
                "hesabno:currency" to "rial",
                "hesabno:theme" to "light",
                "hesabno:simpleReports_periodType" to "monthly",
                "hesabno:simpleReports_year" to "1405",
                "hesabno:simpleReports_month" to "9",
            ),
        )
        val today = JalaliDate(1405, 9, 19)
        val vm = ReportsViewModel(ReportsTestData.useCase(repo, stored), stored, { today }, { today })
        var s = vm.state.value
        assertTrue(s.loaded)
        assertEquals("light", s.themeRaw)
        assertEquals("آذر ۱۴۰۵", s.periodLabel)
        assertEquals("هزینه آذر ۱۴۰۵", s.caption)
        assertEquals("۲۰،۹۲۴،۰۰۰ ریال", s.valueText)
        assertEquals("diff", s.summaryKind)
        assertEquals("اختلاف با ماه قبل", s.summaryText)
        assertEquals("۴،۶۷۲،۰۰۰ ریال", s.summaryAmount)
        assertEquals(Lucide.ArrowUpRight, s.diffIcon)
        assertEquals("amber", s.diffAmountRole)
        assertEquals("آبان", s.compareAxisLabel)
        assertEquals(82f, s.currentHeight, 0.001f)
        assertEquals(63.6907f, s.previousHeight!!, 0.001f)
        assertEquals(8f, s.nextHeight!!, 0.001f)
        assertEquals(29.104f, s.expenseShare, 0.001f)
        assertEquals("پولم کجا خرج شده؟", s.breakdownTitle)
        assertEquals(
            listOf("اجاره خانه", "پزشکی و دارو", "خوراک", "قبض برق", "لوازم التحریر", "نان و لبنیات", "تاکسی اینترنتی", "کتاب و کلاس زبان", "کارمزد بانکی"),
            s.rows.map { it.name },
        )
        assertEquals("%۷۱.۷", s.rows[0].percentText)
        assertEquals("۱۵،۰۰۰،۰۰۰ ریال", s.rows[0].totalText)
        assertEquals(Lucide.House, s.rows[0].icon)
        assertEquals("🍔", s.rows[2].emoji)
        assertEquals("%۰.۱", s.rows.last().percentText)

        vm.previous()
        s = vm.state.value
        assertEquals("آبان ۱۴۰۵", s.periodLabel)
        assertEquals("۱۶،۲۵۲،۰۰۰ ریال", s.valueText)
        assertEquals("مهر", s.compareAxisLabel)
        vm.next()
        vm.selectSide(ReportSide.INCOME)
        s = vm.state.value
        assertEquals("درآمد آذر ۱۴۰۵", s.caption)
        assertEquals("۵۰،۹۷۰،۰۰۰ ریال", s.valueText)
        assertEquals("emerald", s.diffAmountRole)
        assertEquals("پولم از کجا اومده؟", s.breakdownTitle)

        vm.selectSide(ReportSide.EXPENSE)
        vm.selectChartMode(ReportChartMode.DAILY)
        s = vm.state.value
        assertEquals("average", s.summaryKind)
        assertEquals("میانگین هزینه روزانه ", s.summaryText)
        assertEquals("۶۹۷،۴۶۷ ریال", s.summaryAmount)
        assertEquals(30, s.days.size)
        assertEquals(11, s.days.count { it.heightPercent > 0f })
        assertEquals(listOf("۳۰ آذر", "۱ آذر"), s.dailyAxis)
        vm.selectBreakdown(ReportBreakdownView.CHART)
        assertEquals(9, vm.state.value.slices.size)

        vm.openSheet()
        assertTrue(vm.state.value.sheetOpen)
        vm.selectPeriodType(ReportPeriodType.CUSTOM) // انتخابگر بازه هنوز بومی نیست.
        s = vm.state.value
        assertFalse(s.sheetOpen)
        assertEquals(ReportPeriodType.MONTHLY, s.periodType)
        vm.selectPeriodType(ReportPeriodType.DAILY)
        s = vm.state.value
        assertEquals(ReportPeriodType.DAILY, s.periodType)
        assertEquals(ReportChartMode.COMPARE, s.chartMode)
        assertTrue(s.dailyDisabled)
        assertEquals("۱۹ آذر ۱۴۰۵", s.periodLabel)
        vm.selectChartMode(ReportChartMode.DAILY)
        assertEquals(ReportChartMode.COMPARE, vm.state.value.chartMode)

        vm.selectPeriodType(ReportPeriodType.YEARLY)
        s = vm.state.value
        assertEquals("سال ۱۴۰۵", s.periodLabel)
        assertEquals("fiscal", s.summaryKind)
        assertEquals("سال مالی ۱۴۰۵", s.summaryText)
        assertEquals("سال ۱۴۰۵", s.compareAxisLabel)
        assertTrue(s.compareAxisIsCenter)

        // باز کردن دوباره وضعیت همین نشست را نگه می‌دارد و تم را دوباره می‌خواند.
        stored.values.remove("hesabno:theme")
        vm.open()
        s = vm.state.value
        assertEquals(ReportPeriodType.YEARLY, s.periodType)
        assertEquals(null, s.themeRaw)

        assertEquals(0, stored.writes)
        assertTrue(repo.reads > 0)
    }
}

package com.maymoney.app.ui.feature.loans

import com.maymoney.app.domain.model.InstallmentStatusFilter
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.LoanListFilter
import com.maymoney.app.domain.model.LoanPageTab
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

/** ViewModel صفحهٔ «وام‌ها و تسهیلات» (۵j-2): متن‌ها برابر مرجع WebView و هیچ نوشتنی در پایگاه داده. */
@OptIn(ExperimentalCoroutinesApi::class)
class LoansViewModelTest {
    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    @Test
    fun loansListMatchesReferenceAndNeverWrites() {
        val (vm, repo, stored) = LoansTestData.viewModel()
        val s = vm.state.value
        assertTrue(s.loaded)
        assertEquals(LoanPageTab.LOANS, s.tab)
        assertEquals(listOf("۱۴۰،۰۰۰،۰۰۰ ریال", "۱۶۰،۰۰۰،۰۰۰ ریال", "۸۰،۰۰۰،۰۰۰ ریال", "۸۰،۰۰۰،۰۰۰ ریال"), s.summaryTexts)
        assertEquals("در حال پرداخت (۲)", s.view!!.activeCountText)
        assertEquals(listOf("وام مسکن", "قرض از علی"), s.cards.map { it.card.name })
        assertEquals("۵۰،۰۰۰،۰۰۰ ریال (۵ قسط)", s.cards[0].paidText)
        assertEquals("۲،۰۰۰،۰۰۰ ریال", s.cards[0].feeText)
        vm.selectFilter(LoanListFilter.COMPLETED)
        assertEquals(listOf("وام سازمانی"), vm.state.value.cards.map { it.card.name })
        vm.selectFilter(LoanListFilter.ACTIVE)
        vm.openSchedule(LegacyId("1", true))
        assertEquals(12, vm.state.value.rows.size)
        assertEquals("شما ۳ قسط وام سررسید گذشته دارید!", vm.state.value.view!!.schedule!!.bannerText)
        vm.selectScheduleStatus(InstallmentStatusFilter.OVERDUE)
        assertEquals(listOf("قسط ۶ از ۱۲", "قسط ۷ از ۱۲", "قسط ۸ از ۱۲"), vm.state.value.rows.map { it.row.label })
        vm.selectScheduleLoan(null)
        vm.selectScheduleStatus(InstallmentStatusFilter.ALL)
        assertEquals(22, vm.state.value.rows.size)
        vm.closeSchedule()
        assertNull(vm.state.value.view!!.schedule)
        vm.selectTab(LoanPageTab.PURCHASES)
        val p = vm.state.value
        assertEquals(listOf("گوشی موبایل", "صندوق فامیلی", "قرعه‌کشی همکاران"), p.cards.map { it.card.name })
        assertEquals("در حال پرداخت (۳)", p.view!!.activeCountText)
        // پرسش ۱۴ (تصمیم مالک، A-3؛ پیش‌تر اصلاح ۳ مانده ۴۰ و ۲ میلیون را اینجا تکرار می‌کرد): خانهٔ دوم «مبلغ کل سهم»
        // با مبلغ کل ۶۰ و ۱۰ میلیون مثل مقدار مرجع WebView؛ مانده‌ی بدهی در «مانده اقساط».
        assertEquals(listOf("مبلغ کل سهم:", "مبلغ کل سهم:"), p.cards.drop(1).map { it.card.secondLabel })
        assertEquals(listOf("۶۰،۰۰۰،۰۰۰ ریال", "۱۰،۰۰۰،۰۰۰ ریال"), p.cards.drop(1).map { it.secondText })
        assertEquals(listOf("۴۰،۰۰۰،۰۰۰ ریال", "۲،۰۰۰،۰۰۰ ریال"), p.cards.drop(1).map { it.remainingText })
        assertEquals(listOf("۱۳۲،۰۰۰،۰۰۰ ریال", "۱۰،۰۰۰،۰۰۰ ریال", "۵۶،۰۰۰،۰۰۰ ریال", "۷۴،۰۰۰،۰۰۰ ریال"), p.summaryTexts)
        vm.refresh()
        assertEquals(LoanPageTab.PURCHASES, vm.state.value.tab)
        vm.open()
        assertEquals(LoanPageTab.LOANS, vm.state.value.tab)
        assertEquals(0, stored.writes)
        assertEquals(3, repo.reads)
    }

    @Test
    fun emptyAndTomanAndTheme() {
        val (vm, _, stored) = LoansTestData.viewModel(theme = "light", empty = true, currency = "toman")
        val s = vm.state.value
        assertEquals("light", s.themeRaw)
        assertEquals("وامی ثبت نشده است", s.view!!.emptyTitle)
        // تصمیم صاحب پروژه (۱۴۰۵/۰۹/۲۱): «toman» ذخیره‌شده نادیده گرفته می‌شود؛ همیشه ریال، بدون ضریب.
        assertEquals("۰ ریال", s.summaryTexts[0])
        assertEquals("ریال", s.currencyLabel)
        assertEquals(0, stored.writes)
    }
}

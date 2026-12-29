package com.maymoney.app.ui.feature.fiscal

import com.maymoney.app.domain.model.FiscalTrialTab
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
 * ViewModel «سال مالی و دوره‌ها» (بند ۶-۲) روی دادهٔ مرجع `main` (همان عکس‌های `work/ref-item6`): متن‌های فهرست و جزئیات مثل
 * WebView جز اصلاح‌های ثبت‌شدهٔ ۶-۱ (زیان علامت‌دار، برچسب گروه بی «کد:»)، زبانه/جست‌وجو فقط در حافظه، و هیچ نوشتن و هیچ
 * خواندن `hesabno:currency`.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class FiscalYearsViewModelTest {
    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    @Test
    fun listMatchesTheWebViewReference() {
        val f = FiscalYearsTestData.viewModel()
        val s = f.vm.state.value
        assertTrue(s.loaded)
        assertEquals("۵ دوره ثبت‌شده", s.view!!.countText)
        assertEquals(listOf("دوره مالی تابستان", "۱۴۰۵", "۱۴۰۴", "۱۴۰۳", "۱۴۰۲"), s.cards.map { it.card.titleText })
        assertEquals(listOf(false, true, false, false, false), s.cards.map { it.card.open })
        assertEquals(
            // C-9 بخش ۲ (B131/B133/B134): سود جاری Native ۱۵۵،۶۴۳،۰۰۰ (WebView ۱۵۵،۰۲۳،۰۰۰؛ `FiscalYearPageRulesTest` با `webViewClosing`).
            listOf("سود قطعی: ۰ ریال", "سود جاری: ۱۵۵،۶۴۳،۰۰۰ ریال", "سود قطعی: ۲۹،۴۳۰،۰۰۰ ریال", "سود قطعی: -۲،۵۰۰،۰۰۰ ریال", "سود قطعی: ۰ ریال"),
            s.cards.map { it.card.footerLabel + " " + it.footerAmountText },
        )
        assertEquals("—", s.cards[4].card.startText)
        assertEquals(0, f.stored.writes)
        assertFalse("hesabno:currency" in f.stored.reads)
        assertEquals(1, f.loads())
    }

    @Test
    fun openDetailMatchesTheWebViewReference() {
        val f = FiscalYearsTestData.viewModel()
        f.vm.selectPeriod(1)
        val d = f.vm.state.value.detail!!
        assertTrue(d.detail.open)
        assertEquals("سال مالی 1405", d.detail.title)
        assertEquals("۱۴۰۵/۰۱/۰۱ تا ۱۴۰۵/۱۲/۲۹", d.detail.rangeText)
        assertEquals("+۲۱۱،۴۷۰،۰۰۰ ریال", d.incomeText)
        // C-9 بخش ۲ (B133/B134): هزینه از ماندهٔ خودِ هر سرفصل و با سرفصل غیرفعال (WebView «-۵۶،۴۴۷،۰۰۰» و «+۱۵۵،۰۲۳،۰۰۰»).
        assertEquals("-۵۵،۸۲۷،۰۰۰ ریال", d.expenseText)
        assertEquals("+۱۵۵،۶۴۳،۰۰۰ ریال", d.netText)
        assertEquals("۳۹ سند مالی", d.documentText)
    }

    @Test
    fun closedDetailClosingAndArchive() {
        val f = FiscalYearsTestData.viewModel()
        f.vm.selectPeriod(2)
        val s = f.vm.state.value
        val d = s.detail!!
        assertFalse(d.detail.open)
        assertEquals("+۳۰،۰۰۰،۰۰۰ ریال", d.incomeText)
        assertEquals("-۵۷۰،۰۰۰ ریال", d.expenseText)
        assertEquals("+۲۹،۴۳۰،۰۰۰ ریال", d.netText)
        assertEquals("۱۴۰۴/۱۲/۲۹ ۲۳:۵۹", d.detail.closedAtText)
        assertEquals("آرشیو تراکنش‌های ثبت‌شده در دوره مالی سال مالی 1404", d.archiveYearText)
        f.vm.openClosing()
        val c = f.vm.state.value.closing!!
        assertEquals(FiscalOverlay.CLOSING, f.vm.state.value.overlay)
        assertEquals("شماره ۳۴", c.closingDocText)
        assertEquals("شماره ۱", c.openingDocText)
        assertEquals("سود (زیان) انباشته", c.destination)
        // اصلاح ۱: ماندهٔ منفی «وام مسکن» علامت‌دار (WebView فقط «ریال»).
        assertEquals(listOf("ملت" to "۴۹،۴۳۰،۰۰۰ ریال", "وام مسکن" to "-۵۰،۰۰۰،۰۰۰ ریال", "صندوق" to "۰ ریال"), c.accounts)
        f.vm.closeOverlay()
        f.vm.openArchive()
        val rows = f.vm.state.value.archiveRows
        assertEquals("حقوق اسفند", rows[0].title)
        assertEquals(listOf("سند #۱", "ملت", "۱۴۰۴/۱۲/۰۱"), rows[0].metaParts)
        assertEquals("+۳۰،۰۰۰،۰۰۰ ریال", rows[0].amountText)
        assertEquals("-۴۵۰،۰۰۰ ریال", rows[1].amountText)
        f.vm.setArchiveQuery("نان")
        assertEquals(listOf("خرید نان"), f.vm.state.value.archiveRows.map { it.title })
        assertEquals(0, f.stored.writes)
    }

    @Test
    fun deactivatedPeriodWithoutSummaryHasNoClosingSheet() {
        val f = FiscalYearsTestData.viewModel()
        f.vm.selectPeriod(0)
        assertFalse(f.vm.state.value.detail!!.detail.open)
        assertNull(f.vm.state.value.closing)
        f.vm.openClosing()
        assertEquals(FiscalOverlay.NONE, f.vm.state.value.overlay)
    }

    @Test
    fun trialTabsSearchAndFix6() {
        val f = FiscalYearsTestData.viewModel()
        f.vm.selectPeriod(1)
        f.vm.openTrial()
        val temporary = f.vm.state.value.trialRows
        // C-9 بخش ۲ (B134): سرفصل غیرفعال «سرگرمی قدیمی» (۷۰۰،۰۰۰) هم بسته می‌شود (WebView ۱۲ ردیف).
        assertEquals(13, temporary.size)
        assertEquals("۷۰۰،۰۰۰ ریال", temporary.first { it.name == "سرگرمی قدیمی" }.amountText)
        assertEquals("خوراک", temporary[0].name)
        assertEquals("هزینه", temporary[0].groupText)
        assertEquals("۵،۸۹۰،۰۰۰ ریال", temporary[0].amountText)
        assertEquals("مانده پس از بستن: ۰", temporary[0].subText)
        f.vm.selectTrialTab(FiscalTrialTab.PERMANENT)
        val permanent = f.vm.state.value.trialRows
        assertEquals(listOf("ملت", "بانک ملی", "جاری ملت", "صندوق", "علی", "وام مسکن", "سرمایه اولیه", "حسن"), permanent.map { it.name })
        assertEquals("انتقال به سال جدید (بستانکار)", permanent[5].subText)
        assertEquals("۵۰،۰۰۰،۰۰۰ ریال", permanent[5].amountText)
        // اصلاح ۶: زیرحساب کددار «جاری ملت» هم برچسب گروه دارد.
        assertEquals("بانک", permanent[2].groupText)
        assertNotNull(permanent[1].logo)
        // زبانه میان باز و بسته شدن می‌ماند؛ جست‌وجو از نو.
        f.vm.setTrialQuery("علی")
        assertEquals(listOf("علی"), f.vm.state.value.trialRows.map { it.name })
        f.vm.closeOverlay()
        f.vm.openTrial()
        assertEquals(FiscalTrialTab.PERMANENT, f.vm.state.value.trialTab)
        assertEquals("", f.vm.state.value.trialQuery)
        f.vm.setTrialQuery("حقوق")
        assertEquals("حسابی یافت نشد", f.vm.state.value.trialEmptyText)
        assertTrue(f.vm.state.value.trialRows.isEmpty())
        assertEquals(0, f.stored.writes)
    }

    @Test
    fun closeDetailAndOpenResetTheOverlays() {
        val f = FiscalYearsTestData.viewModel("light")
        assertEquals("light", f.vm.state.value.themeRaw)
        f.vm.selectPeriod(1)
        f.vm.openTrial()
        f.vm.closeDetail()
        assertNull(f.vm.state.value.detail)
        assertEquals(FiscalOverlay.NONE, f.vm.state.value.overlay)
        f.vm.open()
        assertEquals(2, f.loads())
        assertNull(f.vm.state.value.selected)
    }
}

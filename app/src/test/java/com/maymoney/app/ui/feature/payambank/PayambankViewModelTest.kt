package com.maymoney.app.ui.feature.payambank

import com.maymoney.app.domain.model.BankSmsFilter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** ViewModel صفحهٔ «پیامبانک هوشمند» (۵l-2): متن‌ها برابر مرجع WebView، فیلتر/جست‌وجوی درون‌حافظه و هیچ نوشتنی. */
@OptIn(ExperimentalCoroutinesApi::class)
class PayambankViewModelTest {
    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    @Test
    fun inboxMatchesReferenceAndNeverWrites() {
        val f = PayambankTestData.viewModel()
        val s = f.vm.state.value
        assertTrue(s.loaded)
        assertEquals("۳", s.pendingText)
        assertEquals("ریال", s.currencyLabel)
        val cards = s.view!!.cards
        assertEquals(listOf("بانک ملت", "بانک ملی", "بانک شتاب", "بلوبانک", "بانک سامان"), cards.map { it.bankName })
        assertEquals("-۱،۴۵۰،۰۰۰", cards[0].amountText)
        assertEquals("مانده: ۲۵،۸۰۰،۰۰۰", cards[0].balanceText)
        assertEquals("سه‌شنبه، ۱۷ آذر ۱۴۰۵", cards[3].receivedLabel)
        assertEquals("بانک ملی", cards[1].accountName)
        f.vm.selectFilter(BankSmsFilter.UNREGISTERED)
        assertEquals(listOf("بانک ملت", "بانک شتاب", "بانک سامان"), f.vm.state.value.view!!.cards.map { it.bankName })
        assertEquals("۳", f.vm.state.value.pendingText)
        f.vm.selectFilter(BankSmsFilter.ALL)
        f.vm.setQuery("کارت")
        assertEquals(listOf("بلوبانک"), f.vm.state.value.view!!.cards.map { it.bankName })
        f.vm.refresh()
        assertEquals(BankSmsFilter.ALL, f.vm.state.value.filter)
        assertEquals(5, f.vm.state.value.view!!.cards.size)
        assertEquals(0, f.stored.writes)
        assertEquals(2, f.repo.messageReads)
        assertEquals(2, f.repo.accountReads)
    }

    @Test
    fun emptyTomanAndTheme() {
        val f = PayambankTestData.viewModel(theme = "light", view = "sms-empty", currency = "toman")
        val s = f.vm.state.value
        assertEquals("light", s.themeRaw)
        assertEquals("", s.pendingText)
        // تصمیم صاحب پروژه (۱۴۰۵/۰۹/۲۱): «toman» ذخیره‌شده نادیده گرفته می‌شود؛ همیشه ریال، بدون ضریب.
        assertEquals("ریال", s.currencyLabel)
        assertTrue(s.view!!.cards.isEmpty())
        assertEquals(0, s.view!!.totalCount)
        assertEquals(0, f.stored.writes)
    }
}

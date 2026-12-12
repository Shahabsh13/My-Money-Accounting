package com.maymoney.app.ui.feature.recurring

import com.maymoney.app.domain.model.RecurringFilter
import com.maymoney.app.domain.model.ShortcutRowKind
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

/** ViewModel صفحهٔ «دوره‌ای و میانبرهای سریع» (بند ۳-۲): متن‌ها برابر مرجع WebView (با اصلاح‌های Native)، زبانه/فیلتر درون‌حافظه و هیچ نوشتنی. */
@OptIn(ExperimentalCoroutinesApi::class)
class RecurringViewModelTest {
    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    @Test
    fun recurringMatchesReferenceAndNeverWrites() {
        val f = RecurringTestData.viewModel()
        val s = f.vm.state.value
        assertTrue(s.loaded)
        assertEquals(RecurringTab.RECURRING, s.tab)
        assertEquals("۲۷،۱۰۰،۰۰۰ ریال", s.expenseText)
        assertEquals("۴۸،۱۶۶،۶۶۹ ریال", s.incomeText)
        assertEquals("۳", s.dueText)
        // اصلاح ۴: «هزینه‌ها» ۶ (WebView ۷).
        assertEquals(listOf("۱۲", "۶", "۳", "۲", "۱"), s.filterCounts)
        assertEquals(12, s.cards.size)
        assertEquals("− ۱۵،۰۰۰،۰۰۰ ریال", s.cards[0].amountText)
        assertEquals("⇄ ۵،۰۰۰،۰۰۰ ریال", s.cards[3].amountText)
        assertNotNull(s.cards[0].bankLogo) // «بانک ملت» با لوگوی رسمی 069
        assertNull(s.cards[4].bankLogo) // «صندوق»
        f.vm.selectFilter(RecurringFilter.PAUSED)
        assertEquals(listOf("شارژ ساختمان"), f.vm.state.value.cards.map { it.card.title })
        f.vm.selectTab(RecurringTab.SHORTCUTS)
        val sc = f.vm.state.value
        assertEquals(RecurringTab.SHORTCUTS, sc.tab)
        assertEquals(RecurringFilter.ALL, sc.filter)
        val rows = sc.shortcuts!!.rows
        assertEquals(6, rows.size)
        assertEquals("۱۵۰،۰۰۰ ریال · سرفصل: نان و لبنیات · حساب: بانک ملت", rows[0].subtitle)
        assertEquals(ShortcutRowKind.TRANSFER, rows[3].kind) // اصلاح ۸
        assertEquals(ShortcutRowKind.OTHER, rows[4].kind) // میانبر بی‌نوع: «میانبر» کهربایی مثل خانه (تصمیم صاحب پروژه)
        assertEquals("میانبر", rows[4].badge)
        assertEquals("مبلغ متغیر · سرفصل: متفرقه", rows[5].subtitle) // اصلاح ۹
        assertFalse(rows[2].enabled)
        f.vm.open(RecurringTab.RECURRING)
        assertEquals(RecurringTab.RECURRING, f.vm.state.value.tab)
        assertEquals(0, f.stored.writes)
        assertEquals(2, f.repo.ruleReads)
        assertEquals(2, f.repo.shortcutReads)
    }

    @Test
    fun emptyTomanAndTheme() {
        val f = RecurringTestData.viewModel(theme = "light", empty = true, currency = "toman")
        val s = f.vm.state.value
        assertEquals("light", s.themeRaw)
        // تصمیم صاحب پروژه (۱۴۰۵/۰۹/۲۱): «toman» ذخیره‌شده نادیده گرفته می‌شود؛ همیشه ریال، بدون ضریب.
        assertEquals("۰ ریال", s.expenseText)
        assertEquals("", s.dueText)
        assertTrue(s.cards.isEmpty())
        assertTrue(s.shortcuts!!.rows.isEmpty())
        f.vm.open(RecurringTab.SHORTCUTS)
        assertEquals(RecurringTab.SHORTCUTS, f.vm.state.value.tab)
        assertEquals(0, f.stored.writes)
    }
}

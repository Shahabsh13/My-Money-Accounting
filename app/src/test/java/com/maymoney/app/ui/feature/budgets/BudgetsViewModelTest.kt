package com.maymoney.app.ui.feature.budgets

import com.maymoney.app.domain.model.BudgetStatusLevel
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

/** ViewModel صفحهٔ «بودجه‌بندی هوشمند» (۵k-2): متن‌ها برابر مرجع WebView و هیچ نوشتنی در پایگاه داده. */
@OptIn(ExperimentalCoroutinesApi::class)
class BudgetsViewModelTest {
    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    @Test
    fun budgetPageMatchesReferenceAndNeverWrites() {
        val f = BudgetsTestData.viewModel()
        val s = f.vm.state.value
        assertTrue(s.loaded)
        assertEquals("آذر ۱۴۰۵", s.periodText)
        assertEquals("۳۰،۰۰۰،۰۰۰ ریال", s.limitText)
        assertEquals("۲۱،۷۲۴،۰۰۰ ریال", s.spentText)
        assertEquals("۸،۲۷۶،۰۰۰ ریال", s.remainingText)
        assertEquals("۷۲٪", s.percentText)
        assertEquals(BudgetStatusLevel.MANAGE, s.view!!.overview.level)
        assertEquals("۰ ریال", s.zeroText)
        assertEquals("۱۱ روز", s.daysText)
        assertEquals("۷۵۲،۳۶۴ ریال / روز", s.dailyText)
        // WebView «۶ مورد»؛ Native بودجهٔ با سال/ماه عددی را هم نشان می‌دهد (اصلاح ۱ گذر ناسازگاری‌ها).
        assertEquals("۷ مورد", s.countText)
        // تصمیم ۸: «قبوض» (دستهٔ «قبض») دیگر «قبض برق» را با `includes` نمی‌شمارد ⇒ ۰٪ (WebView ۲٪).
        assertEquals(listOf("۷۲٪", "۸۶٪", "۱۰۰٪", "۶۰٪", "۱۲۵٪", "۰٪", "۱۴۳٪"), s.cards.map { it.percentText })
        assertEquals(listOf("سقف کل هزینه‌های ماهانه", "خوراک و سوپرمارکت", "اجاره", "رفت و آمد", "درمان سالانه", "قبوض", "عددی (نمایش داده نمی‌شود)"), s.cards.map { it.card.title })
        assertEquals("۲۱۰،۰۰۰ ریال", s.cards[1].remainingText)
        assertEquals("۱،۲۹۰،۰۰۰ ریال", s.cards[1].spentText)
        assertTrue(s.cards[1].card.rollover)
        f.vm.refresh()
        assertEquals(s.cards, f.vm.state.value.cards)
        assertEquals(0, f.stored.writes)
        assertEquals(0, f.accounts.writes)
        assertEquals(2, f.repo.budgetReads)
        assertEquals(2, f.repo.documentReads)
    }

    @Test
    fun emptyTomanAndTheme() {
        val f = BudgetsTestData.viewModel(theme = "light", view = "budget-empty", currency = "toman")
        val s = f.vm.state.value
        assertEquals("light", s.themeRaw)
        assertTrue(s.cards.isEmpty())
        assertEquals("۰ مورد", s.countText)
        // تصمیم صاحب پروژه (۱۴۰۵/۰۹/۲۱): «toman» ذخیره‌شده نادیده گرفته می‌شود؛ همیشه ریال، بدون ضریب.
        assertEquals("۰ ریال", s.limitText)
        assertEquals("۲۱،۷۲۴،۰۰۰ ریال", s.spentText)
        assertEquals("ایمن و کنترل‌شده", s.view!!.overview.level.label)
        assertEquals("۰ ریال / روز", s.dailyText)
        assertEquals(0, f.stored.writes)
        assertEquals("toman", f.stored.values["hesabno:currency"])
    }
}

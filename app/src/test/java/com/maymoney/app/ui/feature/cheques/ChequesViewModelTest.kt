package com.maymoney.app.ui.feature.cheques

import com.maymoney.app.domain.model.ChequeStatusFilter
import com.maymoney.app.domain.model.ChequeStatusKey
import com.maymoney.app.domain.model.ChequeTypeFilter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** صفحهٔ «مدیریت چک‌ها» (۵i): داده فقط خوانده می‌شود، زبانه/فیلتر/جست‌وجو محلی‌اند و هیچ نوشتنی نیست. */
@OptIn(ExperimentalCoroutinesApi::class)
class ChequesViewModelTest {
    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    private fun titles(view: String) =
        ChequesTestData.fixture["views"]!!.jsonObject[view]!!.jsonObject["cards"]!!.jsonArray.map { it.jsonObject["title"]!!.jsonPrimitive.content }

    @Test
    fun readsFiltersAndSearchesWithoutWriting() {
        val repo = ChequesTestData.Repo()
        val stored = ChequesTestData.Stored(mutableMapOf("hesabno:currency" to "rial"))
        val vm = ChequesViewModel(ChequesTestData.useCase(repo, stored), stored)
        var s = vm.state.value
        assertTrue(s.loaded)
        assertNull(s.themeRaw)
        assertEquals("۴", s.pendingCountText)
        assertEquals(titles("all"), s.cards.map { it.card.title })
        assertEquals("+ ۲۵،۰۰۰،۰۰۰ ریال", s.cards[0].amountText)
        assertEquals("۱۲،۰۰۰،۰۰۰ ریال", s.cards[1].amountText)
        assertEquals("تایید وصول به حساب", s.cards[0].card.pendingConfirmLabel)
        val bankHold = s.cards.single { it.card.metaChip != null }
        assertEquals(ChequeStatusKey.BANK_HOLD, bankHold.card.cardKey)

        vm.selectType(ChequeTypeFilter.INCOME)
        assertEquals(titles("income"), vm.state.value.cards.map { it.card.title })
        vm.selectStatus(ChequeStatusFilter.BOUNCED)
        // تصمیم ۱ (قاعدهٔ `Cs`): «چک قدیمی برگشتی» (`returned`) هم برگشتی است؛ مرجع WebView فقط `bounced` را داشت.
        assertEquals(
            titles("income-bounced").toMutableList().apply { add(indexOf("چک برگشتی رضا"), "چک قدیمی برگشتی") },
            vm.state.value.cards.map { it.card.title },
        )
        vm.selectType(ChequeTypeFilter.ALL)
        vm.selectStatus(ChequeStatusFilter.ALL)
        vm.setQuery("441")
        assertEquals(titles("search-441"), vm.state.value.cards.map { it.card.title })
        vm.setQuery("zzz")
        s = vm.state.value
        assertTrue(s.cards.isEmpty())
        assertEquals("۴", s.pendingCountText)

        vm.refresh()
        assertEquals("zzz", vm.state.value.query)
        assertEquals(2, repo.reads)
        assertEquals(0, stored.writes)
    }

    @Test
    fun tomanThemeAndBankLogo() {
        val stored = ChequesTestData.Stored(mutableMapOf("hesabno:currency" to "toman", "hesabno:theme" to "light"))
        val vm = ChequesViewModel(ChequesTestData.useCase(ChequesTestData.Repo(), stored), stored)
        val s = vm.state.value
        assertEquals("light", s.themeRaw)
        // تصمیم صاحب پروژه (۱۴۰۵/۰۹/۲۱): «toman» ذخیره‌شده نادیده گرفته می‌شود؛ همیشه ریال، بدون ضریب.
        assertEquals("+ ۲۵،۰۰۰،۰۰۰ ریال", s.cards[0].amountText)
        val partial = s.cards.single { it.card.title == "چک تسویه جزئی" }
        assertEquals("پرداخت جایگزین: ۴٬۰۰۰٬۰۰۰ از ۱۰٬۰۰۰٬۰۰۰ ریال · مانده: ۶٬۰۰۰٬۰۰۰", partial.card.resolutionText)
        val melli = s.cards.single { it.card.accountValue == "بانک ملی" }
        assertEquals("ملی", melli.card.bankLogoKey)
        assertEquals(0, stored.writes)
    }
}

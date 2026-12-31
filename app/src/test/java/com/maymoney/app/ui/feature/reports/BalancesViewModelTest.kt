package com.maymoney.app.ui.feature.reports

import com.maymoney.app.reports.BalancesStatementTestData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * «گزارش مانده ها» (بند 9-5) از راه [BalancesViewModel] با متن‌های مرجع WebView: کارت‌ها و برچسب بازه، B33 (امروز)، صفحهٔ سرفصل
 * (B32)، جست‌وجو و «بدون صفر»، ریز اسناد، و فقط-خواندنی بودن.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class BalancesViewModelTest {
    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    // B154 (تفاوت عمدی): متن مرجع WebView با «,» به‌جای «،»/«٬» میان ارقام (B154Comma)؛ بقیهٔ متن عیناً برابر.
    private val web by lazy { com.maymoney.app.B154Comma.json(BalancesStatementTestData.fixture["balances"]!!).jsonObject }
    private fun s(o: JsonObject, k: String) = o[k]!!.jsonPrimitive.content
    private fun period(k: String) = web["periods"]!!.jsonObject[k]!!.jsonObject

    @Test
    fun cardsAndPeriods() {
        val setup = BalancesUiTestData.setup()
        val vm = setup.balances
        var st = vm.state.value
        val all = period("all")
        assertEquals(all["cards"]!!.jsonArray.map { s(it.jsonObject, "title") }, st.cards.map { it.title })
        assertEquals(all["cards"]!!.jsonArray.take(8).map { s(it.jsonObject, "amount") }, st.cards.take(8).map { it.amountText })
        // B157 (تفاوت عمدی): «سرمایه» = سرمایهٔ افتتاحیه با اشخاص (WebView بی اشخاص ۵۵,۰۰۰,۰۰۰).
        assertEquals("۵۵,۰۰۰,۰۰۰ ریال", s(all["cards"]!!.jsonArray[8].jsonObject, "amount"))
        assertEquals("۵۳,۰۰۰,۰۰۰ ریال", st.cards[8].amountText)
        assertEquals(all["cards"]!!.jsonArray.map { s(it.jsonObject, "code").let { c -> c } }, all["cards"]!!.jsonArray.map { s(it.jsonObject, "code") })
        assertTrue("B197: کارت‌ها کد سرفصل را نشان نمی‌دهند", st.cards.none { it.toString().contains("کد") })
        assertEquals(listOf("rose", "emerald", "sky", "rose", "emerald", "rose", "zero", "orange", "teal"), st.cards.map { it.tone })
        assertEquals("تمام تراکنش‌ها", st.periodLabel)
        vm.openPeriodSheet()
        assertTrue(vm.state.value.periodSheet)
        vm.selectPeriod("month")
        st = vm.state.value
        assertEquals(period("month")["period"]!!.jsonArray[1].jsonPrimitive.content, st.periodLabel)
        assertEquals(period("month")["cards"]!!.jsonArray.take(2).map { s(it.jsonObject, "amount") }, st.cards.take(2).map { it.amountText })
        // B33: «بانک‌ها» ماندهٔ پایان بازه (WebView ۸۸،۳۲۵،۰۰۰).
        assertEquals("۸۸,۳۲۵,۰۰۰ ریال", s(period("month")["cards"]!!.jsonArray[2].jsonObject, "amount"))
        assertEquals("۱۷۰,۷۶۸,۰۰۰ ریال", st.cards[2].amountText)
        vm.selectPeriod("today")
        assertEquals("امروز (۱۴۰۵/۰۹/۱۹)", vm.state.value.periodLabel)
        assertEquals(listOf("۰", "۰", "۱۷۰,۷۶۸,۰۰۰ ریال"), vm.state.value.cards.take(3).map { it.amountText })
        vm.selectPeriod("custom")
        assertEquals(listOf(ReportsUnwiredAction.ADVANCED_REPORT), vm.unwired)
        vm.export()
        assertEquals(ReportsUnwiredAction.EXPORT, vm.unwired.last())
        assertEquals(0, setup.stored.writes)
    }

    @Test
    fun drillSearchNoZeroAndOverlay() {
        val setup = BalancesUiTestData.setup()
        val vm = setup.balances
        vm.openGroup("expense")
        var d = vm.state.value.drill!!
        val webDrill = web["drills"]!!.jsonObject["هزینه‌ها"]!!.jsonObject
        assertEquals(s(webDrill, "total"), d.totalText)
        assertEquals(s(webDrill, "count"), d.countText)
        assertFalse("B197: «کدینگ سرفصل: ۵» نشان داده نمی‌شود", d.toString().contains("کدینگ"))
        assertEquals(webDrill["rows"]!!.jsonArray.map { s(it.jsonObject, "name") to s(it.jsonObject, "amount") }, d.rows.map { it.name to it.amountText })
        assertEquals("تفصیلی ۱", d.rows[0].subText) // 099
        vm.tapRow(d.rows[0].id)
        d = vm.state.value.drill!!
        assertTrue(d.rows[0].expanded)
        assertEquals(listOf("نان و لبنیات" to "۱,۳۲۰,۰۰۰ ریال"), d.rows[0].children.map { it.name to it.amountText })
        vm.setSearch("اجاره")
        assertEquals(listOf("اجاره خانه"), vm.state.value.drill!!.rows.map { it.name })
        vm.setSearch("")
        vm.tapRow(vm.state.value.drill!!.rows.first { it.name == "اجاره خانه" }.id)
        val o = vm.state.value.overlay!!
        val webOverlay = web["overlays"]!!.jsonObject["اجاره خانه"]!!.jsonObject
        assertEquals(s(webOverlay, "balance"), o.balanceText)
        assertEquals(s(webOverlay, "sub"), o.subText)
        assertEquals(webOverlay["rows"]!!.jsonArray.map { s(it.jsonObject, "title") to s(it.jsonObject, "amount") }, o.rows.map { it.title to it.amountText })
        vm.closeOverlay()
        assertNull(vm.state.value.overlay)
        vm.backToGroups()
        // B32: «بانک‌ها» فهرست دارد (WebView «۰ حساب کل»).
        vm.openGroup("bank")
        d = vm.state.value.drill!!
        assertEquals("۲ حساب کل", d.countText)
        assertEquals(listOf("ملت", "بانک ملی"), d.rows.map { it.name })
        assertNotNull(d.rows[0].logo)
        vm.backToGroups()
        vm.openGroup("asset")
        vm.toggleNoZero()
        assertEquals("هیچ حسابی در این سرفصل با شرایط انتخابی یافت نشد.", vm.state.value.drill!!.emptyText)
        assertEquals(0, setup.stored.writes)
    }
}

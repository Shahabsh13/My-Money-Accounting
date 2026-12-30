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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * «گزارش صورتحساب» (بند 9-5) از راه [StatementViewModel] با متن‌های مرجع WebView: حالت خالی، گروه بانک‌ها (ردیف‌به‌ردیف)، گروه
 * هزینه (B5/B35، B34)، چیدمان و جست‌وجو، برگهٔ انتخاب حساب، تنظیمات پیشرفته و فقط-خواندنی بودن.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class StatementViewModelTest {
    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    // B154 (تفاوت عمدی): متن مرجع WebView با «,» به‌جای «،»/«٬» میان ارقام (B154Comma)؛ بقیهٔ متن عیناً برابر.
    private val web by lazy { com.maymoney.app.B154Comma.json(BalancesStatementTestData.fixture["statement"]!!).jsonObject }
    private fun s(o: JsonObject, k: String) = o[k]!!.jsonPrimitive.content
    private fun group(k: String) = web["groups"]!!.jsonObject[k]!!.jsonObject

    @Test
    fun emptyStateAndBankGroup() {
        val setup = BalancesUiTestData.setup()
        val vm = setup.statement
        var st = vm.state.value
        assertNull(st.head)
        assertEquals("ماه جاری (آذر)", st.periodLabel)
        assertTrue(web["empty"]!!.jsonArray.map { it.jsonPrimitive.content }.contains("حساب یا گروهی انتخاب نشده است"))
        vm.selectGroup("group:bank")
        st = vm.state.value
        val ref = group("کل حساب‌های بانکی|month")
        assertEquals("کل حساب‌های بانکی", st.head!!.name)
        assertEquals("گردش تجمیعی کل", st.head!!.badge)
        assertEquals(ref["head"]!!.jsonArray[4].jsonPrimitive.content, st.head!!.balanceText)
        assertNull(st.head!!.natureText)
        val cards = ref["cards"]!!.jsonArray.map { it.jsonObject }
        assertEquals(cards.map { s(it, "date") }, st.rows.map { it.dateText })
        assertEquals(cards.map { s(it, "party") }, st.rows.map { it.partyName })
        // B35: فقط انتقال میان دو بانک («+ ۱۰،۰۰۰،۰۰۰» ⇒ «۰ ریال») متفاوت است.
        val diff = cards.indices.filter { s(cards[it], "amount") != st.rows[it].amountText || s(cards[it], "running") != st.rows[it].runningText }
        assertEquals(listOf("۰ ریال"), diff.map { st.rows[it].amountText })
        assertEquals("+ ۱۳۷,۴۴۳,۰۰۰ ریال", st.opening!!.amountText)
        assertEquals(false, st.opening!!.onTop)
        assertEquals(listOf("پروژه: بازسازی", "عضو خانواده: سارا", "چک ۱۱۳"), st.rows.first { it.key == "105-fee" }.chips.map { it.text })
        vm.toggleSort()
        assertTrue(vm.state.value.opening!!.onTop)
        assertEquals(cards.map { s(it, "date") }.reversed(), vm.state.value.rows.map { it.dateText })
        vm.setSearch("114")
        assertEquals(1, vm.state.value.rows.size)
        assertEquals(0, setup.stored.writes)
    }

    @Test
    fun expenseGroupPickerAndSettings() {
        val setup = BalancesUiTestData.setup()
        val vm = setup.statement
        vm.selectGroup("group:expense")
        var st = vm.state.value
        // B34: «مانده کل فعلی» ۵۸،۸۶۸،۰۰۰ (WebView ۶۰،۱۸۸،۰۰۰).
        assertEquals("۶۰,۱۸۸,۰۰۰ ریال", group("کل هزینه‌ها|month")["head"]!!.jsonArray[4].jsonPrimitive.content)
        assertEquals("۵۸,۸۶۸,۰۰۰ ریال", st.head!!.balanceText)
        assertEquals("بد", st.head!!.natureText)
        assertEquals(15, st.rows.size)
        assertEquals("+ ۳۳,۴۵۷,۰۰۰ ریال", st.opening!!.amountText)
        assertEquals("۵۸,۲۷۸,۰۰۰ ریال", st.rows.first().runningText)
        assertEquals("برای سارا", group("کل هزینه‌ها|month")["cards"]!!.jsonArray.map { it.jsonObject }.first { s(it, "doc") == "103" }["notes"]!!.jsonPrimitive.content)
        vm.selectPeriod("today")
        assertEquals("تراکنشی برای این حساب در بازه انتخابی یافت نشد.", vm.state.value.emptyText)
        vm.selectPeriod("month")
        // B158: برگهٔ انتخاب = `Mr` (زبانهٔ گروه انتخاب، ردیف «کل <گروه>» بنفش، درخت هزینه با زیرمجموعه‌ها، انتخاب با کلید).
        vm.openPicker()
        st = vm.state.value
        assertEquals("expense", st.picker!!.group)
        assertEquals("گزارش صورتحساب", st.picker!!.sheet.title)
        assertEquals("کل هزینه‌ها", st.picker!!.groupTitle)
        assertTrue(st.picker!!.showGroupRow)
        assertTrue(st.picker!!.sheet.hierarchical)
        assertTrue(st.picker!!.sheet.pinned.isEmpty())
        val foodParent = st.picker!!.sheet.parents.first { it.item.name == "خوراک" }
        vm.pickerToggle(foodParent.item.key)
        assertTrue(vm.state.value.picker!!.sheet.parents.first { it.item.name == "خوراک" }.children.any { it.name == "نان و لبنیات" })
        vm.pickerSearch("نان")
        assertTrue(!vm.state.value.picker!!.showGroupRow)
        vm.pickerSearch("")
        vm.pickerGroup("bank")
        assertEquals("کل بانک‌ها", vm.state.value.picker!!.groupTitle)
        assertTrue(vm.state.value.picker!!.sheet.flat.isNotEmpty())
        vm.pickerGroup("expense")
        vm.pickerChoose(foodParent.item.key)
        st = vm.state.value
        assertNull(st.picker)
        assertEquals("خوراک", st.head!!.name)
        assertEquals("هزینه‌ها", st.head!!.badge)
        assertTrue(st.rows.none { it.partyName == "خوراک" })
        // B158: «کل <گروه>» برگه (`onSelectGroup`) ⇒ انتخاب گروهی `group_<id>` با نام «کل <برچسب زبانه>».
        vm.openPicker()
        assertEquals("expense", vm.state.value.picker!!.group)
        vm.pickerGroup("equity")
        vm.pickerSelectGroup()
        assertNull(vm.state.value.picker)
        assertEquals("کل سرمایه", vm.state.value.head!!.name)
        vm.openPicker()
        assertEquals("equity", vm.state.value.picker!!.group)
        assertTrue(vm.state.value.picker!!.groupSelected)
        vm.closePicker()
        vm.selectGroup("group:expense")
        vm.openSettings()
        st = vm.state.value
        assertTrue("بازسازی" in st.settings!!.projects)
        vm.setProject("بازسازی")
        vm.closeSettings()
        assertEquals(setOf("101", "105"), vm.state.value.rows.map { it.key.substringBefore('-') }.toSet())
        vm.openSettings()
        vm.toggleOpening()
        vm.toggleMeta()
        assertNull(vm.state.value.opening)
        assertTrue(vm.state.value.rows.all { it.chips.isEmpty() })
        vm.selectPeriod("custom")
        vm.export()
        vm.tapDocument(1)
        assertEquals(listOf(ReportsUnwiredAction.ADVANCED_REPORT, ReportsUnwiredAction.EXPORT, ReportsUnwiredAction.DOCUMENT_ROW), vm.unwired)
        assertEquals(0, setup.stored.writes)
    }
}

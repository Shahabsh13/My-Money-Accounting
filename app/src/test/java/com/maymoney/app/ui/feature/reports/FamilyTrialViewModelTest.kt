package com.maymoney.app.ui.feature.reports

import com.maymoney.app.reports.FamilyTrialTestData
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * بند 9-6 از راه [FamilyProjectViewModel] و [TrialBalanceViewModel] با متن‌های مرجع WebView (`family-trial-reference.json`):
 * زبانه‌ها، KPIها و جزئیات با قاعدهٔ تصمیم ۴ (B4/B9)؛ ترازنامه ۲/۴ ستونه، بازه‌ها (B37)، جست‌وجو و «بدون صفر»، پنجرهٔ سرفصل با ردیف
 * باز، ریز صورتحساب، کنش‌های ثبت‌شده و فقط-خواندنی بودن.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class FamilyTrialViewModelTest {
    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    private fun s(o: JsonObject, k: String) = o[k]!!.jsonPrimitive.content

    @Test
    fun familyTabsKpisAndDetailFollowTheReportRule() {
        val setup = FamilyTrialUiTestData.setup()
        val vm = setup.family
        var st = vm.state.value
        // 109 روی «پروژه‌ها» باز می‌شود.
        assertTrue(st.project)
        assertEquals("گزارش پروژه‌ها", st.title)
        val web = FamilyTrialTestData.family["project"]!!.jsonObject
        assertEquals(s(web, "title"), st.title)
        assertEquals(web["items"]!!.jsonArray.map { s(it.jsonObject, "name") }, st.items.map { it.name })
        assertEquals("پروژه‌ها و مراکز هزینه", st.listTitle)
        assertEquals("۲", st.listCount)
        assertEquals("۱", st.badgeCount)
        // تصمیم ۴ (B4/B9): هزینهٔ «بازسازی» ۴٬۰۰۱٬۰۰۰ (WebView ۵٬۵۰۱٬۰۰۰، چک لغوشده کامل).
        assertEquals(listOf("۶,۰۰۰,۰۰۰", "۴,۰۰۱,۰۰۰", "۱,۹۹۹,۰۰۰", "۳"), st.kpis.map { it.digits })
        assertNull(st.detail)
        vm.select("بازسازی")
        st = vm.state.value
        val detail = st.detail!!
        assertEquals("جزئیات «بازسازی»", detail.title)
        assertEquals("۳", detail.count)
        assertEquals(listOf("چهارشنبه، ۴ آذر ۱۴۰۵", "پنجشنبه، ۵ آذر ۱۴۰۵", "یکشنبه، ۸ آذر ۱۴۰۵"), detail.rows.map { it.date })
        assertEquals(listOf("مصالح", "پیش‌پرداخت", "چک لغوشده"), detail.rows.map { it.title })
        assertEquals(listOf("−" to "۴,۰۰۰,۰۰۰", "+" to "۶,۰۰۰,۰۰۰", "−" to "۱,۰۰۰"), detail.rows.map { it.sign to it.digits })
        // زبانه پاک می‌کند (`state.selected = ""`).
        vm.selectTab("family")
        st = vm.state.value
        assertFalse(st.project)
        assertNull(st.detail)
        assertEquals("گزارش اعضای خانواده", st.title)
        assertEquals(listOf("مشترک / کل خانواده", "سارا", "پدر"), st.items.map { it.name })
        // B4/B9: جمع هزینهٔ خانواده ۴٬۳۰۱٬۰۰۰ (WebView ۶٬۶۰۱٬۰۰۰) و خالص منفی با «‎−».
        assertEquals(listOf("۰", "۴,۳۰۱,۰۰۰", "\u200e−۴,۳۰۱,۰۰۰", "۴"), st.kpis.map { it.digits })
        assertTrue(st.kpis[2].negative)
        assertEquals(listOf("سارا", "پدر"), st.chart.map { it.name })
        assertEquals(7.5f, st.chart[1].totalShare, 0f)
        vm.select("سارا")
        assertEquals(listOf("−" to "۴,۰۰۰,۰۰۰", "−" to "۱,۰۰۰"), vm.state.value.detail!!.rows.map { it.sign to it.digits })
        vm.select("مشترک / کل خانواده")
        assertEquals("برای این مورد سندی ثبت نشده است.", vm.state.value.detail!!.emptyText)
        // فقط خواندن: نام‌ها خوانده و هیچ چیز نوشته نمی‌شود (WebView `familyMembers` را می‌نویسد، B1).
        assertTrue(setup.names.reads > 0)
        assertEquals(0, setup.stored.writes)
        assertTrue(setup.advanced.keysRead.none { it == "hesabno:currency" })
    }

    @Test
    fun familyFallsBackToTheLegacyKeyWithoutWriting() {
        val names = FamilyTrialUiTestData.Names(emptyList(), emptyList(), legacy = listOf("مادر"))
        val setup = FamilyTrialUiTestData.setup(names = names)
        setup.family.selectTab("family")
        assertEquals("مادر", setup.family.state.value.items.first().name)
        assertEquals(0, setup.stored.writes)
    }

    @Test
    fun trialColumnsPeriodsAndFilters() {
        val setup = FamilyTrialUiTestData.setup()
        val vm = setup.trial
        val web = com.maymoney.app.B154Comma.json(FamilyTrialTestData.trial).jsonObject // B154: مرجع WebView با «,»
        var st = vm.state.value
        assertFalse(st.fourColumns)
        assertEquals("تمام اسناد مالی", st.periodLabel)
        val two = web["periods"]!!.jsonObject["all|2"]!!.jsonObject
        assertEquals(two["rows"]!!.jsonArray.map { r -> r.jsonArray.map { it.jsonPrimitive.content } }, st.rows.map { listOf(it.name) + it.cells.map { c -> c.text } })
        assertEquals(two["foot"]!!.jsonArray.drop(1).map { it.jsonPrimitive.content }, st.footer.map { it.text })
        assertFalse(st.balanced)
        assertEquals("۱۳۷,۰۱۴,۰۰۰ ریال", st.differenceText)
        assertEquals("۲۷۵,۱۳۶,۰۰۰ ریال", st.totalText)
        vm.setFourColumns(true)
        st = vm.state.value
        val four = web["periods"]!!.jsonObject["all|4"]!!.jsonObject
        assertEquals(four["rows"]!!.jsonArray.map { r -> r.jsonArray.map { it.jsonPrimitive.content } }, st.rows.map { listOf(it.name) + it.cells.map { c -> c.text } })
        assertEquals(listOf(false, false, true, true), st.footer.map { it.strong })
        // B37: امروز ماندهٔ بدهی‌ها ۱۳۸٬۰۰۰٬۰۰۰ (WebView ۱۳۶٬۰۰۰٬۰۰۰) و گردش وام‌ها ۰.
        vm.openPeriodSheet()
        assertTrue(vm.state.value.periodSheet)
        assertEquals(listOf("تمام اسناد", "امروز", "این هفته", "این ماه", "سال ۱۴۰۵", "بازه دستی"), vm.state.value.chips.map { it.second })
        vm.selectPeriod("today")
        st = vm.state.value
        assertFalse(st.periodSheet)
        assertEquals("امروز (۱۴۰۵/۰۹/۱۹)", st.periodLabel)
        assertEquals(listOf("۰", "۰", "۰", "۱۳۸,۰۰۰,۰۰۰"), st.rows.first { it.name == "بدهی‌ها" }.cells.map { it.text })
        vm.selectPeriod("custom")
        assertEquals("today", vm.state.value.periodKind)
        assertEquals(listOf(ReportsUnwiredAction.ADVANCED_REPORT), vm.unwired)
        vm.selectPeriod("all")
        vm.setFourColumns(false)
        val f = web["filters"]!!.jsonObject
        vm.setSearch("ملت")
        assertEquals(f["search"]!!.jsonArray.map { r -> r.jsonArray.map { it.jsonPrimitive.content } }, vm.state.value.rows.map { listOf(it.name) + it.cells.map { c -> c.text } })
        vm.setSearch("")
        vm.toggleNoZero()
        assertEquals(f["noZero"]!!.jsonArray.map { r -> r.jsonArray.map { it.jsonPrimitive.content } }, vm.state.value.rows.map { listOf(it.name) + it.cells.map { c -> c.text } })
        vm.setSearch("هیچ")
        assertEquals("موردی یافت نشد.", vm.state.value.emptyText)
        vm.export()
        assertEquals(listOf(ReportsUnwiredAction.ADVANCED_REPORT, ReportsUnwiredAction.EXPORT), vm.unwired)
        assertEquals(0, setup.stored.writes)
        assertTrue(setup.advanced.keysRead.none { it == "hesabno:currency" })
    }

    @Test
    fun trialGroupModalExpandedRowAndStatement() {
        val setup = FamilyTrialUiTestData.setup()
        val vm = setup.trial
        vm.toggleNoZero()
        val expense = vm.state.value.rows.first { it.name == "هزینه‌ها" }
        assertTrue(expense.expandable)
        vm.openGroup(expense.id)
        var group = vm.state.value.group!!
        // «بدون صفر» از جدول اصلی به پنجره می‌آید (`_(m)`).
        assertTrue(group.noZero)
        vm.toggleGroupNoZero()
        group = vm.state.value.group!!
        assertEquals("ترازنامه هزینه‌ها", group.title)
        assertEquals("تمام اسناد مالی • ۷ سرفصل", group.subText)
        val modal = com.maymoney.app.B154Comma.json(FamilyTrialTestData.trial).jsonObject["modals"]!!.jsonObject["هزینه‌ها"]!!.jsonObject
        assertEquals(modal["rows"]!!.jsonArray.map { r -> r.jsonArray.map { it.jsonPrimitive.content }.drop(1) }, group.lines.map { it.cells.map { c -> c.text } })
        assertEquals(listOf("مجموع هزینه‌ها:", "بدهکار: ۵۸,۸۶۸,۰۰۰", "بستانکار: ۰"), listOf(group.footTitle) + group.footParts)
        val food = group.lines.first { it.name == "خوراک" }
        assertEquals("۱", food.count)
        assertNull(food.code)
        vm.toggleRow(food.id)
        group = vm.state.value.group!!
        assertEquals(listOf("row", "child", "end", "row"), group.lines.take(4).map { it.kind })
        assertEquals("نان و لبنیات", group.lines[1].name)
        assertNull("099: کد حساب نشان داده نمی‌شود", group.lines[1].code)
        assertEquals("پایان زیرحساب‌های خوراک", group.lines[2].name)
        vm.toggleRow(food.id)
        assertEquals("row", vm.state.value.group!!.lines[1].kind)
        // جست‌وجوی زیرحساب ردیف را خودکار باز می‌کند.
        vm.setGroupSearch("نان")
        assertEquals(listOf("row", "child", "end"), vm.state.value.group!!.lines.map { it.kind })
        vm.closeGroup()
        assertNull(vm.state.value.group)
        // بدهی‌ها: ردیف وام کد ۲۰۰۳ را دیگر نشان نمی‌دهد (B197؛ WebView «(۲۰۰۳)»).
        vm.openGroup(vm.state.value.rows.first { it.name == "بدهی‌ها" }.id)
        assertNull(vm.state.value.group!!.lines.first { it.name == "وام مسکن" }.code)
        vm.closeGroup()
        // ریز صورتحساب «ملت».
        val mellat = AdvancedIds.account("ملت")
        vm.openStatement(mellat)
        val statement = vm.state.value.statement!!
        assertEquals("ریز صورتحساب ملت", statement.title)
        assertEquals("تمام اسناد مالی • ۳۱ سند مالی", statement.subText)
        val reversal = statement.rows.first { it.kind == "reversal" }
        assertEquals("(عطف به سند #۱۴)", reversal.reversalOfText)
        assertEquals("شنبه، ۷ آذر ۱۴۰۵", reversal.date)
        vm.tapDocument(reversal.position)
        assertEquals(listOf(ReportsUnwiredAction.DOCUMENT_ROW), vm.unwired)
        vm.closeStatement()
        assertNull(vm.state.value.statement)
        assertEquals(0, setup.stored.writes)
    }

    /** قاعدهٔ ثابت مالک: سند ۱۰۹ (`amount: "abc"`، صندوق ← خوراک) ⚠ را فقط پیش از ماندهٔ «هزینه‌ها»/«صندوق‌ها» و «خوراک» می‌گذارد؛ جمع‌ها بی‌تغییر. */
    @Test
    fun trialInvalidAmountMarksTheBalanceCell() {
        val clean = FamilyTrialUiTestData.setup().trial.state.value
        val setup = FamilyTrialUiTestData.setup(transactions = com.maymoney.app.reports.AdvancedReportsTestData.transactionsWithInvalid)
        val vm = setup.trial
        val rows = vm.state.value.rows
        val expense = rows.first { it.name == "هزینه‌ها" }
        assertTrue(expense.invalidAmount)
        assertEquals(listOf(true, false), expense.cells.map { it.invalid })
        assertEquals(listOf("هزینه‌ها", "صندوق‌ها"), rows.filter { l -> l.cells.any { it.invalid } }.map { it.name })
        assertTrue(clean.rows.none { l -> l.cells.any { it.invalid } })
        assertEquals(clean.footer.map { it.text }, vm.state.value.footer.map { it.text })
        vm.openGroup(expense.id)
        val food = vm.state.value.group!!.lines.first { it.name == "خوراک" }
        assertTrue(food.cells.any { it.invalid && it.strong })
        assertTrue(vm.state.value.group!!.lines.filter { it.kind == "row" && it.name != "خوراک" }.none { l -> l.cells.any { it.invalid } })
        assertEquals(0, setup.stored.writes)
    }

    private object AdvancedIds {
        fun account(name: String): String = com.maymoney.app.reports.AdvancedReportsTestData.accounts.first { it.name == name }.id!!.text
    }
}

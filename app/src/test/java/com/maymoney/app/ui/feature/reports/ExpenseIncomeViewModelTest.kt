package com.maymoney.app.ui.feature.reports

import com.maymoney.app.reports.AdvancedReportsTestData
import com.maymoney.app.reports.ExpenseIncomeTestData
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * «گزارش هزینه و درآمد» (بند 9-4) از راه [ExpenseIncomeViewModel] با متن‌های مرجع WebView (`expense-income-reference.json`):
 * سربرگ و ماه، کارت‌ها، ستون‌ها و حباب، روزها و ردیف‌ها، دسته‌ها و تفصیلی‌ها، منابع مالی، برگهٔ ماه، جابه‌جایی ماه (B24)، صندوق‌ها
 * (B23)، بازگشت به بانک‌ها (B28)، شمار تفصیلی‌ها (B27)، مبلغ نامعتبر (تصمیم ۷) و فقط-خواندنی بودن.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ExpenseIncomeViewModelTest {
    @Before fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After fun tearDown() = Dispatchers.resetMain()

    // B154 (تفاوت عمدی): متن مرجع WebView با «,» به‌جای «،»/«٬» میان ارقام (B154Comma)؛ بقیهٔ متن عیناً برابر.
    private val fixture by lazy { com.maymoney.app.B154Comma.json(ExpenseIncomeTestData.fixture).jsonObject }
    private fun web(key: String) = fixture["months"]!!.jsonObject[key]!!.jsonObject
    private fun list(o: kotlinx.serialization.json.JsonObject, key: String) = o[key]!!.jsonArray.map { it.jsonObject }
    private fun s(o: kotlinx.serialization.json.JsonObject, key: String) = o[key]!!.jsonPrimitive.content

    @Test
    fun statsMatchTheReferenceTexts() {
        val setup = ExpenseIncomeUiTestData.viewModel()
        val st = setup.viewModel.state.value
        val ref = web("1405/09")
        assertEquals(s(ref["head"]!!.jsonObject, "month"), st.monthText)
        assertEquals(s(ref["head"]!!.jsonObject, "days"), st.daysText)
        val stats = ref["stats"]!!.jsonObject
        assertEquals(list(stats, "kpis").map { s(it, "label") }, st.kpis.map { it.label })
        assertEquals(list(stats, "kpis").map { s(it, "value") }, st.kpis.map { it.value })
        assertEquals(list(stats, "kpis").map { s(it, "caption") }, st.kpis.map { it.caption })
        assertEquals(list(stats, "kpis").map { s(it, "tone") }, st.kpis.map { it.valueTone })
        assertEquals(list(stats, "chart").map { s(it, "label") }, st.columns.map { it.label })
        assertEquals(s(stats, "dayCount"), st.dayCountText)
        val days = list(stats, "days")
        assertEquals(days.map { s(it, "date") }, st.days.map { it.dateText })
        assertEquals(days.map { s(it, "count") }, st.days.map { it.countText })
        assertEquals(days.map { s(it, "sum") }, st.days.map { it.sumText })
        assertEquals(days.map { s(it, "sumTone") }, st.days.map { it.sumTone })
        val webRows = days.flatMap { list(it, "rows") }
        val rows = st.days.flatMap { it.rows }
        assertEquals(webRows.map { s(it, "title") }, rows.map { it.title })
        assertEquals(webRows.map { s(it, "line") }, rows.map { it.line })
        // B30 (تصمیم مالک ۲۰۲۶-۱۲-۱۸): فقط قلم بانک سند درآمد مرکب («ملت»: 💸 rose ⇒ 💰 emerald) و انتقال «قرض به رضا»
        // (emerald ⇒ neutral، آیکن انتقال) با WebView فرق دارند.
        val iconDiff = webRows.indices.filter { s(webRows[it], "icon") != rows[it].icon }
        assertEquals(listOf(Triple("ملت", "💸", "💰")), iconDiff.map { Triple(rows[it].title, s(webRows[it], "icon"), rows[it].icon) })
        val toneDiff = webRows.indices.filter { s(webRows[it], "tone") != rows[it].tone }
        assertEquals(listOf(Triple("قرض به رضا", "emerald", "neutral"), Triple("ملت", "rose", "emerald")),
            toneDiff.map { Triple(rows[it].title, s(webRows[it], "tone"), rows[it].tone) })
        assertEquals(listOf("قرض به رضا"), rows.filter { it.transfer }.map { it.title })
        assertEquals(webRows.map { s(it, "kind") }, rows.map { it.kind })
        // B26: دو چک لغوشدهٔ بی‌کارمزد؛ B30: «ملت» +۵٬۰۰۰٬۰۰۰ و انتقال بی علامت.
        val diff = webRows.indices.filter { s(webRows[it], "amount") != rows[it].amountText }
        assertEquals(
            listOf("قرض به رضا" to "۳,۰۰۰,۰۰۰ ریال", "ملت" to "+۵,۰۰۰,۰۰۰ ریال", "چک مسترد" to "-۰ ریال", "سند 18" to "-۰ ریال"),
            diff.map { rows[it].title to rows[it].amountText },
        )
        assertEquals(listOf("+۳,۰۰۰,۰۰۰ ریال", "-۵,۰۰۰,۰۰۰ ریال"), diff.take(2).map { s(webRows[it], "amount") })
        assertEquals(0, setup.stored.writes)
    }

    @Test
    fun bubbleMonthNavigationAndSheet() {
        val vm = ExpenseIncomeUiTestData.viewModel().viewModel
        vm.toggleBar(1, false)
        val bubble = vm.state.value.bubble!!
        val ref = fixture["bubble"]!!.jsonObject["1:1"]!!.jsonObject["lines"]!!.jsonArray.map { it.jsonPrimitive.content }
        assertEquals("آذر ۱۴۰۵ (ماه انتخابی)", bubble.title)
        assertEquals(ref[1], "درآمد: ${bubble.incomeText}")
        assertEquals(ref[2], "هزینه: ${bubble.expenseText}")
        assertEquals(ref[3], "تراز: ${bubble.netText}")
        assertFalse(bubble.income)
        assertTrue(vm.state.value.columns[1].selectedExpense)
        vm.toggleBar(1, false)
        assertNull(vm.state.value.bubble)
        // B24: پس از «ماه قبل» متوسط روزانه از آبان (WebView همان آذر).
        vm.previousMonth()
        var st = vm.state.value
        assertEquals("آبان ۱۴۰۵", st.monthText)
        assertEquals(listOf("۲۸,۷۴۸,۰۰۰ ریال", "۱۶,۲۵۲,۰۰۰ ریال", "۴۵,۰۰۰,۰۰۰ ریال"), st.kpis.map { it.value })
        assertEquals(listOf("مازاد دوره", "روزانه: ۵۴۱,۷۳۳ ریال", "روزانه: ۱,۵۰۰,۰۰۰ ریال"), st.kpis.map { it.caption })
        assertEquals(list(web("1405/08")["stats"]!!.jsonObject, "days").map { s(it, "date") }, st.days.map { it.dateText })
        vm.currentMonth()
        assertEquals("آذر ۱۴۰۵", vm.state.value.monthText)
        vm.nextMonth()
        assertEquals("دی ۱۴۰۵", vm.state.value.monthText)
        vm.openMonthSheet()
        val sheet = vm.state.value.monthSheet!!
        val ref2 = fixture["bubble"]!!.jsonObject["sheet"]!!.jsonObject
        assertEquals("سال ۱۴۰۵", sheet.yearText)
        assertEquals(ref2["months"]!!.jsonArray.map { it.jsonObject["text"]!!.jsonPrimitive.content }, sheet.months.map { it.first })
        assertEquals(listOf("دی"), sheet.months.filter { it.second }.map { it.first })
        vm.sheetYear(1)
        assertEquals("دی ۱۴۰۶", vm.state.value.monthText)
        assertNotNull(vm.state.value.monthSheet)
        vm.selectMonth(12)
        st = vm.state.value
        assertNull(st.monthSheet)
        assertEquals("اسفند ۱۴۰۶", st.monthText)
        assertEquals("۲۹ روز", st.daysText)
        assertEquals("هیچ تراکنشی در این ماه ثبت نشده است.", st.daysEmptyText)
        vm.toggleDay("x")
        vm.currentMonth()
        val date = vm.state.value.days.first().date
        vm.toggleDay(date)
        assertFalse(vm.state.value.days.first().expanded)
        vm.toggleDay(date)
        assertTrue(vm.state.value.days.first().expanded)
        vm.tapDocument(vm.state.value.days.first().rows.first().position)
        assertEquals(listOf(ReportsUnwiredAction.DOCUMENT_ROW), vm.unwired)
    }

    @Test
    fun categoriesAndDrill() {
        val vm = ExpenseIncomeUiTestData.viewModel().viewModel
        vm.selectTab("categories")
        var st = vm.state.value
        val ref = web("1405/09")["expense"]!!.jsonObject
        assertEquals(list(ref, "chips").map { s(it, "text") }, listOf(st.expenseChip, st.incomeChip))
        assertEquals(s(ref, "donutTitle"), st.donutTitle)
        // B29: ردیف منفی «فروش» (رسید برگشت ۱۰۸) هم فهرست می‌شود: ۹ سرفصل (WebView ۸).
        assertEquals("۹ سرفصل", st.donutCount)
        assertEquals("کل ماه", st.donutCenter)
        assertEquals(s(ref, "listTitle"), st.listTitle)
        // B25: «حمل و نقل» (برگشت‌خورده) نیست، «کارمزد بانکی» هست؛ درصدهای برابر مثل WebView.
        assertEquals(listOf("اجاره خانه", "لوازم التحریر", "پزشکی و دارو", "خوراک", "کتاب و کلاس زبان", "قبض برق", "سایر هزینه‌ها", "کارمزد بانکی", "فروش"), st.categories.map { it.name })
        assertEquals("-۱۰۰,۰۰۰ ریال" to 0f, st.categories.last().let { it.amountText to it.width })
        assertEquals(8, st.slices.size)
        assertEquals("(۱۰/۸٪)", st.categories[2].percentText)
        assertEquals(s(list(ref, "list")[2], "percent"), st.categories[2].percentText)
        assertEquals("🍔", st.categories[3].picture)
        assertEquals(5, st.legend.size)
        assertEquals(ref["labels"]!!.jsonArray.size, st.slices.count { it.label != null })
        assertEquals(1f, st.slices.sumOf { it.sweep.toDouble() }.toFloat(), 1e-4f)
        vm.drill("خوراک")
        st = vm.state.value
        assertEquals("خوراک", st.drillName)
        assertEquals("سهم تفصیلی‌های خوراک", st.donutTitle)
        // B27: شمار تازه (WebView «تفصیلی ۵»)؛ B31: سهم‌های مستقیم «مستقیم (خوراک)» (۳ سند).
        assertEquals("تفصیلی ۲", st.donutCount) // 099، مثل WebView
        assertEquals("سرفصل", st.donutCenter)
        assertEquals("ریز اقلام تفصیلی سرفصل خوراک", st.listTitle)
        assertEquals(listOf("مستقیم (خوراک)", "نان و لبنیات"), st.categories.map { it.name })
        assertEquals(listOf("(۳ سند)", "(۱ سند)"), st.categories.map { it.countText })
        assertNull(st.categories[0].picture)
        assertEquals("🍔", st.legend[0].picture)
        vm.backToAll()
        // B29: «برگشت وجه» −۲۰۰٬۰۰۰ ردیف منفی «لوازم التحریر»؛ درصدها از جمع خالص ۴٬۶۰۰٬۰۰۰ (جمع ۱۰۰٪)، دونات فقط سهم مثبت.
        vm.drill("لوازم التحریر")
        st = vm.state.value
        assertEquals(listOf("مستقیم (لوازم التحریر)" to "۴,۸۰۰,۰۰۰ ریال", "برگشت وجه" to "-۲۰۰,۰۰۰ ریال"), st.categories.map { it.name to it.amountText })
        assertEquals(listOf("(۱۰۴/۳٪)", "(-۴/۳٪)"), st.categories.map { it.percentText })
        assertEquals(listOf(100f, 0f), st.categories.map { it.width })
        assertEquals(1, st.legend.size)
        assertEquals(1, st.slices.size)
        vm.backToAll()
        vm.drill("خوراک")
        vm.drill("سند 11")
        assertEquals("خوراک", vm.state.value.drillName)
        vm.backToAll()
        assertEquals("۹ سرفصل", vm.state.value.donutCount)
        vm.selectSide(false)
        st = vm.state.value
        assertFalse(st.expenseSide)
        assertEquals(listOf("حقوق", "فروش", "سود سپرده"), st.categories.map { it.name })
        assertEquals("۳ سرفصل", st.donutCount)
    }

    @Test
    fun sourcesBanksCashAndBackToBanks() {
        val vm = ExpenseIncomeUiTestData.viewModel().viewModel
        vm.selectTab("sources")
        var st = vm.state.value
        val banks = web("1405/09")["banks"]!!.jsonObject
        assertEquals(list(banks, "chips").map { s(it, "text") }, listOf(st.banksChip, st.cashChip))
        assertEquals(list(banks, "summary").map { s(it, "value") }, st.summary.map { it.value })
        assertEquals(list(banks, "summary").map { s(it, "caption") }, st.summary.map { it.caption })
        assertEquals(list(banks, "cards").map { s(it, "heading") }, st.sources.map { it.heading })
        assertEquals(list(banks, "cards").map { s(it, "balance") }, st.sources.map { it.balanceText })
        assertEquals(list(banks, "cards").map { s(it, "inflow") }, st.sources.map { "ورودی: ${it.inflowText}" })
        assertEquals(list(banks, "cards").map { s(it, "outflow") }, st.sources.map { "خروجی: ${it.outflowText}" })
        assertTrue(st.sources.all { it.logo != null })
        vm.selectSources(false)
        st = vm.state.value
        // B23: WebView «۳۳،۳۲۵،۰۰۰ ریال / -۳۸،۱۷۵،۰۰۰ / +۷۱،۵۰۰،۰۰۰» (اعداد بانک‌ها)؛ Native صندوق‌ها.
        assertEquals(listOf("-۲,۱۸۰,۰۰۰ ریال", "-۲,۱۸۰,۰۰۰ ریال", "+۰ ریال"), st.summary.map { it.value })
        assertEquals(listOf("rose", "rose", "emerald"), st.summary.map { it.valueTone })
        val cash = web("1405/09")["cash"]!!.jsonObject
        assertEquals(list(cash, "cards").map { s(it, "balance") }, st.sources.map { it.balanceText })
        assertTrue(st.sources.single().cash)
        // B28: بازگشت به بانک‌ها (WebView کل برنامه را از کار می‌اندازد).
        vm.selectSources(true)
        assertEquals(2, vm.state.value.sources.size)
    }

    @Test
    fun invalidAmountIsFlagged() {
        val vm = ExpenseIncomeUiTestData.viewModel(items = AdvancedReportsTestData.transactionsWithInvalid).viewModel
        val st = vm.state.value
        assertEquals(listOf("۳۳,۶۴۵,۰۰۰ ریال", "۲۵,۸۲۵,۰۰۰ ریال", "۵۹,۴۷۰,۰۰۰ ریال"), st.kpis.map { it.value })
        assertTrue(st.kpis[1].invalidAmount)
        val row = st.days.flatMap { it.rows }.single { it.title == "مبلغ خراب" }
        assertTrue(row.invalidAmount)
        assertEquals("-۰ ریال", row.amountText)
    }
}

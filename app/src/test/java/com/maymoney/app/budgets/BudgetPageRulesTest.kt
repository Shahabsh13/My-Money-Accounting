package com.maymoney.app.budgets

import com.maymoney.app.core.format.Numbers
import com.maymoney.app.data.mapper.AccountJsonMapper
import com.maymoney.app.data.mapper.BudgetJsonMapper
import com.maymoney.app.data.mapper.BudgetPageMapper
import com.maymoney.app.data.mapper.LedgerDocumentMapper
import com.maymoney.app.data.mapper.TransactionJsonMapper
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.BudgetPageSource
import com.maymoney.app.domain.model.BudgetRecord
import com.maymoney.app.domain.model.BudgetStatusLevel
import com.maymoney.app.domain.model.LedgerDocument
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.repository.AccountRepository
import com.maymoney.app.domain.repository.BudgetPageRepository
import com.maymoney.app.domain.usecase.budgets.BudgetPageRules
import com.maymoney.app.domain.usecase.budgets.GetBudgetPageUseCase
import com.maymoney.app.domain.usecase.ledger.LedgerAccountsSource
import com.maymoney.app.domain.usecase.reports.ReportCalendar
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * قواعد صفحهٔ «بودجه‌بندی هوشمند» (۵k-1) در برابر مرجع WebView (`budgets/budgets-reference.json`: `Mq` + 212/203 در
 * Chromium ۳۹۳×۸۷۳، امروز ۱۴۰۵/۰۹/۲۰): ۳۳ سند گزارش‌های ۵h (کارمزد، برگشتی، رسید برگشت وجه، چک bounced/returned،
 * سند مرکب) و ۸ بودجه (کل هزینه‌ها، والد با فرزند، سقف رد شده، سالانه، دستهٔ جزئی «قبض» با `includes`، دورهٔ عددی و
 * ماه دیگر که دیده نمی‌شوند)؛ نمای خالی با تومان.
 */
class BudgetPageRulesTest {
    private val fixture: JsonObject = LegacyJson.parseToJsonElement(
        javaClass.getResourceAsStream("/budgets/budgets-reference.json")!!.bufferedReader(Charsets.UTF_8).readText(),
    ).jsonObject
    private val today = fixture["today"]!!.jsonPrimitive.content
    private val documents: List<LedgerDocument> = fixture["transactions"]!!.jsonArray
        .mapIndexed { i, o -> LedgerDocumentMapper.fromTransaction(TransactionJsonMapper.fromJson(o.jsonObject, i)) }
    private val accounts: List<Account> = fixture["accounts"]!!.jsonArray.mapIndexed { i, o -> AccountJsonMapper.fromJson(o.jsonObject, i) }

    private fun budgets(view: String): List<BudgetRecord> = fixture[view]!!.jsonObject["budgets"]!!.jsonArray
        .mapIndexed { i, o -> BudgetPageMapper.record(BudgetJsonMapper.fromJson(o.jsonObject, i)) }
    private fun currency(view: String) = fixture[view]!!.jsonObject["currency"]!!.jsonPrimitive.content
    private fun ref(view: String): JsonObject = fixture[view]!!.jsonObject["view"]!!.jsonObject
    private fun JsonObject.s(key: String) = this[key]!!.jsonPrimitive.content
    private fun JsonObject.list(key: String) = this[key]!!.jsonArray.map { it.jsonPrimitive.content }
    private fun pct(p: Long) = ReportCalendar.fa(p) + "٪"
    private fun color(level: BudgetStatusLevel) = when (level) {
        BudgetStatusLevel.SAFE -> "emerald"
        BudgetStatusLevel.MANAGE -> "amber"
        BudgetStatusLevel.NEAR_LIMIT -> "rose"
        BudgetStatusLevel.OVER -> "red"
    }

    private fun checkView(view: String) {
        val money = { v: Long -> Numbers.webViewFormatMoney(v.toDouble(), currency(view), null) }
        // مرجع WebView به‌عنوان سند: تصمیم‌های ۲، ۸ و ۹ صاحب پروژه این‌جا اعمال نمی‌شوند (ownerDecisions = false)؛ اصلاح‌های
        // ۱ و ۲ Native (دورهٔ عددی، اسفند کبیسه) همیشه برقرارند. رفتار Native در ownerDecisions8And9* قفل است.
        val page = BudgetPageRules.view(BudgetPageSource(budgets(view), documents, accounts, today), ownerDecisions = false)
        val r = ref(view)
        assertEquals("دوره فعال:" + page.monthName + " " + ReportCalendar.fa(page.year), r.s("period"))
        val hero = r["hero"]!!.jsonObject
        val o = page.overview
        assertEquals("سقف ماهانه: " + money(o.limit), hero.s("cap"))
        assertEquals(o.level.label + " (" + pct(o.percent) + ")", hero.s("chip"))
        assertTrue(hero.s("chipCls").contains("bg-${color(o.level)}-500/"))
        val spent = hero["spent"]!!.jsonArray.map { row -> row.jsonArray.map { it.jsonPrimitive.content } }
        assertEquals(money(o.spent), spent[0][1])
        assertEquals(money(o.remaining), spent[1][1])
        assertEquals("${minOf(100L, o.percent)}%", hero.s("bar"))
        assertTrue(hero.s("barCls").endsWith("bg-${color(o.level)}-500"))
        assertEquals(listOf(money(0), pct(o.percent) + " خرج شده", money(o.limit)), hero.list("scale"))
        assertEquals(
            listOf("سقف هزینه روزانه برای " + ReportCalendar.fa(o.daysLeft) + " روز باقیمانده:", money(o.dailyAllowance) + " / روز"),
            hero.list("daily"),
        )
        // اصلاح ۱ (Native): بودجه با سال/ماه عددی که WebView هرگز نشان نمی‌دهد این‌جا دیده می‌شود؛ مرجع فقط بقیه را دارد.
        val numericIds = numericPeriodIds(view)
        val webCards = page.cards.filter { it.id !in numericIds }
        assertEquals(ReportCalendar.fa(webCards.size) + " مورد", r.s("listCount"))
        val cards = r["cards"]!!.jsonArray.map { it.jsonObject }
        assertEquals(cards.size, webCards.size)
        for ((c, rc) in webCards.zip(cards)) {
            assertEquals(c.title, rc.s("title"))
            val chips = rc["chips"]!!.jsonArray.map { it.jsonObject.s("t") }
            assertEquals(pct(c.percent), chips[0])
            assertEquals(c.rollover, chips.size == 2)
            assertTrue(rc["chips"]!!.jsonArray[0].jsonObject.s("cls").contains("bg-${color(c.level)}-500/"))
            assertEquals("سرفصل: " + c.categoryLabel, rc.s("category"))
            assertEquals("سقف: " + money(c.limit), rc.s("limit"))
            assertEquals("مانده: " + money(c.remaining), rc.s("remaining"))
            assertEquals("text-${color(c.level)}-400", rc.s("remainingCls"))
            assertEquals("${minOf(100L, c.percent)}%", rc.s("bar"))
            assertTrue(rc.s("barCls").endsWith("bg-${color(c.level)}-500"))
            assertEquals(listOf("مصرف شده: " + money(c.spent), "سقف: " + money(c.limit)), rc.list("usage"))
        }
        if (page.cards.isEmpty()) {
            assertEquals(
                listOf("هیچ بودجه‌ای برای این ماه تعریف نشده است", "با ایجاد بودجه برای سوپرمارکت، رستوران، بنزین و پوشاک هزینه‌های خود را کنترل کنید.", "تعریف سرفصل بودجه"),
                r.list("empty"),
            )
        }
    }

    /** شناسهٔ بودجه‌هایی که `periodYear` یا `periodMonth` آن‌ها در JSON عدد است (WebView آن‌ها را نمی‌بیند). */
    private fun numericPeriodIds(view: String): Set<LegacyId?> = fixture[view]!!.jsonObject["budgets"]!!.jsonArray
        .mapIndexed { i, o -> i to o.jsonObject }
        .filter { (_, o) -> listOf("periodYear", "periodMonth").any { k -> (o[k] as? JsonPrimitive)?.isString == false } }
        .map { (i, _) -> budgets(view)[i].id }
        .toSet()

    @Test fun budgetViewMatchesWebViewReference() = checkView("budget")

    @Test fun emptyViewMatchesWebViewReference() = checkView("budget-empty")

    @Test fun referenceExercisesEveryLevelAndQuirk() {
        val page = BudgetPageRules.view(BudgetPageSource(budgets("budget"), documents, accounts, today))
        assertEquals(setOf(BudgetStatusLevel.SAFE, BudgetStatusLevel.MANAGE, BudgetStatusLevel.NEAR_LIMIT, BudgetStatusLevel.OVER),
            page.cards.map { it.level }.toSet())
        // WebView همان شش کارت اول را دارد؛ هفتمی بودجهٔ دورهٔ عددی است (اصلاح ۱ Native).
        assertEquals(listOf("سقف کل هزینه‌های ماهانه", "خوراک و سوپرمارکت", "اجاره", "رفت و آمد", "درمان سالانه", "قبوض", "عددی (نمایش داده نمی‌شود)"), page.cards.map { it.title })
        assertEquals(30_000_000L, page.overview.limit)
        assertEquals(11, page.overview.daysLeft)
        assertNull(page.cards[0].expenseCategory)
        assertEquals("خوراک", page.cards[1].expenseCategory)
    }

    /**
     * مرجع WebView (مستند): بودجهٔ ۵۰۷ با `periodYear: 1405, periodMonth: 9` عددی در `Mq` دیده نمی‌شود (۶ کارت). اصلاح ۱
     * Native: سال/ماه عددی خوانده و عددی مقایسه می‌شود، پس همان بودجه کارت هفتم است.
     */
    @Test fun stringPeriodIsReadFromExtraJsonAndFix1NumericPeriodIsVisible() {
        val all = budgets("budget")
        val numeric = all.single { it.id == LegacyId("507", true) }
        assertEquals(setOf(numeric.id), numericPeriodIds("budget"))
        assertEquals("1405", numeric.periodYear)
        assertEquals("9", numeric.periodMonth)
        val first = all.first()
        assertEquals("1405", first.periodYear)
        assertEquals("09", first.periodMonth)
        assertTrue(first.rollover.not())
        assertTrue(all[1].rollover)
        assertEquals("۶ مورد", ref("budget").s("listCount")) // WebView
        assertFalse(ref("budget")["cards"]!!.jsonArray.any { it.jsonObject.s("title") == numeric.title })
        val visible = BudgetPageRules.visible(all, BudgetPageRules.period(today))
        assertTrue(visible.contains(numeric))
        assertEquals(7, visible.size)
        val page = BudgetPageRules.view(BudgetPageSource(all, documents, accounts, today))
        val card = page.cards.last()
        assertEquals("عددی (نمایش داده نمی‌شود)", card.title)
        assertEquals(page.cards[1].spent, card.spent) // همان دستهٔ «خوراک»
        assertEquals(BudgetStatusLevel.OVER, card.level)
        // ماه دیگر (۵۰۸) همچنان دیده نمی‌شود؛ ماه رشته‌ای بی‌صفر «9» هم ماه «09» است؛ متن غیرعددی فقط برابری رشته‌ای.
        assertFalse(visible.any { it.id == LegacyId("508", true) })
        assertTrue(BudgetPageRules.samePart("9", "09"))
        assertTrue(BudgetPageRules.samePart("۱۴۰۵", "1405"))
        assertFalse(BudgetPageRules.samePart("08", "09"))
        assertFalse(BudgetPageRules.samePart(null, "09"))
        assertFalse(BudgetPageRules.samePart("abc", "09"))
    }

    /** مرجع WebView (مستند): اسفند همیشه ۲۹ روز. اصلاح ۲ Native: اسفند سال کبیسه ۳۰ روز. */
    @Test fun fix2LeapEsfandHasThirtyDays() {
        assertEquals(29, BudgetPageRules.monthLength(12)) // WebView
        assertEquals(30, BudgetPageRules.monthLength(1403, 12)) // ۱۴۰۳ کبیسه
        assertEquals(29, BudgetPageRules.monthLength(1404, 12))
        assertEquals(31, BudgetPageRules.monthLength(1403, 1))
        assertEquals(30, BudgetPageRules.monthLength(1405, 9))
        assertEquals(29, BudgetPageRules.monthLength(null, 12))
        val budget = BudgetRecord(0, LegacyId("1", true), "کل", BudgetPageRules.ALL_EXPENSES, "monthly", "1403", "12", 3_000_000L, false)
        val view = BudgetPageRules.view(BudgetPageSource(listOf(budget), emptyList(), accounts, "1403/12/29"))
        assertEquals(2, view.overview.daysLeft) // WebView: ۱
        assertEquals(1_500_000L, view.overview.dailyAllowance)
    }

    @Test fun categoryMatchingFollowsMq() {
        val d = BudgetPageRules.descendantsByNameLower(accounts)
        // WebView `Mq` (سند): برابر، فرزند، والد یا `includes`.
        assertTrue(BudgetPageRules.webViewCategoryMatches("نان و لبنیات", "خوراک", d))
        assertTrue(BudgetPageRules.webViewCategoryMatches("خوراک", "نان و لبنیات", d))
        assertTrue(BudgetPageRules.webViewCategoryMatches("قبض برق", "قبض", d))
        assertFalse(BudgetPageRules.webViewCategoryMatches("حمل و نقل", "خوراک", d))
        assertFalse(BudgetPageRules.webViewCategoryMatches(null, "خوراک", d))
        assertTrue(BudgetPageRules.webViewCategoryMatches(null, BudgetPageRules.ALL_EXPENSES, d))
        // Native (تصمیم ۸): فقط نام برابر و زیرحساب‌ها.
        assertTrue(BudgetPageRules.categoryMatches("خوراک", "خوراک", d))
        assertTrue(BudgetPageRules.categoryMatches("نان و لبنیات", "خوراک", d))
        assertFalse(BudgetPageRules.categoryMatches("خوراک", "نان و لبنیات", d))
        assertFalse(BudgetPageRules.categoryMatches("قبض برق", "قبض", d))
        assertFalse(BudgetPageRules.categoryMatches("حمل و نقل", "خوراک", d))
        assertFalse(BudgetPageRules.categoryMatches(null, "خوراک", d))
        assertFalse(BudgetPageRules.categoryMatches("", "", d))
        assertTrue(BudgetPageRules.categoryMatches(null, BudgetPageRules.ALL_EXPENSES, d))
        assertEquals(31, BudgetPageRules.monthLength(6))
        assertEquals(30, BudgetPageRules.monthLength(11))
        assertEquals(29, BudgetPageRules.monthLength(12))
    }


    /** فقط `refundSourceCategory` (همان `LedgerSql.REFUND_SOURCE_CATEGORY`). */
    private class RefundLedger(private val items: List<com.maymoney.app.domain.model.Transaction>) : com.maymoney.app.domain.repository.LedgerRepository {
        val asked = mutableListOf<String>()
        override suspend fun balanceAggregates(): com.maymoney.app.domain.model.LedgerBalanceAggregates = error("not used")
        override suspend fun splitAggregates(fromDate: String?, toDate: String?): com.maymoney.app.domain.model.LedgerSplitAggregates = error("not used")
        override suspend fun referencedNames(): List<String> = error("not used")
        override suspend fun documentsReferencing(
            rawNames: Collection<String>,
            includeCheckDocuments: Boolean,
            includePositiveFeeDocuments: Boolean,
        ): List<LedgerDocument> = error("not used")
        override suspend fun refundSourceCategory(documentNumber: String): String? {
            asked += documentNumber
            return items.firstOrNull { it.isReversal != true && it.type == "expense" && (it.documentNumber?.text ?: it.id?.text) == documentNumber }?.category
        }
    }

    private val rawTransactions = fixture["transactions"]!!.jsonArray.mapIndexed { i, o -> TransactionJsonMapper.fromJson(o.jsonObject, i) }

    /**
     * تصمیم صاحب پروژه (۱۴۰۵/۰۹/۲۰، سؤال ۸): بودجهٔ «قبض» دیگر سند «قبض برق» را با `includes` نمی‌شمارد (WebView: ۱۰٬۰۰۰
     * کارمزد چک `returned`)؛ بقیهٔ کارت‌ها و کارت کل (که بودجهٔ «کل هزینه‌ها» دارد) همان مرجع‌اند.
     */
    @Test fun ownerDecisions8CategoryMatchIsExactPlusSubAccounts() {
        val source = BudgetPageSource(budgets("budget"), documents, accounts, today)
        val webView = BudgetPageRules.view(source, ownerDecisions = false)
        val native = BudgetPageRules.view(source)
        assertEquals(webView.overview, native.overview)
        assertEquals(webView.cards.size, native.cards.size)
        for ((w, n) in webView.cards.zip(native.cards)) {
            if (w.title == "قبوض") {
                assertEquals(10_000L, w.spent)
                assertEquals(0L, n.spent)
                assertEquals(0L, n.percent)
                assertEquals(500_000L, n.remaining)
                assertEquals(BudgetStatusLevel.SAFE, n.level)
            } else if (w.title == "سقف کل هزینه‌های ماهانه") {
                // B59 (تصمیم مالک 2026-12-22، تفاوت عمدی): ۷۲٪ زیر آستانهٔ ذخیره‌شدهٔ ۸۰ ⇒ سبز؛ WebView با مرز ثابت ۷۰ کهربایی.
                assertEquals(72L, w.percent)
                assertEquals(BudgetStatusLevel.MANAGE, w.level)
                assertEquals(BudgetStatusLevel.SAFE, n.level)
                assertEquals(w.copy(level = n.level), n)
            } else {
                assertEquals(w, n)
            }
        }
    }

    /**
     * تصمیم صاحب پروژه (۱۴۰۵/۰۹/۲۰، سؤال ۹): بدون بودجهٔ «کل هزینه‌ها» سقف ماه جمع سقف سرفصل‌هاست (۲۰٬۹۰۰٬۰۰۰) و «مخارج
     * واقعی» فقط اسناد سرفصل‌های بودجه‌دار (هر سند یک‌بار): اجاره ۱۵٬۰۰۳٬۰۰۰ + خوراک ۷۸۰٬۰۰۰ + نان و لبنیات ۴۲۰٬۰۰۰ +
     * پزشکی ۲٬۵۰۰٬۰۰۰ + حمل و نقل ۶۰۰٬۰۰۰ + خوراک ۹۰٬۰۰۰ = ۱۹٬۳۹۳٬۰۰۰ (WebView: کل هزینهٔ ماه ۲۱٬۷۲۴٬۰۰۰).
     */
    @Test fun ownerDecisions9OverallSpentCountsOnlyBudgetedCategories() {
        val withoutTotal = budgets("budget").filter { it.category != BudgetPageRules.ALL_EXPENSES }
        val source = BudgetPageSource(withoutTotal, documents, accounts, today)
        val webView = BudgetPageRules.view(source, ownerDecisions = false).overview
        val native = BudgetPageRules.view(source).overview
        assertEquals(20_900_000L, webView.limit)
        assertEquals(21_724_000L, webView.spent)
        assertEquals(20_900_000L, native.limit)
        assertEquals(19_393_000L, native.spent)
        assertEquals(1_507_000L, native.remaining)
        assertEquals(93L, native.percent)
        assertEquals(BudgetStatusLevel.NEAR_LIMIT, native.level)
        // بی‌هیچ بودجه‌ای سقف صفر است و «مخارج واقعی» همان هزینهٔ کل ماه می‌ماند (مثل WebView).
        val none = BudgetPageRules.view(BudgetPageSource(emptyList(), documents, accounts, today)).overview
        assertEquals(21_724_000L, none.spent)
        // با بودجهٔ «کل هزینه‌ها» همیشه کل هزینهٔ ماه.
        assertEquals(21_724_000L, BudgetPageRules.view(BudgetPageSource(budgets("budget"), documents, accounts, today)).overview.spent)
    }

    /** تصمیم سؤال ۲: رسید برگشت وجه بی‌گروه با سند اصلی درآمدی دیگر هزینه را کم نمی‌کند (در بودجه فقط هزینهٔ مثبت شمرده می‌شود). */
    @Test fun ownerDecision2RefundReceiptUsesTheOriginalCategory() {
        val refund = documents.single { it.isRefundReceipt }
        val splitter = com.maymoney.app.domain.usecase.ledger.TransactionSplitter(accounts)
        assertEquals(-200_000L, splitter.split(refund, false) { null }.expense) // WebView `Mq`: بدون فهرست اسناد
        assertEquals(0L, splitter.split(refund, false) { if (it == "16") "فروش" else null }.expense)
        val source = BudgetPageSource(budgets("budget"), documents, accounts, today, refundCategories = mapOf("16" to "لوازم التحریر"))
        assertEquals(BudgetPageRules.view(source.copy(refundCategories = emptyMap())), BudgetPageRules.view(source))
    }

    private class FakeRepo(private val budgets: List<BudgetRecord>, private val docs: List<LedgerDocument>) : BudgetPageRepository {
        val prefixes = mutableListOf<String>()
        var budgetReads = 0
        override suspend fun getBudgets(): List<BudgetRecord> { budgetReads++; return budgets }
        override suspend fun getMonthDocuments(monthPrefix: String): List<LedgerDocument> {
            prefixes += monthPrefix
            return docs.filter { (it.date ?: "") >= monthPrefix && (it.date ?: "") <= monthPrefix + "\uFFFF" }
        }
    }

    private class FakeAccounts(private val items: List<Account>) : AccountRepository {
        override suspend fun getAll() = items
        override suspend fun replaceAll(items: List<Account>) = error("read-only")
        override suspend fun count() = items.size
        override suspend fun getBySource(sourceKey: String) = items.filter { it.sourceKey == sourceKey }
    }

    @Test fun useCaseReadsOnlyTheCurrentMonthAndMatchesReference() = runBlocking {
        val repo = FakeRepo(budgets("budget"), documents)
        val ledger = RefundLedger(rawTransactions)
        val source = GetBudgetPageUseCase(repo, LedgerAccountsSource(FakeAccounts(accounts)), ledger)(today)
        assertEquals(listOf("16"), ledger.asked)
        assertEquals(mapOf("16" to "لوازم التحریر"), source.refundCategories)
        assertEquals(listOf("1405/09"), repo.prefixes)
        assertEquals(1, repo.budgetReads)
        assertTrue(source.documents.all { (it.date ?: "").startsWith("1405/09") })
        val full = BudgetPageRules.view(BudgetPageSource(budgets("budget"), documents, accounts, today))
        assertEquals(full, BudgetPageRules.view(source)) // سند اصلی رسید (۱۶) هزینه‌ای است، پس جست‌وجو اثری ندارد
    }
}

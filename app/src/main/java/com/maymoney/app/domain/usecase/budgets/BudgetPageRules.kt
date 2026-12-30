package com.maymoney.app.domain.usecase.budgets

import com.maymoney.app.domain.JalaliCalendar
import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.BudgetCard
import com.maymoney.app.domain.model.BudgetOverview
import com.maymoney.app.domain.model.BudgetPageSource
import com.maymoney.app.domain.model.BudgetPageView
import com.maymoney.app.domain.model.BudgetPeriod
import com.maymoney.app.domain.model.BudgetRecord
import com.maymoney.app.domain.model.BudgetStatusLevel
import com.maymoney.app.domain.model.LedgerDocument
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.usecase.ledger.AccountTree
import com.maymoney.app.domain.usecase.ledger.JsText
import com.maymoney.app.domain.usecase.ledger.TransactionSplitter
import com.maymoney.app.domain.usecase.reports.ReportCalendar

/**
 * قواعد خالص صفحهٔ فقط-خواندنی «بودجه‌بندی هوشمند» (کامپوننت `Mq` در `067-inline.js`)، خط‌به‌خط و بدون تغییر قاعده:
 * - دوره = سال و ماه رشتهٔ `Rt()` (پیش‌فرض `1405`/`06`، روز پیش‌فرض `06`)؛ بودجه‌های دوره (`P`): ماهانه با
 *   `periodYear === N && periodMonth === b` و غیرماهانه با `periodYear === N` (در WebView مقایسهٔ **رشته‌ای سخت**؛ Native
 *   عددی، اصلاح ۱ پایین).
 * - هزینهٔ یک سرفصل (`I`): اسنادی که `St(date).replace(/-/g, "/")` آن‌ها با `N/b` شروع می‌شود و
 *   `Cs(t, accounts).expense > 0` (هسته، **بدون** فهرست اسناد)، و برای سرفصل غیر `ALL_EXPENSES`:
 *   `category === c || rN(category, c) || rN(c, category) || category.includes(c)`؛ جمع همان `expense`.
 * - سقف ماه (`V`): سقف اولین `ALL_EXPENSES` دوره، وگرنه جمع سقف بقیه؛ «مخارج واقعی» = هزینهٔ `ALL_EXPENSES`؛
 *   مانده `max(0, …)`؛ درصد `Math.round` (صفر برای سقف صفر)؛ روزهای ماه `≤6 ⇒ 31، ≤11 ⇒ 30، وگرنه 29` (بدون کبیسه)؛
 *   روزهای باقی `max(1, W − day + 1)`؛ سقف روزانه `Math.round(مانده / روز)`.
 * - سطح (`ae`): ≤۷۰ ایمن، ≤۹۰ مدیریت، ≤۱۰۰ نزدیک سقف، بیشتر مازاد.
 *
 * اصلاح‌های Native اشکال‌های WebView (گذر ناسازگاری‌ها، ۱۴۰۵/۰۹/۲۰؛ WebView دست نخورده): (۱) بودجه‌ای که سال/ماهش **عددی**
 * ذخیره شده (پشتیبان یا ویرایش دستی) در WebView با `===` رشته‌ای هرگز دیده نمی‌شود؛ Native سال و ماه را عددی مقایسه
 * می‌کند (`1405`/`9` = `"1405"`/`"09"`). (۲) طول ماه `Mq` کبیسه را نمی‌شناسد (اسفند همیشه ۲۹)؛ Native با
 * [JalaliCalendar.daysInMonth] (اسفند کبیسه ۳۰) «روز باقیمانده» و سقف روزانه را حساب می‌کند. [monthLength] تک‌آرگومانی
 * رفتار WebView را برای مستند ماندن آزمون مرجع نگه می‌دارد.
 *
 * تصمیم‌های صاحب پروژه (۱۴۰۵/۰۹/۲۰، پذیرش پیشنهادهای گذر ناسازگاری‌ها؛ فقط Native، با `ownerDecisions = true` پیش‌فرض):
 * (سؤال ۸) دستهٔ بودجه فقط با **نام برابر یا زیرحساب‌های** آن تطبیق می‌شود؛ نه `includes` (بودجهٔ «قبض» دیگر «قبض برق» را
 * نمی‌شمارد) و نه سند با دستهٔ والدِ دستهٔ بودجه. (سؤال ۹) وقتی بودجهٔ «کل هزینه‌ها» نیست و سقف ماه جمع سقف سرفصل‌هاست،
 * «مخارج واقعی» فقط هزینهٔ اسنادی است که دست‌کم به یکی از سرفصل‌های بودجه‌دار می‌خورند (هر سند یک‌بار)؛ بدون هیچ بودجه‌ای
 * همان هزینهٔ کل ماه. (سؤال ۲) رسید برگشت وجه بی‌گروه دستهٔ سند اصلی را از [BudgetPageSource.refundCategories] می‌گیرد.
 * `ownerDecisions = false` رفتار WebView را فقط برای مستند ماندن آزمون مرجع بازتولید می‌کند.
 *
 * تفاوت‌های مستند (فقط دادهٔ غیرعادی که فرم WebView نمی‌نویسد): سقف گم‌شده/غیرعددی (JS: `NaN`) صفر است؛ بودجهٔ بی‌دسته
 * (JS: سند بی‌دسته را با `undefined === undefined` می‌شمارد) هیچ سندی را نمی‌شمارد.
 */
object BudgetPageRules {
    const val ALL_EXPENSES = "ALL_EXPENSES"

    /** `Rt().split("/")` با پیش‌فرض‌های `Mq`. */
    fun period(today: String): BudgetPeriod {
        val parts = today.split("/")
        val year = parts.getOrNull(0)?.takeIf { it.isNotEmpty() } ?: "1405"
        val month = parts.getOrNull(1)?.takeIf { it.isNotEmpty() } ?: "06"
        val day = ReportCalendar.parseInt(parts.getOrNull(2)?.takeIf { it.isNotEmpty() } ?: "06")
        return BudgetPeriod(year, month, day)
    }

    /**
     * بودجه‌های دورهٔ فعال (`P`) به ترتیب اصلی. اصلاح ۱: سال/ماه عددی مقایسه می‌شوند (ارقام فارسی هم)، پس بودجهٔ عددی
     * `1405`/`9` یا رشتهٔ `"9"` در ماه `"09"` دیده می‌شود؛ مقدار غیرعددی فقط با برابری رشته‌ای.
     */
    fun visible(budgets: List<BudgetRecord>, period: BudgetPeriod): List<BudgetRecord> = budgets.filter {
        if (it.period == "monthly") samePart(it.periodYear, period.year) && samePart(it.periodMonth, period.month)
        else samePart(it.periodYear, period.year)
    }

    /** برابری یک جزء دوره: هر دو عدد صحیح ⇒ مقایسهٔ عددی، وگرنه رشته‌ای. */
    fun samePart(value: String?, current: String): Boolean {
        if (value == null) return false
        val a = wholeNumber(value)
        val b = wholeNumber(current)
        return if (a != null && b != null) a == b else value == current
    }

    private fun wholeNumber(value: String): Int? =
        JalaliCalendar.normalizeDigits(value.trim()).takeIf { it.isNotEmpty() && it.all { c -> c in '0'..'9' } && it.length <= 6 }?.toInt()

    /** `gl(accounts).descendantsByNameLower`: برای نام تکراری، مجموعهٔ حسابی که پیمایش آن آخر تمام شد. */
    fun descendantsByNameLower(accounts: List<Account>): Map<String, Set<String>> {
        val children = LinkedHashMap<LegacyId?, MutableList<Account>>()
        for (f in accounts) {
            if (f.name.isNullOrEmpty()) continue
            if (f.parentId != null) children.getOrPut(f.parentId) { mutableListOf() }.add(f)
        }
        val byId = HashMap<LegacyId?, Set<String>>()
        val byName = HashMap<String, Set<String>>()
        val inProgress = HashSet<LegacyId?>()
        fun collect(f: Account): Set<String> {
            byId[f.id]?.let { return it }
            if (!inProgress.add(f.id)) return emptySet()
            val names = LinkedHashSet<String>()
            val own = JsText.nameKey(f.name)
            if (own.isNotEmpty()) names.add(own)
            children[f.id]?.forEach { names.addAll(collect(it)) }
            inProgress.remove(f.id)
            byId[f.id] = names
            if (own.isNotEmpty()) byName[own] = names
            return names
        }
        accounts.forEach { collect(it) }
        return byName
    }

    /** `rN(t, s, accounts)`: [t] برابر [s] یا از نوادگان حساب [s]. */
    fun related(t: String?, s: String?, descendants: Map<String, Set<String>>): Boolean {
        if (t.isNullOrEmpty() || s.isNullOrEmpty()) return false
        if (t == s) return true
        return descendants[JsText.nameKey(s)]?.contains(JsText.nameKey(t)) ?: false
    }

    /**
     * تطبیق دستهٔ Native (تصمیم سؤال ۸): کل هزینه‌ها همه را؛ وگرنه دستهٔ سند برابر دستهٔ بودجه یا از زیرحساب‌های آن.
     * بودجهٔ بی‌دسته (null یا رشتهٔ خالی، فقط دادهٔ خراب) هیچ سندی را نمی‌شمارد (WebView با `includes("")` همه را می‌شمرد).
     */
    fun categoryMatches(docCategory: String?, budgetCategory: String?, descendants: Map<String, Set<String>>): Boolean {
        if (budgetCategory == ALL_EXPENSES) return true
        if (budgetCategory.isNullOrEmpty()) return false
        return docCategory == budgetCategory || related(docCategory, budgetCategory, descendants)
    }

    /** شرط دستهٔ `I(c)` خود `Mq` (فقط سند): برابر، فرزند، والد یا `includes`. */
    fun webViewCategoryMatches(docCategory: String?, budgetCategory: String?, descendants: Map<String, Set<String>>): Boolean {
        if (budgetCategory == ALL_EXPENSES) return true
        if (budgetCategory == null) return false
        return docCategory == budgetCategory ||
            related(docCategory, budgetCategory, descendants) ||
            related(budgetCategory, docCategory, descendants) ||
            (docCategory?.contains(budgetCategory) ?: false)
    }

    /**
     * B156 — تطبیق Native با شناسه: سند با شناسهٔ پیوند معتبر دسته فقط وقتی شمرده می‌شود که آن شناسه سرفصل بودجه یا از زیرحساب‌های آن
     * باشد. سرفصل بودجه = شناسهٔ پیوند بودجه ([categoryId]) اگر معتبر است، وگرنه همهٔ سرفصل‌هایی که قاعدهٔ نام ([categoryMatches]) به
     * آن‌ها می‌رسد. سند بی‌شناسه با همان قاعدهٔ نام (با زیرحساب‌های سرفصل پیوندخوردهٔ بودجه اگر پیوند دارد). پس «مسکن» هزینه و درآمد
     * دیگر قاطی نمی‌شوند.
     */
    fun categoryMatcher(
        budgetCategory: String?,
        categoryId: String?,
        tree: AccountTree,
        descendants: Map<String, Set<String>>,
    ): (LedgerDocument) -> Boolean {
        if (budgetCategory == ALL_EXPENSES) return { true }
        if (budgetCategory.isNullOrEmpty()) return { false }
        val linked = tree.linked(budgetCategory, categoryId)
        val names = if (linked != null) tree.keysOf(linked).names else null
        val ids: Set<String> = if (linked != null) tree.keysOf(linked).ids
        else tree.linkById.filterValues { categoryMatches(it.name, budgetCategory, descendants) }.keys
        return { t ->
            val ref = tree.ref(t.category, t.categoryId)
            when {
                ref.id != null -> ref.id in ids
                names != null -> t.category == budgetCategory || (ref.nameKey.isNotEmpty() && ref.nameKey in names)
                else -> categoryMatches(t.category, budgetCategory, descendants)
            }
        }
    }

    /** `I(c)`: هزینهٔ سرفصل [category] در دوره ([categoryId]: شناسهٔ پیوند بودجه، B156؛ فقط Native). */
    fun spent(
        category: String?,
        documents: List<LedgerDocument>,
        period: BudgetPeriod,
        splitter: TransactionSplitter,
        descendants: Map<String, Set<String>>,
        refundCategories: Map<String, String?> = emptyMap(),
        ownerDecisions: Boolean = true,
        categoryId: String? = null,
    ): Long {
        val matcher = if (ownerDecisions) categoryMatcher(category, categoryId, splitter.tree, descendants)
        else { t: LedgerDocument -> webViewCategoryMatches(t.category, category, descendants) }
        return spentMatching(documents, period, splitter, refundCategories, ownerDecisions, matcher)
    }

    /** جمع `Cs(t).expense` مثبت اسناد دوره که دسته‌شان [matches] را برآورده می‌کند (هر سند یک‌بار). */
    private fun spentMatching(
        documents: List<LedgerDocument>,
        period: BudgetPeriod,
        splitter: TransactionSplitter,
        refundCategories: Map<String, String?>,
        ownerDecisions: Boolean,
        matches: (LedgerDocument) -> Boolean,
    ): Long {
        var sum = 0L
        for (t in documents) {
            if (!ReportCalendar.dateKey(t.date).startsWith(period.prefix)) continue
            val expense = (if (ownerDecisions) splitter.split(t, false) { refundCategories[it] } else splitter.split(t, false) { null }).expense
            if (expense <= 0L) continue
            if (!matches(t)) continue
            sum += expense
        }
        return sum
    }

    /**
     * B59 (تصمیم مالک 2026-12-22، فقط Native): رنگ کارت با «آستانه هشدار مصرف» ذخیره‌شدهٔ همان بودجه ([threshold]). زیر آستانه
     * سبز؛ از آستانه رنگ هشدار اول (کهربایی)؛ مرز ۹۰٪ («نزدیک به سقف») فقط وقتی آستانه زیر ۹۰ است؛ بالای ۱۰۰٪ قرمز مثل قبل. WebView
     * آستانه را ذخیره می‌کند ولی `ae` همیشه ۷۰/۹۰/۱۰۰ است. آستانهٔ ناموجود یا بیرون ۱…۱۰۰ ⇒ همان [level] WebView.
     */
    fun level(percent: Long, threshold: Long?): BudgetStatusLevel {
        val t = threshold?.takeIf { it in 1L..100L } ?: return level(percent)
        return when {
            percent < t -> BudgetStatusLevel.SAFE
            percent > 100 -> BudgetStatusLevel.OVER
            t < 90 && percent > 90 -> BudgetStatusLevel.NEAR_LIMIT
            else -> BudgetStatusLevel.MANAGE
        }
    }

    /**
     * B58 (تصمیم مالک 2026-12-22، فقط Native): درآمد ماه جاری برای مدل ۵۰-۳۰-۲۰ = جمع `Cs(t).income` مثبت اسناد ماه صفحه با همان
     * تفکیک‌گر صفحه (چک برگشتی/لغوشدهٔ خنثی‌شده هیچ، رسید برگشت وجه با دستهٔ سند اصلی، مبلغ ناموجود صفر). WebView جمع `amount` همهٔ
     * اسناد `type === "income"` همهٔ زمان‌ها را می‌گیرد. ≤ ۰ ⇒ پیش‌فرض ۳۵۰ میلیون ([BudgetWriteRules.model]).
     */
    fun monthIncome(source: BudgetPageSource): Long {
        val period = period(source.today)
        val splitter = TransactionSplitter(source.accounts)
        var sum = 0L
        for (t in source.documents) {
            if (!ReportCalendar.dateKey(t.date).startsWith(period.prefix)) continue
            val income = splitter.split(t, false) { source.refundCategories[it] }.income
            if (income > 0L) sum += income
        }
        return sum
    }

    /** `ae(p)`. */
    fun level(percent: Long): BudgetStatusLevel = when {
        percent <= 70 -> BudgetStatusLevel.SAFE
        percent <= 90 -> BudgetStatusLevel.MANAGE
        percent <= 100 -> BudgetStatusLevel.NEAR_LIMIT
        else -> BudgetStatusLevel.OVER
    }

    /** `Math.round(part / whole * 100)`، صفر وقتی [whole] صفر یا منفی است. */
    fun percent(part: Long, whole: Long): Long = if (whole > 0) jsRound(part.toDouble() / whole * 100) else 0L

    /** طول ماه صفحهٔ بودجه (`C <= 6 ? 31 : C <= 11 ? 30 : 29`، بدون کبیسه، مثل `Mq`). */
    fun monthLength(month: Int?): Int = when {
        month == null -> 29
        month <= 6 -> 31
        month <= 11 -> 30
        else -> 29
    }

    /**
     * اصلاح ۲: طول واقعی ماه [month] سال [year] با کبیسه ([JalaliCalendar.daysInMonth]، اسفند کبیسه ۳۰)؛ برای سال یا ماه
     * نامعتبر همان [monthLength] WebView.
     */
    fun monthLength(year: Int?, month: Int?): Int =
        if (year != null && month != null && month in 1..12) JalaliCalendar.daysInMonth(year, month) else monthLength(month)

    /** نمای کامل صفحه؛ [ownerDecisions] = false فقط برای آزمون مرجع WebView (تصمیم‌های ۲، ۸ و ۹ اعمال نمی‌شوند). */
    fun view(source: BudgetPageSource, ownerDecisions: Boolean = true): BudgetPageView {
        val period = period(source.today)
        val splitter = TransactionSplitter(source.accounts)
        val descendants = descendantsByNameLower(source.accounts)
        val budgets = visible(source.budgets, period)
        val sumOthers = budgets.filter { it.category != ALL_EXPENSES }.sumOf { it.limitAmount ?: 0L }
        val total = budgets.firstOrNull { it.category == ALL_EXPENSES }
        val limit = if (total != null) total.limitAmount ?: 0L else sumOthers
        val categoryBudgets = budgets.filter { it.category != ALL_EXPENSES }
        val spent = if (ownerDecisions && total == null && categoryBudgets.isNotEmpty()) {
            // تصمیم سؤال ۹: سقف = جمع سقف سرفصل‌ها ⇒ مخارج فقط سرفصل‌های بودجه‌دار.
            val matchers = categoryBudgets.map { categoryMatcher(it.category, it.categoryId, splitter.tree, descendants) }
            spentMatching(source.documents, period, splitter, source.refundCategories, true) { t -> matchers.any { it(t) } }
        } else {
            spent(ALL_EXPENSES, source.documents, period, splitter, descendants, source.refundCategories, ownerDecisions)
        }
        val remaining = maxOf(0L, limit - spent)
        val percent = percent(spent, limit)
        val monthNumber = ReportCalendar.parseInt(period.month)
        val dayLength = monthLength(ReportCalendar.parseInt(period.year), monthNumber)
        val daysLeft = if (period.day == null) 1 else maxOf(1, dayLength - period.day + 1)
        val overview = BudgetOverview(
            limit = limit, spent = spent, remaining = remaining, percent = percent, level = level(percent),
            daysLeft = daysLeft, dailyAllowance = jsRound(remaining.toDouble() / daysLeft),
        )
        val cards = budgets.map { b ->
            val cardLimit = b.limitAmount ?: 0L
            val cardSpent = spent(b.category, source.documents, period, splitter, descendants, source.refundCategories, ownerDecisions, b.categoryId)
            val cardPercent = percent(cardSpent, cardLimit)
            BudgetCard(
                id = b.id,
                title = b.title ?: "",
                categoryLabel = if (b.category == ALL_EXPENSES) "کل هزینه‌ها" else b.category ?: "",
                expenseCategory = if (b.category == ALL_EXPENSES) null else b.category,
                rollover = b.rollover,
                limit = cardLimit,
                spent = cardSpent,
                remaining = maxOf(0L, cardLimit - cardSpent),
                percent = cardPercent,
                level = if (ownerDecisions) level(cardPercent, b.alertThresholdPercent) else level(cardPercent),
                position = b.position,
            )
        }
        return BudgetPageView(period.year, period.month, ReportCalendar.monthName(monthNumber), overview, cards)
    }

    /** `Math.round` جاوااسکریپت. */
    fun jsRound(x: Double): Long = kotlin.math.floor(x + 0.5).toLong()
}

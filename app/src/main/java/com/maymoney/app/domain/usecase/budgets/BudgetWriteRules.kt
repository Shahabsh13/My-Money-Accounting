package com.maymoney.app.domain.usecase.budgets

import com.maymoney.app.domain.JalaliCalendar
import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.BudgetEntry
import com.maymoney.app.domain.model.BudgetFormDraft
import com.maymoney.app.domain.model.BudgetFormErrors
import com.maymoney.app.domain.model.BudgetSuggestion
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.TransactionTemplate
import com.maymoney.app.domain.usecase.reports.ReportCalendar

/**
 * قواعد خالص نوشتن «بودجه‌بندی هوشمند» (فاز C، C-6)، خط‌به‌خط از `067-inline.js`:
 * - فرم `Dq`: پیش‌فرض‌ها (`useEffect`)، پیشنهادها (`Tq`/`ee`)، اعتبارسنجی و رکورد `C` (`he`)؛
 * - `Mq`: ذخیره `K` (جایگزینی یا افزودن به ابتدا)، حذف `Q`، مدل ۵۰-۳۰-۲۰ `he`، «ثبت هزینه در این سرفصل» (`onOpenAddExpense` ← `J`).
 *
 * اصلاح‌های فقط Native (ممیزی «فاز C — C-6»): B52 ویرایش/حذف فقط همان قلم لمس‌شده (WebView با `id`، پس همهٔ هم‌شناسه‌ها/بی‌شناسه‌ها)؛
 * B53 ویرایش کلیدهای ناشناختهٔ قلم را نگه می‌دارد (لایهٔ داده)؛ B54 قلم قدیمی بی‌سقف/بی‌آستانه/بی‌دوره با پیش‌فرض‌های فرم باز
 * می‌شود (WebView با `o.limitAmount.toLocaleString()` از کار می‌افتد) و ماه عددی دو رقمی می‌شود؛ B55 مدل ۵۰-۳۰-۲۰ بودجه‌های
 * همین ماه را با همان مقایسهٔ عددی صفحه ([BudgetPageRules.samePart]) برمی‌دارد ([webViewModelRemovals] رفتار `===` WebView).
 */
object BudgetWriteRules {
    const val ALL_EXPENSES = BudgetPageRules.ALL_EXPENSES
    const val DEFAULT_THRESHOLD = 80L
    const val MIN_THRESHOLD = 50L
    const val MAX_THRESHOLD = 95L
    const val THRESHOLD_STEP = 5L

    /** `F = ne > 0 ? ne : 35e7`. */
    const val MODEL_FALLBACK_INCOME = 350_000_000L

    /** حساب «از» قالب «ثبت هزینه در این سرفصل» وقتی هیچ بانکی نیست. */
    const val DEFAULT_EXPENSE_WALLET = "کارت شتاب"

    /** `Tq` به همان ترتیب. */
    val SUGGESTIONS: List<BudgetSuggestion> = listOf(
        BudgetSuggestion("سقف کل هزینه‌های ماهانه", ALL_EXPENSES),
        BudgetSuggestion("خرید روزانه و سوپرمارکت", "خرید روزانه و سوپرمارکت"),
        BudgetSuggestion("رستوران و فست‌فود", "رستوران و فست‌فود"),
        BudgetSuggestion("بنزین و هزینه‌های خودرو", "بنزین و سوخت"),
        BudgetSuggestion("پوشاک و البسه", "لباس و پوشاک زنانه/مردانه"),
        BudgetSuggestion("تفریح، سرگرمی و ورزش", "سینما، تئاتر و کنسرت"),
    )

    /** گزینه‌های «نوع دوره» (`<select>`). */
    val PERIODS: List<String> = listOf("monthly", "quarterly", "yearly")

    /** فرم تازه: `x(""), m("ALL_EXPENSES"), N("monthly"), j(l), S(c), z(""), P(80), U(!1), V("")`. */
    fun newDraft(year: String, month: String): BudgetFormDraft =
        BudgetFormDraft("", ALL_EXPENSES, "monthly", year, month, "", DEFAULT_THRESHOLD, false, "")

    /**
     * فرم ویرایش از [entry] (`x(o.title), m(o.category), N(o.period), j(o.periodYear), S(o.periodMonth || c), z(…limitAmount),
     * P(o.alertThresholdPercent), U(o.rollover), V(o.notes || "")`). B54: کلید گم‌شده پیش‌فرض فرم تازه را می‌گیرد و ماه عددی
     * `9` همان گزینهٔ «09» می‌شود.
     */
    fun editDraft(entry: BudgetEntry, year: String, month: String): BudgetFormDraft = BudgetFormDraft(
        title = entry.title ?: "",
        category = entry.category,
        period = entry.period?.takeIf { it in PERIODS } ?: "monthly",
        periodYear = entry.periodYear ?: year,
        periodMonth = monthOption(entry.periodMonth) ?: month,
        limitDigits = entry.limitAmount?.takeIf { it > 0 }?.toString() ?: "",
        alertThresholdPercent = entry.alertThresholdPercent ?: DEFAULT_THRESHOLD,
        rollover = entry.rollover == true,
        notes = entry.notes ?: "",
    )

    /** ماه ذخیره‌شده به مقدار گزینهٔ `<select>` (`"01"`…`"12"`)؛ خالی ⇒ null (`o.periodMonth || c`). */
    fun monthOption(value: String?): String? {
        if (value.isNullOrEmpty()) return null
        val n = JalaliCalendar.normalizeDigits(value.trim()).toIntOrNull()
        return if (n != null && n in 1..12) n.toString().padStart(2, '0') else value
    }

    /** پیشنهاد (`ee`): فقط عنوان و سرفصل. */
    fun applySuggestion(draft: BudgetFormDraft, suggestion: BudgetSuggestion): BudgetFormDraft =
        draft.copy(title = suggestion.title, category = suggestion.category)

    /** `Number(St(_).replace(/\D/g, ""))`: ارقام فارسی به لاتین و حذف هر غیررقم لاتین. */
    fun limitDigits(text: String): String = buildString {
        for (c in text) {
            when (c) {
                in '0'..'9' -> append(c)
                in '\u06F0'..'\u06F9' -> append('0' + (c - '\u06F0'))
            }
        }
    }

    /** مقدار سقف؛ خالی/صفر ⇒ ۰. ارقام بیش از Long (فقط دستی؛ صفحه‌کلید ۱۵ رقم) ⇒ ۰ (نامعتبر). */
    fun limitValue(digits: String): Long = limitDigits(digits).trimStart('0').let { if (it.isEmpty()) 0L else it.toLongOrNull() ?: 0L }

    /** `!(u || "").trim() || ce <= 0`. */
    fun validate(draft: BudgetFormDraft): BudgetFormErrors =
        BudgetFormErrors(title = draft.title.trim().isEmpty(), limit = limitValue(draft.limitDigits) <= 0L)

    /** `re = parseInt(k, 10), K = 1 ≤ re ≤ 12 ? ci[re − 1] : ""`، `Q = g === "monthly" ? `${K} ${y}` : `${y}``. */
    fun periodLabel(period: String, year: String, month: String): String =
        if (period == "monthly") ReportCalendar.monthName(ReportCalendar.parseInt(month)) + " " + year else year

    /**
     * رکورد `he` فرم: شناسهٔ [editing] (یا [newId])، عنوان trim، `periodMonth` فقط ماهانه، توضیحات trim یا بی‌کلید، `status:
     * "active"`، `createdAt` همان قلم ویرایشی یا [today].
     */
    fun record(draft: BudgetFormDraft, editing: BudgetEntry?, newId: LegacyId?, today: String): BudgetEntry = BudgetEntry(
        id = if (editing != null) editing.id else newId,
        title = draft.title.trim(),
        category = draft.category,
        period = draft.period,
        periodYear = draft.periodYear,
        periodMonth = if (draft.period == "monthly") draft.periodMonth else null,
        periodLabel = periodLabel(draft.period, draft.periodYear, draft.periodMonth),
        limitAmount = limitValue(draft.limitDigits),
        alertThresholdPercent = draft.alertThresholdPercent,
        rollover = draft.rollover,
        notes = draft.notes.trim().ifEmpty { null },
        status = "active",
        createdAt = if (editing != null) editing.createdAt else today,
    )

    /**
     * چهار بودجهٔ مدل ۵۰-۳۰-۲۰ (`Ee`) برای ماه [month] سال [year]: `F` = [incomeTotal] (اگر مثبت، وگرنه ۳۵۰ میلیون)؛ Native درآمد
     * ماه جاری را می‌دهد ([BudgetPageRules.monthIncome]، B58)، fixture تفاضلی جمع همهٔ زمان‌ها را مثل WebView،
     * `H = round(F × .5)`، `ke = round(F × .3)`؛ [ids] چهار شناسهٔ `__hesabnoNextId() + i`.
     */
    fun model(incomeTotal: Long, year: String, month: String, today: String, ids: List<Long>): List<BudgetEntry> {
        val f = if (incomeTotal > 0) incomeTotal else MODEL_FALLBACK_INCOME
        val h = BudgetPageRules.jsRound(f * 0.5)
        val ke = BudgetPageRules.jsRound(f * 0.3)
        val label = ReportCalendar.monthName(ReportCalendar.parseInt(month)) + " " + year
        fun entry(i: Int, title: String, category: String, limit: Long, alert: Long, rollover: Boolean, notes: String) = BudgetEntry(
            id = LegacyId(ids[i].toString(), true), title = title, category = category, period = "monthly", periodYear = year,
            periodMonth = month, periodLabel = label, limitAmount = limit, alertThresholdPercent = alert, rollover = rollover,
            notes = notes, status = "active", createdAt = today,
        )
        return listOf(
            entry(0, "سقف کل هزینه‌های ماهانه", ALL_EXPENSES, h + ke, 85, false, "بر مبنای قاعده مدیریت مالی ۵۰-۳۰-۲۰"),
            entry(1, "خوراک و سوپرمارکت (نیازهای ضروری)", "خرید روزانه و سوپرمارکت", BudgetPageRules.jsRound(h * 0.5), 80, true, "۵۰٪ نیازهای ضروری"),
            entry(2, "رستوران و کافه (خواسته‌ها و تفریح)", "رستوران و فست‌فود", BudgetPageRules.jsRound(ke * 0.4), 75, false, "۳۰٪ خواسته‌ها و سبک زندگی"),
            entry(3, "خودرو و بنزین", "بنزین و سوخت", BudgetPageRules.jsRound(h * 0.25), 80, false, "سوخت و هزینه‌های جاری خودرو"),
        )
    }

    /**
     * B55: ترتیب قلم‌هایی که مدل برمی‌دارد (`Ce.periodYear === N && Ce.periodMonth === b`، بی توجه به نوع دوره) با همان مقایسهٔ
     * عددی صفحه، تا بودجهٔ سال/ماه عددی که Native نشان می‌دهد (اصلاح ۱ ۵k) دوتا نشود.
     */
    fun modelRemovals(entries: List<BudgetEntry>, year: String, month: String): List<Int> = entries
        .filter { BudgetPageRules.samePart(it.periodYear, year) && BudgetPageRules.samePart(it.periodMonth, month) }
        .map { it.position }

    /** رفتار WebView (برابری سخت رشته‌ای؛ فقط برای مستند ماندن آزمون تفاضلی). */
    fun webViewModelRemovals(entries: List<BudgetEntry>, year: String, month: String): List<Int> = entries
        .filter { it.periodYear == year && it.periodMonth == month }
        .map { it.position }

    /**
     * «ثبت هزینه در این سرفصل» (`o(ne.category === "ALL_EXPENSES" ? void 0 : ne.category)` ← `J("expense", L ? {...} : null)`):
     * سرفصل ⇒ قالب هزینه با `to` = سرفصل و `from` = نخستین حساب بانکی (`K.find(group === "bank")`) یا «کارت شتاب»؛ کل
     * هزینه‌ها ⇒ null (فرم هزینهٔ خالی).
     */
    fun expenseTemplate(category: String?, accounts: List<Account>): TransactionTemplate? {
        if (category == null || category == ALL_EXPENSES) return null
        if (category.isEmpty()) return null
        val wallet = accounts.firstOrNull { it.group == "bank" }?.name?.takeIf { it.isNotEmpty() } ?: DEFAULT_EXPENSE_WALLET
        return TransactionTemplate(type = "expense", amount = null, to = category, from = wallet, description = null, name = category)
    }
}

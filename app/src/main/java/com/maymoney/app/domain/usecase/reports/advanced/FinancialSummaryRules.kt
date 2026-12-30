package com.maymoney.app.domain.usecase.reports.advanced

import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.FinancialSummary
import com.maymoney.app.domain.model.FinancialSummaryChart
import com.maymoney.app.domain.model.FinancialSummaryEntry
import com.maymoney.app.domain.model.FinancialSummaryPeriod
import com.maymoney.app.domain.model.FinancialSummaryPeriodKind
import com.maymoney.app.domain.model.FinancialSummarySelection
import com.maymoney.app.domain.model.FinancialSummarySelectionKind
import com.maymoney.app.domain.model.FinancialSummaryShare
import com.maymoney.app.domain.model.LedgerDocument
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.ReportDocument
import com.maymoney.app.domain.usecase.home.JsArraySort
import com.maymoney.app.domain.usecase.home.TodayTransactionRules
import com.maymoney.app.domain.usecase.ledger.AccountContext
import com.maymoney.app.domain.usecase.ledger.JsText
import com.maymoney.app.domain.usecase.ledger.LedgerState
import com.maymoney.app.domain.usecase.ledger.LedgerStep
import com.maymoney.app.domain.usecase.ledger.TransactionSplitter
import com.maymoney.app.domain.usecase.reports.ReportCalendar
import com.maymoney.app.domain.usecase.reports.SimpleReportRules

/**
 * «خلاصه گزارش مالی» (`U9` در `067-inline.js`، بند 9-3)، فقط-خواندنی.
 *
 * **بازه ([period])** همان گزینه‌های `$9` با سه اصلاح: «این هفته» = شنبهٔ همین هفته تا امروز و «هفته قبل» = شنبه تا جمعهٔ
 * هفتهٔ پیش (تصمیم ۵، B7؛ WebView امروز − ۶ تا امروز)؛ طول ماه از `rn` (B19: WebView اسفند را همیشه ۲۹ روز می‌گیرد و روز ۳۰
 * اسفند سال کبیسه بیرون می‌ماند)؛ «بازه دلخواه» با تعداد روز واقعی و دورهٔ مقایسهٔ هم‌طول پیش از آن (B20: WebView همیشه ۳۰ روز
 * و ۳۰ روز پیش از شروع).
 *
 * **سهم هر سند ([parts])**:
 * - هزینه/درآمد (سرگروه، معین یا تفصیلی هزینه/درآمد): همان سهم‌های ردیف گزارش ساده ([SimpleReportRules.contributions]) با
 *   [TransactionSplitter] — **تصمیم ۶: یک قاعدهٔ هزینه همه‌جا، با کارمزد بانکی** (D1: WebView `expense − fee` می‌گیرد و
 *   آذر ۱۴۰۵ را ۲۵٬۸۰۰٬۰۰۰ نشان می‌دهد در حالی که گزارش ساده و «گزارش هزینه و درآمد» ۲۵٬۸۲۵٬۰۰۰؛ [webViewAmount])؛ چک
 *   لغوشده با `LedgerStep.isCanceledCheck` (تصمیم ۱)، رسید برگشت وجه بی‌گروه با دستهٔ سند اصلی (تصمیم ۲)، مبلغ غیرعددی ۰ با
 *   پرچم (تصمیم ۴، B3: WebView کل «مانده حساب» را «۰ ریال» می‌کند). سرگروه همهٔ سهم‌ها، معین سهم‌های به نام خودش و
 *   زیرحساب‌های مستقیم، تفصیلی سهم‌های به نام خودش.
 * - گروه‌های دیگر (بانک، صندوق، شخص، دارایی، بدهی، سرمایه) — **تصمیم مالک ۲۰۲۶-۱۲-۱۷ (B21):** «مانده حساب» گردش علامت‌دار
 *   همان حساب در بازه است (ورودی منهای خروجی، یعنی تغییر ماندهٔ دفترکل قفل‌شده [LedgerStep] با زمینهٔ همان حساب؛ سرگروه =
 *   جمع سرفصل‌های ریشهٔ گروه، پس انتقال میان دو بانک ۰ است). چک لغوشده، چک وصول‌نشده، کارمزد و قلم‌های سند مرکب همان
 *   قاعدهٔ دفترکل‌اند؛ مبلغ غیرعددی ۰ با پرچم. WebView جمع ناخالص همهٔ مبلغ‌های سند لمس‌کننده را بی‌علامت می‌گیرد (برداشت و
 *   واریز هر دو مثبت، چک لغوشده کامل؛ [webViewGrossParts]).
 *
 * **تفکیک ([shares])** به سرفصل ریشه (سرگروه)، زیرحساب/«مستقیم (X)» (معین) یا عنوان سند (تفصیلی)؛ فقط از سهم‌های همین انتخاب
 * (B18: WebView برای سند مرکب همهٔ قلم‌های مقصد را در تفکیک می‌آورد، مثلاً قلم شخص «علی» ۵۰۰٬۰۰۰ در «کل هزینه‌ها» که در جمع
 * نیست). دونات وقتی جمع ≤ ۰ است رسم نمی‌شود (تصمیم ۷) و با سهم مثبت و منفی پیام «تعدیلات اصلاحی» می‌آید (مثل WebView)؛
 * ستون‌های «مقایسه جزیی» فقط سهم‌های مثبت (تصمیم ۷).
 */
object FinancialSummaryRules {
    const val OTHER_HEADINGS = "سایر سرفصل‌ها"
    private val SIDE_GROUPS = setOf("expense", "income")

    /** برچسب گروه‌ها (`dN[...].label`) به ترتیب زبانه‌ها (`sl`). */
    val GROUP_LABELS: List<Pair<String, String>> = listOf(
        "expense" to "هزینه‌ها", "income" to "درآمدها", "bank" to "بانک‌ها", "cash" to "صندوق‌ها",
        "person" to "اشخاص", "asset" to "دارایی‌ها", "liability" to "بدهی‌ها", "equity" to "سرمایه",
    )

    fun groupLabel(groupId: String): String = GROUP_LABELS.firstOrNull { it.first == groupId }?.second ?: groupId

    /** انتخاب «گزارش تجمیعی کل X». */
    fun topGroup(groupId: String): FinancialSummarySelection =
        FinancialSummarySelection(FinancialSummarySelectionKind.TOP_GROUP, groupId, "کل ${groupLabel(groupId)}")

    // ── بازه ──

    private fun pad2(value: Int) = value.toString().padStart(2, '0')

    private fun monthEnd(y: Int, m: Int) = "$y/${pad2(m)}/${pad2(ReportCalendar.daysInMonth(y, m))}"

    private fun daysBetween(start: String, end: String, today: String): Int {
        var n = 1
        var d = start
        while (d < end && n < 40000) { d = ReportCalendar.shift(d, 1, today); n++ }
        return if (end < start) 1 else n
    }

    /** بازهٔ گزینهٔ [kind] برای امروز [today] (`yyyy/MM/dd`)؛ [customStart]/[customEnd] خالی یعنی اول امسال/امروز. */
    fun period(kind: FinancialSummaryPeriodKind, today: String, customStart: String = "", customEnd: String = ""): FinancialSummaryPeriod {
        val t = ReportCalendar.dateKey(today)
        val p = t.split('/')
        val y = ReportCalendar.parseInt(p.getOrNull(0)) ?: 1405
        val m = ReportCalendar.parseInt(p.getOrNull(1)) ?: 6
        fun shift(date: String, days: Int) = ReportCalendar.shift(date, days, t)
        fun monthYear(month: Int, year: Int) = "${ReportCalendar.monthName(month)} ${ReportCalendar.fa(year)}"
        fun yearDays(year: Int) = 365 + ReportCalendar.daysInMonth(year, 12) - 29
        return when (kind) {
            FinancialSummaryPeriodKind.TODAY ->
                FinancialSummaryPeriod(kind, t, t, kind.label, null, null, t, shift(t, -1), shift(t, -1), "دیروز", 1)
            FinancialSummaryPeriodKind.YESTERDAY -> {
                val d = shift(t, -1)
                FinancialSummaryPeriod(kind, d, d, kind.label, null, null, d, shift(t, -2), shift(t, -2), "پریروز", 1)
            }
            FinancialSummaryPeriodKind.THIS_WEEK -> {
                val start = AdvancedPeriodRules.weekStart(t)
                FinancialSummaryPeriod(kind, start, t, kind.label, null, start, null, shift(start, -7), shift(start, -1), "هفته قبل", 7)
            }
            FinancialSummaryPeriodKind.LAST_WEEK -> {
                val start = shift(AdvancedPeriodRules.weekStart(t), -7)
                val end = shift(start, 6)
                FinancialSummaryPeriod(kind, start, end, kind.label, null, start, end, shift(start, -7), shift(start, -1), "دو هفته قبل", 7)
            }
            FinancialSummaryPeriodKind.THIS_MONTH -> {
                val (py, pm) = if (m - 1 < 1) (y - 1) to 12 else y to (m - 1)
                FinancialSummaryPeriod(
                    kind, "$y/${pad2(m)}/01", monthEnd(y, m), kind.label, monthYear(m, y), null, null,
                    "$py/${pad2(pm)}/01", monthEnd(py, pm), "ماه قبل", ReportCalendar.daysInMonth(y, m),
                )
            }
            FinancialSummaryPeriodKind.LAST_MONTH -> {
                val (ly, lm) = if (m - 1 < 1) (y - 1) to 12 else y to (m - 1)
                val (py, pm) = if (lm - 1 < 1) (ly - 1) to 12 else ly to (lm - 1)
                FinancialSummaryPeriod(
                    kind, "$ly/${pad2(lm)}/01", monthEnd(ly, lm), kind.label, monthYear(lm, ly), null, null,
                    "$py/${pad2(pm)}/01", monthEnd(py, pm), "دو ماه قبل", ReportCalendar.daysInMonth(ly, lm),
                )
            }
            FinancialSummaryPeriodKind.THIS_YEAR -> FinancialSummaryPeriod(
                kind, "$y/01/01", monthEnd(y, 12), kind.label, "سال ${ReportCalendar.fa(y)}", null, null,
                "${y - 1}/01/01", monthEnd(y - 1, 12), "سال قبل", yearDays(y),
            )
            FinancialSummaryPeriodKind.LAST_YEAR -> FinancialSummaryPeriod(
                kind, "${y - 1}/01/01", monthEnd(y - 1, 12), kind.label, "سال ${ReportCalendar.fa(y - 1)}", null, null,
                "${y - 2}/01/01", monthEnd(y - 2, 12), "دو سال قبل", yearDays(y - 1),
            )
            FinancialSummaryPeriodKind.CUSTOM -> {
                val start = ReportCalendar.dateKey(customStart).ifEmpty { "$y/01/01" }
                val end = ReportCalendar.dateKey(customEnd).ifEmpty { t }
                val days = daysBetween(start, end, t)
                FinancialSummaryPeriod(
                    kind, start, end, kind.label, null, start, end, shift(start, -days), shift(start, -1), "دوره مشابه قبل", days,
                )
            }
        }
    }

    /** بازهٔ WebView «بازه دلخواه» (فقط مستند، B20): همیشه ۳۰ روز و ۳۰ روز پیش از شروع. */
    fun webViewCustomDays(): Int = 30

    // ── سهم اسناد ──

    /** سهم یک سند از انتخاب: [name] کلید سرفصل (نام سهم یا حساب قلم)، [leg] true برای قلم سند مرکب. */
    data class Part(val name: String, val amount: Long, val invalid: Boolean, val leg: Boolean)

    private fun key(value: String?) = JsText.nameKey(value)

    private fun accountOf(selection: FinancialSummarySelection, accounts: List<Account>): Account? {
        val name = key(selection.name)
        return accounts.firstOrNull { selection.accountId != null && it.id == selection.accountId }
            ?: accounts.firstOrNull { key(it.name) == name }
    }

    /** گروهی که سهم‌ها با آن حساب می‌شوند: `expense`/`income` (قاعدهٔ گزارش ساده) یا null (مبلغ خام سند). */
    fun side(selection: FinancialSummarySelection, accounts: List<Account>): String? = when (selection.kind) {
        FinancialSummarySelectionKind.TOP_GROUP -> selection.groupId.takeIf { it in SIDE_GROUPS }
        else -> (accountOf(selection, accounts)?.group ?: selection.groupId).takeIf { it in SIDE_GROUPS }
    }

    /** نام‌های تطبیق (کلید `nameKey`): سرگروه همهٔ حساب‌های گروه، معین خود + زیرحساب‌های مستقیم، تفصیلی خود. */
    fun names(selection: FinancialSummarySelection, accounts: List<Account>): Set<String> = when (selection.kind) {
        FinancialSummarySelectionKind.TOP_GROUP -> accounts.filter { it.group == selection.groupId }.map { key(it.name) }.filter { it.isNotEmpty() }.toSet()
        FinancialSummarySelectionKind.PARENT_CATEGORY -> {
            val account = accountOf(selection, accounts)
            buildSet {
                add(key(selection.name))
                if (account != null) {
                    add(key(account.name))
                    accounts.filter { account.id != null && it.parentId == account.id }.forEach { add(key(it.name)) }
                }
            }
        }
        FinancialSummarySelectionKind.TAFSILI_ACCOUNT -> setOf(key(selection.name))
    }

    /** زمینه‌های دفترکل انتخاب (گروه‌های غیر هزینه/درآمد): سرگروه = سرفصل‌های ریشهٔ گروه، معین/تفصیلی = خود حساب با زیرحساب‌ها. */
    fun movementContexts(selection: FinancialSummarySelection, accounts: List<Account>): List<AccountContext> {
        val all = AccountContext.buildAll(accounts)
        return when (selection.kind) {
            FinancialSummarySelectionKind.TOP_GROUP -> all.filter { c ->
                c.account.group == selection.groupId &&
                    (c.account.parentId == null || accounts.none { it.id == c.account.parentId && it.group == selection.groupId })
            }
            else -> {
                val account = accountOf(selection, accounts) ?: return emptyList()
                all.filter { it.account == account }.take(1)
            }
        }
    }

    /**
     * گردش علامت‌دار [t] روی [contexts] (تصمیم مالک ۲۰۲۶-۱۲-۱۷): سند ساده یک سهم (دستهٔ سند)، سند مرکب یک سهم برای هر قلم
     * منطبق و یکی برای کارمزد؛ مبلغ هر سهم تغییر مانده‌ای است که [LedgerStep] به آن حساب می‌دهد. B156: قلم با شناسهٔ پیوند معتبر فقط
     * به همان سرفصل می‌رسد.
     */
    fun movementParts(t: LedgerDocument, contexts: List<AccountContext>): List<Part> {
        val out = ArrayList<Part>()
        if (t.isCompound) {
            for (context in contexts) {
                for (leg in t.sources) {
                    if (leg.account.isNullOrEmpty() || !context.has(leg.account, leg.accountId)) continue
                    val state = LedgerState(0L)
                    LedgerStep.applySourceLeg(state, context.group, t.isReversal, leg.amount)
                    out += Part(leg.account, state.balance, state.invalid, true)
                }
                for (leg in t.destinations) {
                    if (leg.account.isNullOrEmpty() || !context.has(leg.account, leg.accountId)) continue
                    val state = LedgerState(0L)
                    LedgerStep.applyDestinationLeg(state, context.group, t.isReversal, leg.amount)
                    out += Part(leg.account, state.balance, state.invalid, true)
                }
                val state = LedgerState(0L)
                if (LedgerStep.applyCompoundFee(state, context, t.isReversal, LedgerStep.compoundFeeRef(t), t.feeAmount ?: 0L, LedgerStep.compoundFeeRefId(t))) {
                    out += Part(LedgerStep.compoundFeeRef(t), state.balance, false, true)
                }
            }
            return out.filter { it.amount != 0L || it.invalid }
        }
        var touched = false
        val state = LedgerState(0L)
        for (context in contexts) if (LedgerStep.apply(state, context, t)) touched = true
        if (!touched || (state.balance == 0L && !state.invalid)) return emptyList()
        return listOf(Part(t.category ?: "", state.balance, state.invalid, false))
    }

    /** سهم‌های [t] از [selection]. */
    fun parts(
        t: LedgerDocument,
        selection: FinancialSummarySelection,
        accounts: List<Account>,
        splitter: TransactionSplitter,
        refundSourceCategory: (String) -> String? = { null },
        contexts: List<AccountContext>? = null,
    ): List<Part> {
        val side = side(selection, accounts)
        if (side != null) {
            val all = SimpleReportRules.contributions(t, splitter, side == "expense", refundSourceCategory)
            val legNames = if (t.isCompound) (t.sources + t.destinations).mapNotNull { it.account }.map { SimpleReportRules.rowKey(it, side == "expense") }.toSet() else emptySet()
            val names = if (selection.kind == FinancialSummarySelectionKind.TOP_GROUP) null else names(selection, accounts)
            return all.filter { names == null || key(it.name) in names }
                .map { Part(it.name, it.amount, it.invalidAmount, t.isCompound && it.name in legNames) }
        }
        return movementParts(t, contexts ?: movementContexts(selection, accounts))
    }

    /**
     * سهم WebView برای گروه‌های غیر هزینه/درآمد (`xe` در `U9`؛ فقط مستند، B21): مبلغ خام سند (× −۱ برای سند اصلاحی) وقتی
     * حساب/مقصد/دسته در مجموعهٔ نام‌هاست — برداشت و واریز هر دو مثبت، و چک لغوشده هم کامل؛ سند مرکب: مبلغ قلم‌های منطبق.
     */
    fun webViewGrossParts(t: LedgerDocument, selection: FinancialSummarySelection, accounts: List<Account>): List<Part> {
        val names = names(selection, accounts)
        val sign = if (t.isReversal) -1L else 1L
        if (t.isCompound) {
            return (t.sources + t.destinations).filter { !it.account.isNullOrEmpty() && key(it.account) in names }
                .map { Part(it.account!!, (it.amount ?: 0L) * sign, it.amount == null, true) }
                .filter { it.amount != 0L || it.invalid }
        }
        val touches = key(t.account) in names || key(t.destinationAccount) in names || key(t.category) in names
        if (!touches) return emptyList()
        return listOf(Part(t.category ?: "", (t.amount ?: 0L) * sign, t.amount == null, false))
    }

    /** سهم WebView (`xe` در `U9`؛ فقط مستند، D1/تصمیم ۶): هزینهٔ سرگروه/معین/تفصیلی هزینه = `expense − fee` (بی‌کارمزد). */
    fun webViewExpense(t: LedgerDocument, splitter: TransactionSplitter): Long {
        val s = splitter.split(t, false) { null }
        return s.expense - s.fee
    }

    // ── خلاصه ──

    private fun titleOf(t: LedgerDocument): String {
        val title = t.title?.takeIf { it.isNotEmpty() } ?: t.category?.takeIf { it.isNotEmpty() } ?: "سند مالی"
        return if (!t.category.isNullOrEmpty() && t.category != title) "$title - ${t.category}" else title
    }

    private fun rootName(account: Account, accounts: List<Account>): String {
        var current = account
        val seen = HashSet<LegacyId?>()
        while (current.parentId != null && seen.add(current.id)) {
            current = accounts.firstOrNull { it.id == current.parentId } ?: break
        }
        return current.name ?: ""
    }

    private fun titleKey(t: LedgerDocument): String? =
        t.title?.takeIf { it.isNotEmpty() && !it.startsWith("پرداخت") && !it.startsWith("دریافت") }

    /** کلید سرفصل یک سهم در تفکیک. */
    fun shareName(t: LedgerDocument, part: Part, selection: FinancialSummarySelection, accounts: List<Account>): String {
        val tree = accounts.associateBy { key(it.name) }
        val account = tree[key(part.name)]
        return when (selection.kind) {
            FinancialSummarySelectionKind.TOP_GROUP -> when {
                account != null -> rootName(account, accounts)
                part.leg -> part.name
                !t.category.isNullOrEmpty() && key(t.category) == key(part.name) -> t.category
                else -> OTHER_HEADINGS
            }
            FinancialSummarySelectionKind.PARENT_CATEGORY -> {
                val parent = accountOf(selection, accounts)
                if (account != null && parent != null && account.id != parent.id) account.name ?: part.name
                else if (part.leg) "مستقیم (${parent?.name ?: selection.name})"
                else titleKey(t)?.takeIf { it != t.category } ?: "مستقیم (${parent?.name ?: selection.name})"
            }
            FinancialSummarySelectionKind.TAFSILI_ACCOUNT -> titleKey(t) ?: t.category?.takeIf { it.isNotEmpty() } ?: "ردیف"
        }.ifEmpty { "سایر" }
    }

    /** شمارهٔ سندهایی که سند اصلاحی (`isReversal` با `reversalOfDocNumber`) در [docs] دارند. */
    private fun reversedNumbers(docs: List<ReportDocument>): Set<String> =
        docs.map { it.document }.filter { it.isReversal && it.reversalOfDocNumber != null }.map { it.reversalOfDocNumber!!.text }.toSet()

    private fun inRange(t: LedgerDocument, start: String, end: String): Boolean {
        val k = ReportCalendar.dateKey(t.date)
        return k >= start && k <= end
    }

    /** خلاصهٔ کامل؛ [docs] اسناد دورهٔ قبل تا پایان دورهٔ جاری به ترتیب اصلی. */
    fun summary(
        selection: FinancialSummarySelection,
        period: FinancialSummaryPeriod,
        docs: List<ReportDocument>,
        accounts: List<Account>,
        refundSourceCategory: (String) -> String? = { null },
    ): FinancialSummary {
        val splitter = TransactionSplitter(accounts)
        val sideGroup = side(selection, accounts)
        val contexts = if (sideGroup == null) movementContexts(selection, accounts) else null
        val reversed = reversedNumbers(docs)
        val current = ArrayList<Pair<ReportDocument, List<Part>>>()
        var previousTotal = 0L
        for (d in docs) {
            val t = d.document
            val inCurrent = inRange(t, period.start, period.end)
            val inPrevious = inRange(t, period.previousStart, period.previousEnd)
            if (!inCurrent && !inPrevious) continue
            val parts = parts(t, selection, accounts, splitter, refundSourceCategory, contexts)
            if (parts.isEmpty()) continue
            if (inCurrent) current += d to parts
            if (inPrevious) previousTotal += parts.sumOf { it.amount }
        }
        val sorted = JsArraySort.sorted(current) { a, b -> TodayTransactionRules.compareKeysDesc(a.first.sortKey, b.first.sortKey) }
        val entries = ArrayList<FinancialSummaryEntry>()
        val shareTotals = LinkedHashMap<String, Long>()
        for ((d, parts) in sorted) {
            val t = d.document
            val split = splitter.split(t, false, refundSourceCategory)
            val number = (t.documentNumber ?: t.id)?.text
            val isReversed = !t.isReversal && number != null && number in reversed
            fun entry(title: String, amount: Long, invalid: Boolean) = FinancialSummaryEntry(
                d, title, amount, invalid, t.isReversal, isReversed, t.reversalOfDocNumber?.text,
                isIncome = if (sideGroup == null) amount > 0 else amount >= 0 && (t.type == "income" || split.income > 0),
            )
            if (t.isCompound) {
                for (p in parts) entries += entry(p.name, p.amount, p.invalid)
            } else {
                entries += entry(titleOf(t), parts.sumOf { it.amount }, parts.any { it.invalid })
            }
            for (p in parts) {
                if (p.amount == 0L) continue
                val name = shareName(t, p, selection, accounts)
                shareTotals[name] = (shareTotals[name] ?: 0L) + p.amount
            }
        }
        val total = entries.sumOf { it.amount }
        val shares = shareTotals.entries.filter { it.value != 0L }.mapIndexed { i, (name, amount) ->
            FinancialSummaryShare(name, amount, if (total != 0L) SimpleReportRules.jsRound(amount.toDouble() / total * 100) else 0L, i)
        }.sortedByDescending { kotlin.math.abs(it.amount) }
        val chart = when {
            shares.isEmpty() || total <= 0L -> FinancialSummaryChart.EMPTY
            shares.any { it.amount < 0 } && shares.any { it.amount > 0 } -> FinancialSummaryChart.ADJUSTMENTS
            else -> FinancialSummaryChart.DRAWN
        }
        val bars = shares.filter { it.amount > 0 }.take(8)
        val max = maxOf(bars.maxOfOrNull { it.amount } ?: 1L, 1L)
        val heights = bars.map { maxOf(SimpleReportRules.jsRound(it.amount.toDouble() / max * 100), 4L) }
        val axis = listOf(max, SimpleReportRules.jsRound(max * 0.75), SimpleReportRules.jsRound(max * 0.5), SimpleReportRules.jsRound(max * 0.25))
        val change = when {
            previousTotal > 0 -> SimpleReportRules.jsRound((total - previousTotal).toDouble() / previousTotal * 100)
            total > 0 -> 100L
            else -> 0L
        }
        return FinancialSummary(
            selection = selection, period = period, total = total, previousTotal = previousTotal, difference = total - previousTotal,
            changePercent = change, averageDaily = SimpleReportRules.jsRound(total.toDouble() / maxOf(period.daysCount, 1)),
            entries = entries, shares = shares, chart = chart, bars = bars, barHeights = heights, axis = axis,
            invalidAmountCount = entries.count { it.invalidAmount },
        )
    }

    private fun clean(value: String?) = (value ?: "").replace(Regex("\\s+"), " ").trim()

    /**
     * نشان ردیف صورتحساب (لایهٔ 188): حساب منطبق با نام قلم پیش از «•»، سپس با هر بخش عنوان (جداشده با «•/·» یا « - »)
     * از آخر، سپس بلندترین نام حساب (بیش از ۲ حرف) درون عنوان؛ شکلک = `picture`، وگرنه 🏦 بانک، 💵 صندوق، 💰 درآمد، 🧾 هر
     * حساب دیگر و 📄 بی‌حساب. خروجی ممکن است نشانی تصویر (`https:`/`data:image/`) باشد.
     */
    fun entryMark(title: String, accounts: List<Account>): String {
        val raw = clean(title)
        fun find(name: String) = accounts.firstOrNull { clean(it.name).lowercase() == name.lowercase() }
        val separator = raw.indexOf('•')
        val compound = if (separator > -1) clean(raw.substring(0, separator)) else ""
        var account = compound.takeIf { it.isNotEmpty() }?.let(::find)
        if (account == null) {
            val candidates = raw.split(Regex("\\s*[•·]\\s*|\\s+[-–—]\\s+")).map(::clean).filter { it.isNotEmpty() }.reversed() + raw
            account = candidates.firstNotNullOfOrNull(::find)
        }
        if (account == null) {
            account = accounts.filter { clean(it.name).length > 2 && raw.lowercase().contains(clean(it.name).lowercase()) }
                .maxByOrNull { clean(it.name).length }
        }
        val picture = clean(account?.picture)
        if (picture.isNotEmpty()) return picture
        return when {
            account == null -> "📄"
            account.group == "bank" -> "🏦"
            account.group == "cash" -> "💵"
            account.group == "income" -> "💰"
            else -> "🧾"
        }
    }

    /** درصد برش دونات با یک رقم اعشار و «/» (`(Se*100).toFixed(1).replace(".","/")`). */
    fun slicePercent(share: FinancialSummaryShare, total: Long): String {
        if (total == 0L) return "۰/۰"
        val v = java.math.BigDecimal(share.amount * 100.0 / total).setScale(1, java.math.RoundingMode.HALF_UP).toPlainString()
        return ReportCalendar.fa(v.replace('.', '/'))
    }

    /** از سهم «X» در سرگروه به معین X (`Y` در `U9`)؛ null وقتی X سرفصل نیست. */
    fun drillTo(name: String, selection: FinancialSummarySelection, accounts: List<Account>): FinancialSummarySelection? {
        if (selection.kind != FinancialSummarySelectionKind.TOP_GROUP) return null
        val n = key(name)
        val account = accounts.firstOrNull { key(it.name) == n && it.parentId == null } ?: accounts.firstOrNull { key(it.name) == n } ?: return null
        return FinancialSummarySelection(FinancialSummarySelectionKind.PARENT_CATEGORY, account.group ?: selection.groupId, account.name ?: name, account.id)
    }

    /** «بازگشت به کل هزینه/درآمد» از معین (`l({type:"top_group", name:"کل هزینه"})`). */
    fun backToTop(selection: FinancialSummarySelection): FinancialSummarySelection {
        val expense = selection.groupId == "expense"
        return FinancialSummarySelection(FinancialSummarySelectionKind.TOP_GROUP, if (expense) "expense" else "income", if (expense) "کل هزینه" else "کل درآمد")
    }
}

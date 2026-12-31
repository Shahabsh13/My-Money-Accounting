package com.maymoney.app.domain.usecase.reports.advanced

import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.AccountBalance
import com.maymoney.app.domain.model.ExpenseIncomeBreakdown
import com.maymoney.app.domain.model.ExpenseIncomeCategory
import com.maymoney.app.domain.model.ExpenseIncomeDay
import com.maymoney.app.domain.model.ExpenseIncomeDayRow
import com.maymoney.app.domain.model.ExpenseIncomeMonth
import com.maymoney.app.domain.model.ExpenseIncomeReport
import com.maymoney.app.domain.model.ExpenseIncomeRowSign
import com.maymoney.app.domain.model.ExpenseIncomeSource
import com.maymoney.app.domain.model.ExpenseIncomeTotals
import com.maymoney.app.domain.model.LedgerDocument
import com.maymoney.app.domain.model.LedgerLeg
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.ReportDocument
import com.maymoney.app.domain.usecase.home.JsArraySort
import com.maymoney.app.domain.usecase.home.TodayTransactionRules
import com.maymoney.app.domain.usecase.ledger.JsText
import com.maymoney.app.domain.usecase.ledger.LedgerBalanceCalculator
import com.maymoney.app.domain.usecase.ledger.LedgerStep
import com.maymoney.app.domain.usecase.ledger.TransactionSplit
import com.maymoney.app.domain.usecase.ledger.TransactionSplitter
import com.maymoney.app.domain.usecase.reports.ReportCalendar
import com.maymoney.app.domain.usecase.reports.SimpleReportRules

/**
 * «گزارش هزینه و درآمد» (`V9` در `067-inline.js` با لایه‌های DOM 162/164/166/190، بند 9-4)، فقط-خواندنی.
 *
 * - **ماه:** اسنادی که کلید تاریخشان با `yyyy/MM` شروع می‌شود؛ طول ماه از تقویم (`rn`).
 * - **جمع‌ها:** `Cs` هسته = [TransactionSplitter] (کارمزد بانکی در هزینه، همان عدد گزارش ساده و «خلاصه گزارش مالی»، تصمیم ۶؛
 *   چک لغوشده با `LedgerStep.isCanceledCheck`، تصمیم ۱؛ رسید برگشت وجه بی‌گروه با دستهٔ سند اصلی، تصمیم ۲). **B3:** در WebView یک
 *   مبلغ غیرعددی کل هزینهٔ ماه، تراز و متوسط را «۰ ریال / کسری دوره» و ستون‌ها را بی‌ارتفاع می‌کند؛ Native سند را ۰ می‌شمارد و
 *   پرچم می‌زند (تصمیم ۴).
 * - **ستون‌های ۳ ماهه:** `round(v / max × 100)` با بیشینهٔ شش عدد (کمینه ۱) و کمینهٔ نمایش ۶٪ برای مقدار مثبت؛ مقدار ≤ ۰
 *   ستون ندارد (تصمیم ۷).
 * - **روزها ([days]):** همهٔ اسناد ماه به ترتیب تاریخ نزولی و درون هر روز `Qr` نزولی؛ «جمع روز» = درآمد − هزینه. ردیف‌ها همان
 *   `V9` با متن لایهٔ 166 (عنوان قلم، «از: …/به: …»، شکلک سرفصل) و ادغام نام بانک لایهٔ 190. **اصلاح B26:** چک لغوشده
 *   (`isCanceledCheck`) در WebView وقتی کارمزد ندارد مبلغ کامل اصل چک را نشان می‌دهد («سند 18» −۳٬۰۰۰٬۰۰۰ و «چک مسترد»
 *   −۸۰۰٬۰۰۰ در روزی با «جمع روز ۰»)، و وقتی کارمزد دارد فقط کارمزد را («چک لغوشده» −۱٬۰۰۰)؛ Native همیشه مبلغ شمرده‌شده (کارمزد
 *   یا ۰) را نشان می‌دهد.
 * - **دسته‌ها ([breakdown]) — اصلاح B25:** WebView سهم سندها را با `Cs` فقط وقتی هزینه/درآمد مثبت است می‌شمارد و قلم‌های سند
 *   مرکب را با مبلغ خام: رسید برگشت وجه، سند اصلاحی و کارمزد سند مرکب از ردیف‌ها بیرون می‌مانند و جمع ردیف‌ها با جمع ماه نمی‌خواند
 *   (آذر ۱۴۰۵: ۲۶٬۷۲۱٬۰۰۰ در برابر ۲۵٬۸۲۵٬۰۰۰، جمع درصدها ۱۰۳٫۵٪؛ «حمل و نقل» ۶۰۰٬۰۰۰ با آنکه برگشت خورده). Native سهم‌ها را از
 *   همان قاعدهٔ جمع می‌گیرد ([SimpleReportRules.contributions]، مثل B18 در 9-3: کارمزدها زیر «کارمزد بانکی») و به سرفصل ریشه
 *   می‌برد؛ فقط سهم‌های مثبت ردیف می‌شوند (تصمیم ۷). نام تفصیلی‌ها همان `V9`: زیرحساب مستقیم، نام حساب قلم، دستهٔ سند، عنوان سند
 *   یا «سایر تفصیلی».
 * - **تصمیم‌های مالک ۲۰۲۶-۱۲-۱۸ (فقط Native):** B29 برگشت وجه/اصلاحی درون دسته ردیف منفی و جمع/مخرج درصد خالص (دونات و
 *   نوار سهم ≤ ۰ را رسم نمی‌کنند، تصمیم ۷)؛ B30 قلم بانک/صندوق سند درآمد مرکب «+» و انتقال میان حساب‌های خود [ExpenseIncomeRowSign.NEUTRAL]
 *   (بیرون از «جمع روز» مثل قبل)؛ B31 سهم مستقیم روی خود سرفصل «مستقیم (X)». رفتار قبلی: [webViewDrill] و [webViewDays].
 * - **منابع مالی ([sources]):** گردش دفترکل قفل‌شدهٔ همان ماه برای هر بانک/صندوق (`Nr` = [LedgerBalanceCalculator]).
 */
object ExpenseIncomeRules {
    const val OTHER_EXPENSE = "سایر هزینه‌ها"
    const val OTHER_INCOME = "سایر درآمدها"
    const val OTHER_TAFSILI = "سایر تفصیلی"
    const val NO_ACCOUNT = "حساب ثبت نشده"
    private val MONEY_GROUPS = setOf("bank", "cash")

    /** رنگ‌های `Sx` به ترتیب. */
    val COLORS: List<String> = listOf(
        "#10b981", "#06b6d4", "#f59e0b", "#ec4899", "#8b5cf6", "#3b82f6", "#14b8a6", "#f97316", "#84cc16", "#6366f1",
    )

    private fun clean(value: String?) = (value ?: "").replace(Regex("\\s+"), " ").trim()
    private fun key(value: String?) = JsText.nameKey(value)

    /**
     * N25 (B204): جست‌وجوی سرفصل با جدول درهم به‌جای پیمایش خطی همهٔ سرفصل‌ها در هر سند/قلم/ردیف. فقط درون [report] (یک لیست ثابت)
     * فعال است ([scoped])؛ هر تابع همان «اولین سرفصل منطبق به ترتیب لیست» قبلی را برمی‌گرداند (نقشه‌ها اولین اندیس را نگه می‌دارند).
     * بیرون از [report] (آزمون‌ها، فراخوانی مستقیم) همان پیمایش خطی پیشین اجرا می‌شود.
     */
    private class AccountIndex(val accounts: List<Account>) {
        private val nameLower = HashMap<String, Int>()
        private val idText = HashMap<String, Int>()
        private val byId = HashMap<LegacyId, Int>()
        private val side = HashMap<String, Int>()
        private val anyKey = HashMap<String, Int>()
        private val pic = HashMap<String, Int>()
        private val picRoot = HashMap<String, Int>()

        init {
            accounts.forEachIndexed { i, a ->
                val lower = clean(a.name).lowercase()
                nameLower.putIfAbsent(lower, i)
                a.id?.let { id -> idText.putIfAbsent(id.text, i); byId.putIfAbsent(id, i) }
                val k = key(a.name)
                side.putIfAbsent("${a.group}\u0000$k", i)
                anyKey.putIfAbsent(k, i)
                val pk = "${a.group}\u0000$lower"
                pic.putIfAbsent(pk, i)
                if (a.parentId == null) picRoot.putIfAbsent(pk, i)
            }
        }

        fun accountFor(value: String, id: String, numeric: Boolean): Account? {
            val a = nameLower[value.lowercase()] ?: Int.MAX_VALUE
            val b = if (numeric) idText[id] ?: Int.MAX_VALUE else Int.MAX_VALUE
            val i = minOf(a, b)
            return if (i == Int.MAX_VALUE) null else accounts[i]
        }

        fun byId(id: LegacyId?): Account? = id?.let { byId[it] }?.let { accounts[it] }

        fun side(group: String, k: String): Account? = side["$group\u0000$k"]?.let { accounts[it] }

        fun anyKey(k: String): Account? = anyKey[k]?.let { accounts[it] }

        fun picture(group: String, name: String): Account? {
            val pk = "$group\u0000${clean(name).lowercase()}"
            return (picRoot[pk] ?: pic[pk])?.let { accounts[it] }
        }
    }

    private val activeIndex = ThreadLocal<AccountIndex?>()

    private fun indexFor(accounts: List<Account>): AccountIndex? = activeIndex.get()?.takeIf { it.accounts === accounts }

    private inline fun <T> scoped(accounts: List<Account>, block: () -> T): T {
        val previous = activeIndex.get()
        activeIndex.set(AccountIndex(accounts))
        try { return block() } finally { activeIndex.set(previous) }
    }

    // ── ماه ──

    fun month(year: Int, month: Int): ExpenseIncomeMonth = ExpenseIncomeMonth(year, month, ReportCalendar.daysInMonth(year, month))

    /** ماه امروز [today] (`St(Rt())`؛ پیش‌فرض WebView ۱۴۰۵/۶). */
    fun monthOf(today: String): ExpenseIncomeMonth {
        val p = ReportCalendar.dateKey(today).split('/')
        return month(ReportCalendar.parseInt(p.getOrNull(0)) ?: 1405, ReportCalendar.parseInt(p.getOrNull(1)) ?: 6)
    }

    /** ماه [offset] ماه بعد از [m] (منفی = قبل)، با گذر از مرز سال (`W`/`ce`). */
    fun shift(m: ExpenseIncomeMonth, offset: Int): ExpenseIncomeMonth {
        val index = m.year * 12 + (m.month - 1) + offset
        return month(Math.floorDiv(index, 12), Math.floorMod(index, 12) + 1)
    }

    /** «آذر ۱۴۰۵» (`us(y) || "ماه y"` و `te(g)`). */
    fun label(m: ExpenseIncomeMonth): String = "${ReportCalendar.monthName(m.month).ifEmpty { "ماه ${m.month}" }} ${ReportCalendar.fa(m.year)}"

    fun inMonth(t: LedgerDocument, m: ExpenseIncomeMonth): Boolean = !t.date.isNullOrEmpty() && ReportCalendar.dateKey(t.date).startsWith(m.key)

    // ── جمع‌ها ──

    private fun split(t: LedgerDocument, splitter: TransactionSplitter, refund: (String) -> String?): TransactionSplit =
        splitter.split(t, t.amount == null, refund)

    fun totals(docs: List<LedgerDocument>, splitter: TransactionSplitter, refund: (String) -> String?): ExpenseIncomeTotals {
        var income = 0L
        var expense = 0L
        var invalid = 0
        for (t in docs) {
            val s = split(t, splitter, refund)
            income += s.income
            expense += s.expense
            if (s.invalid) invalid++
        }
        return ExpenseIncomeTotals(income, expense, docs.size, invalid)
    }

    /** ارتفاع درصد ستون (`Math.max(round(v/max*100), v > 0 ? 6 : 0)`)؛ مقدار ≤ ۰ ستون ندارد (تصمیم ۷). */
    fun barHeight(value: Long, max: Long): Int =
        if (value <= 0L) 0 else maxOf(SimpleReportRules.jsRound(value.toDouble() / max * 100).toInt(), 6)

    // ── متن ردیف‌های روز (لایه‌های 166 و 190) ──

    /** فیلدهای `extraJson` حساب (bankName، customTitle، accountNumber، icon، emoji). */
    fun interface AccountText {
        fun text(account: Account, key: String): String?
    }

    /** `accountFor` لایهٔ 166: نام (بی‌حساسیت به حروف) یا شناسهٔ عددی. */
    fun accountFor(reference: String?, accounts: List<Account>): Account? {
        val value = clean(reference)
        if (value.isEmpty()) return null
        val id = ReportCalendar.dateKey(value)
        indexFor(accounts)?.let { return it.accountFor(value, id, id.all { c -> c.isDigit() } && id.isNotEmpty()) }
        return accounts.firstOrNull { a ->
            clean(a.name).lowercase() == value.lowercase() || (id.all { it.isDigit() } && id.isNotEmpty() && a.id?.text == id)
        }
    }

    /** `accountName` لایهٔ 166: بانک = «bankName • عنوان»؛ دیگر = نام حساب. */
    fun accountName(reference: String?, accounts: List<Account>, extra: AccountText): String {
        val value = clean(reference)
        val account = accountFor(value, accounts) ?: return value
        if (account.group == "bank") {
            val bank = clean(extra.text(account, "bankName") ?: account.name)
            val title = clean(extra.text(account, "customTitle") ?: if (clean(account.name) != bank) account.name else "")
            return listOf(bank, if (title.isNotEmpty() && title != bank) title else "").filter { it.isNotEmpty() }.joinToString(" • ")
        }
        return clean(account.name).ifEmpty { value }
    }

    private fun direction(type: String?) = if (type == "income") "به: " else "از: "

    /** `counterpartText` لایهٔ 166 (سند غیرمرکب). */
    fun counterpart(t: LedgerDocument, accounts: List<Account>, extra: AccountText): String {
        if (t.type == "transfer") {
            val source = accountName(t.account, accounts, extra)
            val destination = accountName(t.destinationAccount, accounts, extra)
            return if (source.isNotEmpty() && destination.isNotEmpty()) "از: $source • به: $destination" else "اطلاعات انتقال ثبت نشده"
        }
        val reference = t.account?.takeIf { it.isNotEmpty() } ?: t.destinationAccount?.takeIf { it.isNotEmpty() }
        return if (reference != null) direction(t.type) + accountName(reference, accounts, extra) else ""
    }

    /** `fallbackCounterpart` لایهٔ 166 روی خط React («دسته • حساب • سند #N»). */
    fun fallbackCounterpart(t: LedgerDocument, title: String): String {
        val parts = listOf(clean(t.category).ifEmpty { "سایر" }, clean(t.account)).filter { it.isNotEmpty() }
        val candidates = parts.filter { it.lowercase() != clean(title).lowercase() }
        val dir = when (t.type) {
            "income" -> "به: "
            "expense" -> "از: "
            else -> ""
        }
        return if (candidates.isNotEmpty()) dir + candidates.last() else NO_ACCOUNT
    }

    /** `oppositeText` لایهٔ 166 (قلم سند مرکب). */
    fun opposite(legs: List<LedgerLeg>, current: String, type: String?, accounts: List<Account>, extra: AccountText): String {
        val names = LinkedHashSet<String>()
        for (leg in legs) {
            val name = accountName(leg.account, accounts, extra)
            if (name.isNotEmpty() && name.lowercase() != clean(current).lowercase()) names += name
        }
        return direction(type) + if (names.isEmpty()) NO_ACCOUNT else names.joinToString("، ")
    }

    private fun normalize(value: String): String {
        val out = StringBuilder()
        for (c in clean(value)) {
            out.append(
                when (c) {
                    in '۰'..'۹' -> '0' + (c - '۰')
                    in '٠'..'٩' -> '0' + (c - '٠')
                    'ي', 'ى' -> 'ی'
                    'ك' -> 'ک'
                    '‐', '‑', '‒', '–', '—', '−' -> '-'
                    else -> c
                },
            )
        }
        return out.toString().replace(Regex("[\u200c\u200f\u202a-\u202e]"), "").replace(Regex("\\s+"), " ").lowercase()
    }

    /** نام‌های بانک لایهٔ 190: کلیدهای لوگوی رسمی + `bankName || name` حساب‌های بانکی، بی «بانک»، بلندترین اول. */
    fun bankNames(logoKeys: List<String>, accounts: List<Account>, extra: AccountText): List<String> {
        val names = logoKeys + accounts.filter { it.group == "bank" }.map { extra.text(it, "bankName") ?: it.name ?: "" }
        return names.map { normalize(it).replace(Regex("^بانک\\s*"), "") }.filter { it.isNotEmpty() }.distinct().sortedByDescending { it.length }
    }

    private fun bankKey(value: String, names: List<String>): String {
        val text = normalize(value).replace(Regex("^(?:از|به)\\s*[:：]?\\s*"), "").replace(Regex("بانک\\s*"), "")
        for (name in names) {
            val index = text.indexOf(name)
            if (index < 0) continue
            val before = text.substring(0, index)
            val after = text.substring(index + name.length)
            if ((before.isEmpty() || before.last() == ' ' || before.last() == '-') && (after.isEmpty() || after.first() == ' ' || after.first() == '-')) return name
        }
        return ""
    }

    /** `dedupeLine` لایهٔ 190: دو بخش پیاپی «•» با یک بانک یکی می‌شوند (بلندتر می‌ماند، پیشوند «از:» حفظ می‌شود). */
    fun dedupeBankLine(line: String, names: List<String>): String {
        val parts = line.split(Regex("\\s*[•·]\\s*")).map(::clean).filter { it.isNotEmpty() }.toMutableList()
        if (parts.size < 2) return line
        var changed = false
        var i = 0
        while (i < parts.size - 1) {
            val left = bankKey(parts[i], names)
            val right = bankKey(parts[i + 1], names)
            if (left.isEmpty() || left != right) { i++; continue }
            val from = Regex("^از\\s*[:：]?\\s*")
            val prefix = from.find(parts[i])?.value ?: from.find(parts[i + 1])?.value ?: ""
            val label = (if (parts[i].length >= parts[i + 1].length) parts[i] else parts[i + 1]).replace(from, "")
            parts[i] = if (prefix.isNotEmpty()) prefix + label else label
            parts.removeAt(i + 1)
            changed = true
            if (i > 0) i--
        }
        return if (changed) parts.joinToString(" • ") else line
    }

    private fun picture(account: Account?, extra: AccountText): String =
        clean(account?.picture?.takeIf { it.isNotEmpty() } ?: account?.let { extra.text(it, "icon") ?: extra.text(it, "emoji") })

    private fun rowAccount(title: String, t: LedgerDocument, accounts: List<Account>): Account? =
        accountFor(title, accounts) ?: accountFor(t.category, accounts) ?: accountFor(t.title, accounts)

    /** شمارهٔ سندهایی که در [docs] سند اصلاحی دارند (`reversedByDocNumber` یا `isReversal` با `reversalOfDocNumber`). */
    fun reversedNumbers(docs: List<LedgerDocument>): Set<String> =
        docs.filter { it.isReversal && it.reversalOfDocNumber != null }.map { it.reversalOfDocNumber!!.text }.toSet()

    /** ردیف‌های یک سند در فهرست روزها. */
    fun rows(
        t: LedgerDocument,
        s: TransactionSplit,
        splitter: TransactionSplitter,
        reversed: Set<String>,
        accounts: List<Account>,
        extra: AccountText,
        bankNames: List<String>,
        webView: Boolean = false,
    ): List<ExpenseIncomeDayRow> {
        fun icon(title: String, fallback: String): Pair<String, String> {
            val account = rowAccount(title, t, accounts)
            val pic = picture(account, extra)
            return (pic.ifEmpty { fallback }) to (clean(account?.name).ifEmpty { "تراکنش مالی" })
        }
        if (t.isCompound) {
            val out = ArrayList<ExpenseIncomeDayRow>()
            for (leg in t.destinations) {
                val name = accountName(leg.account, accounts, extra)
                // B30 / تصمیم مالک ۲۰۲۶-۱۲-۱۸: قلم بانک/صندوق سند درآمد مرکب پول ورودی است (سبز «+»)؛ WebView آن را هزینه «-» نشان می‌دهد.
                val moneyIn = !webView && t.type == "income" && splitter.groupOf(leg.account ?: "", leg.accountId) in MONEY_GROUPS
                val (ic, label) = icon(name, if (moneyIn) "💰" else "💸")
                out += ExpenseIncomeDayRow(
                    t.position, ic, label, name, opposite(t.sources, name, t.type, accounts, extra), kotlin.math.abs(leg.amount ?: 0L),
                    if (moneyIn) ExpenseIncomeRowSign.PLUS else ExpenseIncomeRowSign.MINUS, reversed = false, invalidAmount = leg.amount == null, leg = true,
                )
            }
            for (leg in t.sources) {
                if (splitter.groupOf(leg.account ?: "", leg.accountId) != "income") continue
                val name = accountName(leg.account, accounts, extra)
                val (ic, label) = icon(name, "💰")
                out += ExpenseIncomeDayRow(
                    t.position, ic, label, name, opposite(t.destinations, name, t.type, accounts, extra), kotlin.math.abs(leg.amount ?: 0L),
                    ExpenseIncomeRowSign.PLUS, reversed = false, invalidAmount = leg.amount == null, leg = true,
                )
            }
            return out
        }
        val reversal = t.isReversal
        val number = (t.documentNumber ?: t.id)?.text
        val isReversed = !reversal && number != null && number in reversed
        val isExpense = !reversal && (t.type == "expense" || s.expense > 0)
        val isIncome = !reversal && (t.type == "income" || s.income > 0)
        val canceled = LedgerStep.isCanceledCheck(t.hasCheck, t.checkStatus, t.checkDebtCanceled)
        val counted = if (s.expense != 0L) s.expense else s.income
        // B26: چک لغوشده فقط مبلغ شمرده‌شده (کارمزد یا ۰)، نه اصل چک وقتی کارمزد ندارد.
        val amount = kotlin.math.abs(if (counted != 0L || canceled) counted else (t.amount ?: 0L))
        val title = clean(t.title).ifEmpty { "سند مالی" }
        val (ic, label) = icon(title, if (reversal) "↩️" else if (isExpense) "💸" else if (isIncome) "💰" else "🔄")
        val line = counterpart(t, accounts, extra).ifEmpty { fallbackCounterpart(t, title) }
        // B30 / تصمیم مالک ۲۰۲۶-۱۲-۱۸: انتقال میان حساب‌های خود کاربر (بی هزینه/درآمد شمرده‌شده) خنثی است؛ WebView سبز «+».
        val neutral = !webView && !reversal && t.type == "transfer" && s.income == 0L && s.expense == 0L
        return listOf(
            ExpenseIncomeDayRow(
                t.position, ic, label, title, dedupeBankLine(line, bankNames), amount,
                if (reversal) ExpenseIncomeRowSign.CORRECTION else if (isExpense) ExpenseIncomeRowSign.MINUS
                else if (neutral) ExpenseIncomeRowSign.NEUTRAL else ExpenseIncomeRowSign.PLUS,
                reversed = isReversed, invalidAmount = s.invalid, leg = false,
            ),
        )
    }

    /** `groupedDaysList`: روزها به ترتیب تاریخ نزولی، ردیف‌ها `Qr` نزولی. */
    fun days(
        monthDocs: List<ReportDocument>,
        windowDocs: List<LedgerDocument>,
        splitter: TransactionSplitter,
        refund: (String) -> String?,
        accounts: List<Account>,
        extra: AccountText,
        logoKeys: List<String>,
        webView: Boolean = false,
    ): List<ExpenseIncomeDay> {
        val reversed = reversedNumbers(windowDocs)
        val names = bankNames(logoKeys, accounts, extra)
        val groups = LinkedHashMap<String, MutableList<ReportDocument>>()
        for (d in monthDocs) groups.getOrPut(ReportCalendar.dateKey(d.document.date)) { ArrayList() } += d
        return groups.entries.sortedByDescending { it.key }.map { (date, list) ->
            var income = 0L
            var expense = 0L
            val sorted = JsArraySort.sorted(list) { a, b -> TodayTransactionRules.compareKeysDesc(a.sortKey, b.sortKey) }
            val rows = sorted.flatMap { d ->
                val s = split(d.document, splitter, refund)
                income += s.income
                expense += s.expense
                rows(d.document, s, splitter, reversed, accounts, extra, names, webView)
            }
            ExpenseIncomeDay(date, income, expense, list.size, rows)
        }
    }

    // ── دسته‌ها ──

    private fun rootOf(account: Account, accounts: List<Account>): Account {
        var current = account
        val seen = HashSet<String?>()
        while (current.parentId != null && seen.add(current.id?.text)) {
            val index = indexFor(accounts)
            current = (if (index != null) index.byId(current.parentId) else accounts.firstOrNull { it.id == current.parentId }) ?: break
        }
        return current
    }

    private fun sideAccount(name: String?, group: String, accounts: List<Account>): Account? {
        val k = key(name)
        if (k.isEmpty()) return null
        indexFor(accounts)?.let { return it.side(group, k) }
        return accounts.firstOrNull { it.group == group && key(it.name) == k }
    }

    /** یک سهم سند در یک طرف: نام سرفصل ریشه، نام تفصیلی (`$e` در `V9`) و مبلغ. */
    data class Share(val root: String, val tafsili: String, val amount: Long, val invalid: Boolean)

    /** سهم‌های [t] در طرف [expenseSide] با سرفصل ریشه و نام تفصیلی. */
    fun shares(
        t: LedgerDocument,
        splitter: TransactionSplitter,
        expenseSide: Boolean,
        refund: (String) -> String?,
        accounts: List<Account>,
        webView: Boolean = false,
    ): List<Share> {
        val group = if (expenseSide) "expense" else "income"
        val other = if (expenseSide) OTHER_EXPENSE else OTHER_INCOME
        val all = SimpleReportRules.contributions(t, splitter, expenseSide, refund)
        val legNames = if (t.isCompound) {
            (if (expenseSide) (if (t.isReversal) t.sources else t.destinations) else (if (t.isReversal) t.destinations else t.sources))
                .mapNotNull { it.account }.map { SimpleReportRules.rowKey(it, expenseSide) }.toSet()
        } else emptySet()
        return all.map { c ->
            val leg = c.name in legNames
            val account = sideAccount(c.name, group, accounts)
            val root = when {
                account != null -> rootOf(account, accounts).name ?: c.name
                leg -> c.name
                !t.category.isNullOrBlank() && clean(t.category) == c.name -> c.name
                else -> other
            }
            val rootAccount = account?.let { rootOf(it, accounts) }
            // B31 / تصمیم مالک ۲۰۲۶-۱۲-۱۸: سهم ثبت‌شده مستقیم روی خود سرفصل «مستقیم (X)» مثل 9-3، نه عنوان سند؛ برگشت/اصلاحی منفی
            // (B29) با عنوان خودش ردیف جدا می‌ماند تا دیده شود.
            val direct = !webView && c.name == root && (leg || account == null || account.id == rootAccount?.id) && (leg || c.amount >= 0L)
            val tafsili = when {
                direct -> "مستقیم ($root)"
                leg -> clean(accountFor(c.name, accounts)?.name).ifEmpty { c.name }
                account != null && rootAccount != null && account.parentId != null && account.parentId == rootAccount.id -> account.name ?: c.name
                c.name != root && account != null -> account.name ?: c.name
                !t.category.isNullOrBlank() && clean(t.category) != root && clean(t.category) == c.name -> clean(t.category)
                !t.title.isNullOrBlank() -> clean(t.title)
                else -> OTHER_TAFSILI
            }
            Share(root, tafsili, c.amount, c.invalidAmount)
        }
    }

    private fun categories(
        totals: LinkedHashMap<String, Pair<Long, Int>>,
        total: Long,
        pictures: (String) -> String?,
        positiveOnly: Boolean,
    ): List<ExpenseIncomeCategory> {
        val positive = totals.entries.filter { if (positiveOnly) it.value.first > 0L else it.value.first != 0L }
        return JsArraySort.sorted(positive) { a, b -> (b.value.first - a.value.first).toDouble() }.mapIndexed { i, (name, v) ->
            ExpenseIncomeCategory(name, v.first, v.second, if (total > 0) v.first.toDouble() / total * 100 else 0.0, i, pictures(name))
        }
    }

    /** تفکیک طرف [expenseSide] برای سرفصل‌های کل ([parent] null) یا تفصیلی‌های [parent]. */
    fun breakdown(
        monthDocs: List<LedgerDocument>,
        splitter: TransactionSplitter,
        expenseSide: Boolean,
        refund: (String) -> String?,
        accounts: List<Account>,
        parent: String?,
        extra: AccountText,
        webView: Boolean = false,
        precomputed: List<List<Share>>? = null,
    ): ExpenseIncomeBreakdown {
        val group = if (expenseSide) "expense" else "income"
        val sums = LinkedHashMap<String, Pair<Long, Int>>()
        var invalid = false
        var total = 0L
        for ((di, t) in monthDocs.withIndex()) {
            // N25 (B204): سهم هر سند به سرفصل کل/پرنت بستگی ندارد؛ [report] آن را یک بار برای همهٔ تفکیک‌ها می‌سازد.
            for (share in precomputed?.get(di) ?: shares(t, splitter, expenseSide, refund, accounts, webView)) {
                if (share.invalid) invalid = true
                if (parent != null && share.root != parent) continue
                val name = if (parent == null) share.root else share.tafsili
                total += share.amount
                if (share.amount == 0L) continue
                val old = sums[name] ?: (0L to 0)
                sums[name] = (old.first + share.amount) to (old.second + 1)
            }
        }
        fun pic(name: String): String? {
            // B31: «مستقیم (X)» تصویر خود سرفصل X را دارد.
            if (!webView && parent != null && name == "مستقیم ($parent)") return pic(parent)
            val index = indexFor(accounts)
            if (index != null) return picture(index.picture(group, name), extra).ifEmpty { null }
            val matches = accounts.filter { it.group == group && clean(it.name).lowercase() == clean(name).lowercase() }
            return picture(matches.firstOrNull { it.parentId == null } ?: matches.firstOrNull(), extra).ifEmpty { null }
        }
        // B29 / تصمیم مالک ۲۰۲۶-۱۲-۱۸: ردیف‌های منفی (برگشت وجه/اصلاحی) هم فهرست می‌شوند و مخرج درصد همیشه جمع خالص است (جمع
        // درصدها ۱۰۰٪). WebView: فقط ردیف‌های مثبت؛ مخرج سرفصل‌های کل = جمع ماه (`R`)، تفصیلی‌ها = جمع ردیف‌های مثبت (`pe`).
        val denominator = if (parent == null || !webView) total else sums.values.filter { it.first > 0L }.sumOf { it.first }
        return ExpenseIncomeBreakdown(expenseSide, parent, total, categories(sums, denominator, ::pic, positiveOnly = webView), invalid)
    }

    // ── منابع مالی ──

    /** `logoFor` لایهٔ 164: کلید لوگو (بلندترین اول) که در نام بانک (بی «بانک ») آمده است. */
    fun logoKey(bankName: String, keys: List<String>): String? {
        val text = clean(bankName).replace(Regex("^بانک\\s+"), "")
        return keys.sortedByDescending { it.length }.firstOrNull { text.contains(it) || clean(bankName).contains(it) }
    }

    fun sources(
        monthDocs: List<LedgerDocument>,
        accounts: List<Account>,
        extra: AccountText,
        logoKeys: List<String>,
    ): Pair<List<ExpenseIncomeSource>, List<ExpenseIncomeSource>> {
        val balances = LedgerBalanceCalculator.balancesForAll(accounts, monthDocs)
        val byIndex: List<Pair<Account, AccountBalance>> = accounts.zip(balances)
        fun source(a: Account, b: AccountBalance): ExpenseIncomeSource = if (a.group == "bank") {
            val bank = clean(extra.text(a, "bankName") ?: a.name)
            val title = clean(extra.text(a, "customTitle"))
            val number = clean(extra.text(a, "accountNumber"))
            ExpenseIncomeSource(
                a.name ?: "", "bank", bank + if (title.isNotEmpty()) " • $title" else "",
                if (number.isNotEmpty()) "شماره حساب: $number" else "شماره حساب ثبت نشده", logoKey(bank, logoKeys),
                b.totalDebits, b.totalCredits, b.invalidAmount,
            )
        } else {
            ExpenseIncomeSource(a.name ?: "", "cash", a.name ?: "", "صندوق نقد", null, b.totalDebits, b.totalCredits, b.invalidAmount)
        }
        return byIndex.filter { it.first.group == "bank" }.map { source(it.first, it.second) } to
            byIndex.filter { it.first.group == "cash" }.map { source(it.first, it.second) }
    }

    // ── گزارش ──

    /** گزارش کامل [m]؛ [docs] همهٔ اسناد ماه قبل تا ماه بعد به ترتیب اصلی (بیشتر بی‌اثر است). */
    fun report(
        m: ExpenseIncomeMonth,
        docs: List<ReportDocument>,
        accounts: List<Account>,
        extra: AccountText = AccountText { _, _ -> null },
        logoKeys: List<String> = emptyList(),
        refund: (String) -> String? = { null },
    ): ExpenseIncomeReport = scoped(accounts) {
        val splitter = TransactionSplitter(accounts)
        val previous = shift(m, -1)
        val next = shift(m, 1)
        val all = docs.map { it.document }
        val monthDocs = docs.filter { inMonth(it.document, m) }
        val current = totals(monthDocs.map { it.document }, splitter, refund)
        val prevTotals = totals(all.filter { inMonth(it, previous) }, splitter, refund)
        val nextTotals = totals(all.filter { inMonth(it, next) }, splitter, refund)
        val max = maxOf(maxOf(current.income, current.expense, prevTotals.income), maxOf(prevTotals.expense, nextTotals.income, nextTotals.expense), 1L)
        val heights = listOf(
            barHeight(prevTotals.income, max), barHeight(prevTotals.expense, max),
            barHeight(current.income, max), barHeight(current.expense, max),
            barHeight(nextTotals.income, max), barHeight(nextTotals.expense, max),
        )
        val days = m.days
        val monthLedger = monthDocs.map { it.document }
        // N25 (B204): پیش‌تر هر ردیف تفکیک (هر سرفصل کل) سهم همهٔ اسناد ماه را از نو می‌ساخت (ردیف × سند × سرفصل).
        val expShares = monthLedger.map { shares(it, splitter, true, refund, accounts) }
        val incShares = monthLedger.map { shares(it, splitter, false, refund, accounts) }
        val expense = breakdown(monthLedger, splitter, true, refund, accounts, null, extra, precomputed = expShares)
        val income = breakdown(monthLedger, splitter, false, refund, accounts, null, extra, precomputed = incShares)
        val drills = LinkedHashMap<String, ExpenseIncomeBreakdown>()
        for (row in expense.rows) drills["expense:${row.name}"] = breakdown(monthLedger, splitter, true, refund, accounts, row.name, extra, precomputed = expShares)
        for (row in income.rows) drills["income:${row.name}"] = breakdown(monthLedger, splitter, false, refund, accounts, row.name, extra, precomputed = incShares)
        val (banks, cash) = sources(monthLedger, accounts, extra, logoKeys)
        ExpenseIncomeReport(
            month = m, previous = previous, next = next, current = current, previousTotals = prevTotals, nextTotals = nextTotals,
            dailyAverageExpense = if (days > 0) SimpleReportRules.jsRound(current.expense.toDouble() / days) else 0L,
            dailyAverageIncome = if (days > 0) SimpleReportRules.jsRound(current.income.toDouble() / days) else 0L,
            chartHeights = heights,
            days = days(monthDocs, all, splitter, refund, accounts, extra, logoKeys),
            expense = expense, income = income, drills = drills, banks = banks, cash = cash,
        )
    }

    // ── رفتار WebView (فقط مستند و آزمون) ──

    /**
     * تفکیک WebView (`ge` در `V9`؛ فقط مستند، B25): سهم سند = `Cs` فقط وقتی هزینه/درآمد مثبت است، به نام سرفصل ریشهٔ دسته (وگرنه
     * دسته یا «سایر …»)؛ سند مرکب با مبلغ خام قلم‌های هم‌گروه (بی کارمزد). رسید برگشت، سند اصلاحی و سهم منفی بیرون می‌مانند.
     */
    fun webViewBreakdown(monthDocs: List<LedgerDocument>, accounts: List<Account>, expenseSide: Boolean): List<Pair<String, Long>> {
        val group = if (expenseSide) "expense" else "income"
        val splitter = TransactionSplitter(accounts)
        val sums = LinkedHashMap<String, Long>()
        for (t in monthDocs) {
            val s = splitter.split(t, false) { null }
            val value = if (expenseSide) s.expense else s.income
            if (value <= 0L) continue
            if (t.isCompound) {
                for (leg in if (expenseSide) t.destinations else t.sources) {
                    val amount = leg.amount ?: 0L
                    if (leg.account.isNullOrEmpty() || amount == 0L) continue
                    val index = indexFor(accounts)
                    val account = if (index != null) index.anyKey(key(leg.account)) else accounts.firstOrNull { key(it.name) == key(leg.account) }
                    if ((account?.group ?: splitter.groupOf(leg.account)) != group) continue
                    val name = account?.let { a -> sideAccount(a.name, group, accounts)?.let { rootOf(it, accounts).name } ?: a.name } ?: leg.account
                    sums[name ?: ""] = (sums[name ?: ""] ?: 0L) + amount
                }
                continue
            }
            val account = sideAccount(t.category, group, accounts)
            val name = account?.let { rootOf(it, accounts).name } ?: clean(t.category).ifEmpty { if (expenseSide) OTHER_EXPENSE else OTHER_INCOME }
            sums[name ?: ""] = (sums[name ?: ""] ?: 0L) + value
        }
        return sums.entries.filter { it.value > 0 }.sortedByDescending { it.value }.map { it.key to it.value }
    }

    /**
     * تفکیک و فهرست روزهای پیش از تصمیم‌های مالک ۲۰۲۶-۱۲-۱۸ (همان رفتار WebView؛ فقط مستند و آزمون): B29 ردیف‌های منفی پنهان و
     * مخرج تفصیلی‌ها جمع ردیف‌های مثبت، B31 سند مستقیم با عنوانش؛ قاعدهٔ جمع (B25) همان Native می‌ماند.
     */
    fun webViewDrill(
        monthDocs: List<LedgerDocument>,
        accounts: List<Account>,
        expenseSide: Boolean,
        parent: String?,
        refund: (String) -> String? = { null },
        extra: AccountText = AccountText { _, _ -> null },
    ): ExpenseIncomeBreakdown = breakdown(monthDocs, TransactionSplitter(accounts), expenseSide, refund, accounts, parent, extra, webView = true)

    /** روزهای WebView (فقط مستند، B30: قلم بانک سند درآمد مرکب «-» و انتقال سبز «+»). */
    fun webViewDays(
        monthDocs: List<ReportDocument>,
        windowDocs: List<LedgerDocument>,
        accounts: List<Account>,
        refund: (String) -> String? = { null },
        extra: AccountText = AccountText { _, _ -> null },
        logoKeys: List<String> = emptyList(),
    ): List<ExpenseIncomeDay> = days(monthDocs, windowDocs, TransactionSplitter(accounts), refund, accounts, extra, logoKeys, webView = true)

    /** مبلغ ردیف روز در WebView (`$e`؛ فقط مستند، B26): مبلغ خام وقتی `Cs` صفر است، حتی برای چک لغوشده. */
    fun webViewRowAmount(t: LedgerDocument, s: TransactionSplit): Long =
        kotlin.math.abs(if (s.expense != 0L) s.expense else if (s.income != 0L) s.income else (t.amount ?: 0L))
}

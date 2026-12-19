package com.maymoney.app.domain.usecase.reports.advanced

import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.FamilyProjectChartRow
import com.maymoney.app.domain.model.FamilyProjectEntry
import com.maymoney.app.domain.model.FamilyProjectRow
import com.maymoney.app.domain.model.StatementDocument
import com.maymoney.app.domain.usecase.ledger.TransactionSplitter
import kotlin.math.roundToLong

/**
 * «اعضای خانواده و پروژه‌ها» (بند 9-6): لایهٔ دیدنی اسکریپت 109 (`#hesabno-family-project-report`، تصمیم ۳ بند ۹؛ نه `sU` پنهان)،
 * فقط-خواندنی.
 *
 * - **فهرست نام‌ها ([names]):** `hesabno:projects` یا `hesabno:familyMembers` (خالی ⇒ `hesabno:family_members`) و سپس هر مقدار
 *   ناخالی فیلد همان نوع در اسناد؛ `clean` (فاصله‌ها یکی و trim) و یکتا بی‌حساسیت به حروف (اولی می‌ماند). WebView هنگام باز شدن
 *   کلید قدیمی را در `familyMembers` می‌نویسد (B1)؛ Native هرگز نمی‌نویسد.
 * - **عضویت ([matches]):** فقط فیلد صریح `project` / `familyMember` (قاعدهٔ مالک بند ۹)، `clean` + حروف کوچک برابر نام؛ متن یادداشت
 *   و عنوان هرگز (B10). همهٔ زمان‌ها، بی بازه (مثل 109).
 * - **مبالغ (تصمیم ۴، B4/B9):** دریافت و هزینهٔ هر سند با [TransactionSplitter] مثل همهٔ گزارش‌ها (چک لغوشده با
 *   `LedgerStep.isCanceledCheck` فقط کارمزد، رسید برگشت وجه با دستهٔ سند اصلی `refundSourceCategory`، سند مرکب با قلم‌ها، سند
 *   اصلاحی منفی، کارمزد انتقال فقط هزینه، مبلغ غیرعددی ۰ با پرچم)؛ «N سند مرتبط» = همهٔ اسناد دارای فیلد. WebView ([webViewTotals])
 *   مبلغ خام را با `type` جمع می‌زند و فقط `bounced` را کنار می‌گذارد.
 * - **نمودار ([chart]):** چهار مورد با بیشترین گردش مثبت؛ سهم منفی رسم نمی‌شود (تصمیم ۷).
 * - **جزئیات ([rows]):** اسناد مورد به ترتیب اصلی؛ مبلغ ردیف همان سهم شمرده‌شدهٔ سند (خالص دریافت − هزینه) با علامت `+`/`−`؛ سندی که
 *   در دریافت/هزینه اثری ندارد (انتقال) `⇄` با مبلغ خامش مثل WebView. WebView مبلغ خام هر سند را با علامت `type` نشان می‌دهد
 *   ([webViewRows]).
 */
object FamilyProjectRules {
    const val PROJECT = "project"
    const val FAMILY = "family"

    fun clean(value: String?): String = (value ?: "").replace(Regex("\\s+"), " ").trim()

    private fun field(d: StatementDocument, type: String) = if (type == PROJECT) d.project else d.familyMember

    /** `unique` در 109. */
    fun unique(items: List<String?>): List<String> {
        val seen = HashSet<String>()
        val out = ArrayList<String>()
        for (item in items) {
            val name = clean(item)
            if (name.isNotEmpty() && seen.add(name.lowercase())) out += name
        }
        return out
    }

    /** `allNames`: نام‌های ذخیره‌شده و سپس فیلدهای اسناد. */
    fun names(type: String, stored: List<String?>, docs: List<StatementDocument>): List<String> =
        unique(stored + docs.map { field(it, type) })

    fun matches(d: StatementDocument, name: String, type: String): Boolean = clean(field(d, type)).lowercase() == name.lowercase()

    /** سهم شمرده‌شدهٔ یک سند (Native). */
    fun split(d: StatementDocument, splitter: TransactionSplitter, refund: (String) -> String?) =
        splitter.split(d.report.document, d.report.document.amount == null, refund)

    /** مورد [name] با قاعدهٔ همهٔ گزارش‌ها (تصمیم ۴). */
    fun entry(name: String, type: String, docs: List<StatementDocument>, accounts: List<Account>, refund: (String) -> String?): FamilyProjectEntry {
        val splitter = TransactionSplitter(accounts)
        val rows = docs.filter { matches(it, name, type) }
        var income = 0L
        var expense = 0L
        var invalid = false
        for (d in rows) {
            val s = split(d, splitter, refund)
            income += s.income
            expense += s.expense
            invalid = invalid || s.invalid
        }
        return FamilyProjectEntry(name, rows, income, expense, invalid)
    }

    fun entries(type: String, names: List<String>, docs: List<StatementDocument>, accounts: List<Account>, refund: (String) -> String?): List<FamilyProjectEntry> =
        names.map { entry(it, type, docs, accounts, refund) }

    /** `summary` در 109 (فقط مستند، B4/B9): مبلغ خام بر اساس `type`، فقط `bounced` کنار، هر `feeAmount` به هزینه. */
    fun webViewTotals(name: String, type: String, docs: List<StatementDocument>): Pair<Long, Long> {
        var income = 0L
        var expense = 0L
        for (d in docs.filter { matches(it, name, type) }) {
            val t = d.report.document
            if (t.hasCheck && t.checkStatus == "bounced") continue
            val value = t.amount ?: 0L
            if (t.type == "income") income += value
            if (t.type == "expense") expense += value
            if ((t.feeAmount ?: 0L) != 0L) expense += t.feeAmount ?: 0L
        }
        return income to expense
    }

    private fun fixed1(value: Double): Double = (value * 10).roundToLong() / 10.0

    /** «مقایسه گردش»: گردش = سهم مثبت دریافت + سهم مثبت هزینه (تصمیم ۷)، فقط گردش مثبت، نزولی، چهار مورد. */
    fun chart(entries: List<FamilyProjectEntry>): List<FamilyProjectChartRow> {
        val ranked = entries.map { e -> Triple(e, maxOf(0L, e.income), maxOf(0L, e.expense)) }
            .filter { (_, i, x) -> i + x > 0 }
            .sortedByDescending { (_, i, x) -> i + x }
            .take(4)
        val max = ranked.firstOrNull()?.let { it.second + it.third } ?: 0L
        return ranked.map { (e, i, x) ->
            val movement = i + x
            FamilyProjectChartRow(e.name, movement, if (max > 0) fixed1(movement * 100.0 / max) else 0.0, fixed1(i * 100.0 / movement), fixed1(x * 100.0 / movement))
        }
    }

    private fun title(d: StatementDocument): String {
        val t = d.report.document
        return t.title?.takeIf { it.isNotEmpty() } ?: t.category?.takeIf { it.isNotEmpty() } ?: "سند"
    }

    /** ردیف‌های «جزئیات «X»» (Native: مبلغ شمرده‌شده). */
    fun rows(entry: FamilyProjectEntry, accounts: List<Account>, refund: (String) -> String?): List<FamilyProjectRow> {
        val splitter = TransactionSplitter(accounts)
        return entry.documents.map { d ->
            val t = d.report.document
            val s = split(d, splitter, refund)
            val net = s.income - s.expense
            val (sign, value) = when {
                net > 0 -> "+" to net
                net < 0 -> "−" to -net
                t.type == "income" -> "+" to 0L
                t.type == "expense" -> "−" to 0L
                else -> "⇄" to (t.amount ?: 0L)
            }
            FamilyProjectRow(t.position, t.date ?: "", title(d), sign, value, t.amount == null)
        }
    }

    /** ردیف‌های WebView (فقط مستند): مبلغ خام، علامت از `type`. */
    fun webViewRows(entry: FamilyProjectEntry): List<FamilyProjectRow> = entry.documents.map { d ->
        val t = d.report.document
        FamilyProjectRow(t.position, t.date ?: "", title(d), when (t.type) { "income" -> "+"; "expense" -> "−"; else -> "⇄" }, t.amount ?: 0L, t.amount == null)
    }
}

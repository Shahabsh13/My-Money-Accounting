package com.maymoney.app.domain.usecase.reports.advanced

import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.AdvancedPeriodRange
import com.maymoney.app.domain.model.LedgerDocument
import com.maymoney.app.domain.model.StatementDocument
import com.maymoney.app.domain.model.StatementReport
import com.maymoney.app.domain.model.StatementRow
import com.maymoney.app.domain.model.StatementSelection
import com.maymoney.app.domain.usecase.home.JsArraySort
import com.maymoney.app.domain.usecase.home.TodayTransactionRules
import com.maymoney.app.domain.usecase.ledger.AccountContext
import com.maymoney.app.domain.usecase.ledger.AccountTree
import com.maymoney.app.domain.usecase.ledger.LedgerBalanceCalculator
import com.maymoney.app.domain.usecase.ledger.LedgerState
import com.maymoney.app.domain.usecase.ledger.LedgerStep
import com.maymoney.app.domain.usecase.reports.ReportCalendar

/**
 * «گزارش صورتحساب و گردش» (`mS` در `067-inline.js` با لایه‌های 156/173/175/188، بند 9-5)، فقط-خواندنی.
 *
 * - **انتخاب:** گروه کامل (`cb`: «کل هزینه‌ها» … «کل بدهی‌ها و تسهیلات») یا یک حساب با زیرحساب‌هایش.
 * - **بازه:** [AdvancedPeriodRules.statementFilter] (امروز / ماه جاری تا امروز / ۳ ماهه از اول فصل / سال جاری / همه / دستی).
 * - **گردش (B5/B35، Native):** WebView ردیف‌ها را با قاعدهٔ جدای `ze` می‌سازد: در گروه هزینه هر سند `expense` (حتی «اصلاح حقوق» با
 *   دستهٔ درآمدی و «سند 23» بی سرفصل) و چک لغوشده با مبلغ کامل اصل چک («سند 18» ۳٬۰۰۰٬۰۰۰، «چک مسترد» ۸۰۰٬۰۰۰، «چک لغوشده»
 *   ۱٬۵۰۰٬۰۰۰) شمرده می‌شود، پس ماندهٔ پایان صورتحساب با «مانده کل فعلی» همان صفحه نمی‌خواند. Native گردش هر ردیف را با گام قفل‌شدهٔ
 *   دفترکل ([LedgerStep.apply]) روی حساب‌های انتخاب می‌سازد (چک لغوشده = فقط کارمزد، تصمیم ۱)؛ کارمزد ردیف جداست (سند با کارمزد
 *   صفر = اصل، باقی = کارمزد)، سند مرکب یک ردیف.
 * - **«مانده کل فعلی» (B34):** WebView برای گروه `Nr` همهٔ حساب‌های گروه را جمع می‌زند و زیرحساب را دو بار می‌شمارد («کل هزینه‌ها»
 *   ۶۰٬۱۸۸٬۰۰۰ = ۵۸٬۸۶۸٬۰۰۰ + «نان و لبنیات» ۱٬۳۲۰٬۰۰۰)؛ Native فقط ریشه‌ها ([webViewHeaderBalance] رفتار قبلی).
 * - **مانده و جهت:** `ie`؛ گروه‌های بدهکارطبع (بانک، صندوق، دارایی، هزینه، اشخاص) مانده مثبت = «بد».
 * - **طرف حساب کارت:** `counterpartyFor` لایهٔ 156 ([party]).
 */
object StatementRules {
    data class QuickGroup(val id: String, val name: String, val group: String, val picture: String)

    val GROUPS: List<QuickGroup> = listOf(
        QuickGroup("group:expense", "کل هزینه‌ها", "expense", "💸"), QuickGroup("group:income", "کل درآمدها", "income", "💰"),
        QuickGroup("group:bank", "کل حساب‌های بانکی", "bank", "🏦"), QuickGroup("group:cash", "کل صندوق‌ها و نقدینگی", "cash", "💵"),
        QuickGroup("group:person", "کل اشخاص و طرف‌حساب‌ها", "person", "👥"), QuickGroup("group:asset", "کل دارایی‌ها و سرمایه‌گذاری‌ها", "asset", "🏢"),
        QuickGroup("group:liability", "کل بدهی‌ها و تسهیلات", "liability", "📜"),
    )
    const val FEE_PARTY = "هزینه کارمزد بانکی"

    fun groupSelection(q: QuickGroup) = StatementSelection(true, q.id, q.name, q.group, q.picture, null)

    /** B158: ردیف «کل <گروه>» انتخابگر `Mr` (`onSelectGroup`): شناسهٔ `group_<id>`، نام «کل <برچسب زبانه>»، تصویر 📊. */
    fun pickerGroupSelection(group: String, label: String) = StatementSelection(true, "group_$group", "کل $label", group, "📊", null)

    fun accountSelection(a: Account) = StatementSelection(false, a.id?.text ?: "", a.name ?: "", a.group ?: "", a.picture, a)

    /** برچسب گروه (`De`). */
    fun groupLabel(group: String?): String = when (group) {
        "bank" -> "بانک‌ها"; "cash" -> "صندوق‌ها"; "person" -> "اشخاص و طرف‌حساب‌ها"; "expense" -> "هزینه‌ها"; "income" -> "درآمدها"
        "asset" -> "دارایی‌ها"; "liability" -> "بدهی‌ها"; "equity" -> "سرمایه"; else -> "سایر"
    }

    fun debitNatured(group: String?) = group in setOf("bank", "cash", "asset", "expense", "debtors", "person")

    /** `ie`: «bed» | «bes» | «zero». */
    fun nature(value: Long, group: String?): String = when {
        value == 0L -> "zero"
        value > 0 -> if (debitNatured(group)) "bed" else "bes"
        else -> if (debitNatured(group)) "bes" else "bed"
    }

    /** بانک، صندوق و اشخاص مانده را علامت‌دار و بی جهت نشان می‌دهند (`Ue`). */
    fun signedDisplay(group: String?) = group == "bank" || group == "cash" || group == "person"

    fun period(kind: String?, today: String, customStart: String = "", customEnd: String = ""): AdvancedPeriodRange =
        AdvancedPeriodRules.statementFilter(kind, today, customStart, customEnd)

    private fun low(v: String?) = (v ?: "").replace(Regex("\\s+"), " ").trim().lowercase()

    /** `J`: تاریخ با ماه/روز دو رقمی. */
    fun dateKey(date: String?): String {
        val v = ReportCalendar.dateKey(date).trim()
        val p = v.split('/')
        return if (p.size == 3) "${p[0]}/${p[1].padStart(2, '0')}/${p[2].padStart(2, '0')}" else v
    }

    /** حساب‌های دفترکل انتخاب: حساب انتخابی (با زیرحساب‌ها)، یا ریشه‌های گروه (B34: زیرحساب جدا شمرده نمی‌شود). */
    fun contexts(selection: StatementSelection, accounts: List<Account>): List<AccountContext> {
        val all = AccountContext.buildAll(accounts)
        if (!selection.isGroup) {
            val i = accounts.indexOfFirst { it === selection.account || (selection.account != null && it.id == selection.account.id && it.name == selection.account.name) }
            return if (i >= 0) listOf(all[i]) else emptyList()
        }
        val ids = accounts.filter { it.group == selection.group }.map { it.id }.toSet()
        return accounts.indices.filter { accounts[it].group == selection.group && (accounts[it].parentId == null || accounts[it].parentId !in ids) }.map { all[it] }
    }

    /** نام‌های انتخاب (`oe`): گروه = نام همهٔ حساب‌های گروه؛ حساب = خود و زیرحساب‌ها. */
    fun names(selection: StatementSelection, accounts: List<Account>): Set<String> =
        if (selection.isGroup) accounts.filter { it.group == selection.group && !it.name.isNullOrEmpty() }.map { low(it.name) }.toSet()
        else AccountTree(accounts).descendantsById[selection.account?.id] ?: setOf(low(selection.name))

    private class Step(val delta: Long, val touched: Boolean, val invalid: Boolean)

    private fun step(contexts: List<AccountContext>, t: LedgerDocument): Step {
        var delta = 0L
        var touched = false
        var invalid = false
        for (c in contexts) {
            val state = LedgerState(balance = 0L)
            if (LedgerStep.apply(state, c, t)) touched = true
            delta += state.balance
            invalid = invalid || state.invalid
        }
        return Step(delta, touched, invalid)
    }

    /** «مانده کل فعلی»: ماندهٔ دفترکل انتخاب با همهٔ اسناد. */
    fun headerBalance(selection: StatementSelection, accounts: List<Account>, docs: List<LedgerDocument>): Long =
        contexts(selection, accounts).sumOf { it.initialBalance } + docs.sumOf { step(contexts(selection, accounts), it).delta }

    /** «مانده کل فعلی» WebView (`Oe`؛ فقط مستند، B34): گروه = جمع `Nr` همهٔ حساب‌های گروه، زیرحساب دو بار. */
    fun webViewHeaderBalance(selection: StatementSelection, accounts: List<Account>, docs: List<LedgerDocument>): Long {
        val balances = LedgerBalanceCalculator.balancesForAll(accounts, docs)
        return if (!selection.isGroup) balances[accounts.indexOf(selection.account)].balance
        else accounts.indices.filter { accounts[it].group == selection.group }.sumOf { balances[it].balance }
    }

    private fun accountName(value: String?, accounts: List<Account>): String {
        val name = (value ?: "").replace(Regex("\\s+"), " ").trim()
        return accounts.firstOrNull { it.id?.text == ReportCalendar.latin(name) }?.name?.trim() ?: name
    }

    private fun exact(name: String, accounts: List<Account>) = accounts.firstOrNull { (it.name ?: "").replace(Regex("\\s+"), " ").trim() == name }

    /** `counterpartyFor` لایهٔ 156: نام طرف حساب کارت و حساب آن. */
    fun party(t: LedgerDocument, selection: StatementSelection, names: Set<String>, accounts: List<Account>, fee: Boolean): Pair<String, Account?> {
        if (fee) return FEE_PARTY to exact(FEE_PARTY, accounts)
        val selected = low(selection.name)
        fun sel(x: String) = x.isNotEmpty() && selected.isNotEmpty() && (x == selected || x.contains(selected) || selected.contains(x))
        fun has(v: String?) = low(v).let { it.isNotEmpty() && it in names }
        if (t.isCompound) {
            fun join(l: List<com.maymoney.app.domain.model.LedgerLeg>) = l.mapNotNull { it.account?.takeIf { a -> a.isNotEmpty() } }.joinToString(", ")
            val from = join(t.sources.filter { has(it.account) }).ifEmpty { join(t.sources.filter { !has(it.account) }) }.ifEmpty { t.account ?: "مبدا مرکب" }
            val to = join(t.destinations.filter { has(it.account) }).ifEmpty { join(t.destinations.filter { !has(it.account) }) }
                .ifEmpty { t.destinationAccount ?: t.category ?: "مقصد مرکب" }
            val name = if (sel(low(from))) to else if (sel(low(to))) from else to.ifEmpty { from }
            return name to exact(name.trim(), accounts)
        }
        var partyName: String
        var partyAccount: Account?
        if (t.type == "income" || t.type == "expense") {
            val candidates = listOf(t.category, t.title).map { (it ?: "").replace(Regex("\\s+"), " ").trim() }.filter { it.isNotEmpty() }
            partyAccount = null
            for (c in candidates) {
                partyAccount = accounts.firstOrNull { it.group != "bank" && it.group != "cash" && ((it.name ?: "").trim() == c || it.id?.text == ReportCalendar.latin(c)) }
                if (partyAccount != null) break
            }
            partyName = partyAccount?.name?.trim() ?: candidates.firstOrNull() ?: ""
            if (selected.isNotEmpty() && partyName.isNotEmpty() && partyName.lowercase() == selected) {
                val fallback = accountName(t.account?.takeIf { it.isNotEmpty() } ?: t.destinationAccount, accounts)
                if (fallback.isNotEmpty() && fallback.lowercase() != selected) {
                    partyName = fallback
                    partyAccount = exact(fallback, accounts)
                }
            }
        } else {
            val source = accountName(t.account, accounts)
            val destination = accountName(t.destinationAccount, accounts)
            partyName = if (sel(source.lowercase())) destination else if (sel(destination.lowercase())) source
            else source.ifEmpty { destination.ifEmpty { (t.category ?: t.title ?: "").trim() } }
            partyAccount = exact(partyName, accounts)
        }
        if (partyName.isEmpty()) partyName = (t.category?.takeIf { it.isNotEmpty() } ?: t.title?.takeIf { it.isNotEmpty() } ?: t.account ?: "").trim()
        return partyName to partyAccount
    }

    /** شکلک پیش‌فرض طرف حساب: تصویر حساب، وگرنه 🛍️ هزینه / 💰 درآمد / ↔ دیگر. */
    fun partyIcon(type: String?, account: Account?): String =
        account?.picture?.trim()?.takeIf { it.isNotEmpty() } ?: when (type) { "expense" -> "🛍️"; "income" -> "💰"; else -> "↔" }

    /**
     * صورتحساب [selection] در [range]: [docs] همهٔ اسناد به ترتیب اصلی؛ [familyMember]/[project] «all» یا مقدار (فقط ردیف‌های بازه،
     * مثل WebView).
     */
    fun report(
        selection: StatementSelection,
        docs: List<StatementDocument>,
        accounts: List<Account>,
        range: AdvancedPeriodRange,
        familyMember: String = "all",
        project: String = "all",
    ): StatementReport {
        val contexts = contexts(selection, accounts)
        val names = names(selection, accounts)
        val group = selection.group
        val dn = debitNatured(group)
        val start = if (range.start.isNotEmpty()) dateKey(range.start) else ""
        val end = if (range.end.isNotEmpty()) dateKey(range.end) else ""
        val sorted = JsArraySort.sorted(docs) { a, b -> -TodayTransactionRules.compareKeysDesc(a.report.sortKey, b.report.sortKey) }
        var opening = contexts.sumOf { it.initialBalance }
        var header = opening
        var invalid = false
        data class Pending(val d: StatementDocument, val delta: Long, val fee: Boolean, val invalid: Boolean)
        val pending = ArrayList<Pending>()
        for (d in sorted) {
            val t = d.report.document
            val full = step(contexts, t)
            header += full.delta
            if (!full.touched) continue
            invalid = invalid || full.invalid
            val key = dateKey(t.date)
            if (start.isNotEmpty() && key < start) { opening += full.delta; continue }
            if (end.isNotEmpty() && key > end) continue
            if ((familyMember != "all" && d.familyMember != familyMember) || (project != "all" && d.project != project)) continue
            val principal = if ((t.feeAmount ?: 0L) != 0L) step(contexts, t.copy(feeAmount = 0L)) else full
            if (principal.touched) pending += Pending(d, principal.delta, false, principal.invalid)
            if (full.delta != principal.delta) pending += Pending(d, full.delta - principal.delta, true, false)
        }
        var running = opening
        var debits = 0L
        var credits = 0L
        val rows = pending.map { p ->
            val t = p.d.report.document
            val debit = if (dn) maxOf(p.delta, 0L) else maxOf(-p.delta, 0L)
            val credit = if (dn) maxOf(-p.delta, 0L) else maxOf(p.delta, 0L)
            debits += debit
            credits += credit
            running += p.delta
            val (party, partyAccount) = party(t, selection, names, accounts, p.fee)
            val base = t.title?.takeIf { it.isNotEmpty() } ?: t.category?.takeIf { it.isNotEmpty() }
            StatementRow(
                key = "${t.id?.text ?: t.position}${if (p.fee) "-fee" else ""}", position = t.position, documentNumber = (t.documentNumber ?: t.id)?.text,
                date = dateKey(t.date), type = t.type,
                title = if (p.fee) "کارمزد بانکی (${base ?: "سند"})" else base ?: "تراکنش",
                party = party, partyAccount = partyAccount, fee = p.fee, debit = debit, credit = credit, running = running, nature = nature(running, group),
                notes = p.d.notes?.trim()?.takeIf { it.isNotEmpty() }, project = p.d.project?.takeIf { it.isNotBlank() },
                familyMember = p.d.familyMember?.takeIf { it.isNotBlank() }, checkNumber = p.d.checkNumber?.takeIf { it.isNotEmpty() },
                reversal = t.isReversal, reversalOf = t.reversalOfDocNumber?.text, invalidAmount = p.invalid,
            )
        }
        return StatementReport(selection, header, opening, running, debits, credits, rows, invalid)
    }

    /** جست‌وجو (`$e`: عنوان، طرف حساب، توضیحات، شمارهٔ سند، شمارهٔ چک) و چیدمان «جدید به قدیم» ([desc]). */
    fun visible(rows: List<StatementRow>, search: String, desc: Boolean): List<StatementRow> {
        val q = search.trim().lowercase()
        val filtered = if (q.isEmpty()) rows else rows.filter { r ->
            r.title.lowercase().contains(q) || r.party.lowercase().contains(q) || (r.notes?.lowercase()?.contains(q) ?: false) ||
                (r.documentNumber?.contains(q) ?: false) || (r.checkNumber?.lowercase()?.contains(q) ?: false)
        }
        return if (desc) filtered.reversed() else filtered
    }

    /** اعضای خانواده و پروژه‌های فیلتر پیشرفته (`Te`، `Fe`): مقدارهای یکتای پیراسته به ترتیب اسناد. */
    fun familyMembers(docs: List<StatementDocument>): List<String> = docs.mapNotNull { it.familyMember?.trim()?.takeIf { v -> v.isNotEmpty() } }.distinct()

    fun projects(docs: List<StatementDocument>): List<String> = docs.mapNotNull { it.project?.trim()?.takeIf { v -> v.isNotEmpty() } }.distinct()
}

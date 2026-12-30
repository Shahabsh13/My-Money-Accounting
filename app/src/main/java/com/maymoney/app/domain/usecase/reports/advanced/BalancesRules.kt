package com.maymoney.app.domain.usecase.reports.advanced

import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.AccountBalance
import com.maymoney.app.domain.model.AdvancedPeriodRange
import com.maymoney.app.domain.model.BalanceAccountRow
import com.maymoney.app.domain.model.BalanceGroup
import com.maymoney.app.domain.model.BalanceOverlayRow
import com.maymoney.app.domain.model.Installment
import com.maymoney.app.domain.model.LedgerDocument
import com.maymoney.app.domain.model.Loan
import com.maymoney.app.domain.model.ReportDocument
import com.maymoney.app.domain.usecase.home.JsArraySort
import com.maymoney.app.domain.usecase.home.TodayTransactionRules
import com.maymoney.app.domain.usecase.ledger.AccountTree
import com.maymoney.app.domain.usecase.ledger.LedgerBalanceCalculator
import com.maymoney.app.domain.usecase.reports.ReportCalendar

/**
 * «گزارش مانده و دارایی‌ها» (`tU` در `067-inline.js` با لایه‌های 168/170/171، بند 9-5)، فقط-خواندنی.
 *
 * - **بازه:** گزینه‌های `tU` ([AdvancedPeriodRules.ledgerFilter]: تمام / امروز / این هفته B7 / این ماه / امسال / دستی).
 * - **مانده‌ها:** `Nr` = [LedgerBalanceCalculator] روی اسناد بازه. **B33:** WebView برای سرفصل‌های مانده‌دار (بانک، صندوق، اشخاص،
 *   دارایی، بدهی، سرمایه) هم «اولیه + گردش همان بازه» را نشان می‌دهد و گردش پیش از بازه را دور می‌ریزد (امروز ۱۴۰۵/۰۹/۱۹: «بانک‌ها»
 *   ۵۵٬۰۰۰٬۰۰۰ = فقط مانده‌های اولیه)؛ Native برای آن‌ها ماندهٔ پایان بازه (همهٔ اسناد تا پایان بازه) را می‌دهد و درآمد/هزینه
 *   گردش همان بازه می‌ماند ([webViewBalances] رفتار قبلی). **تأیید مالک ۲۰۲۶-۱۲-۱۸ ساعت ۱۷:۳۱.**
 * - **کارت‌ها ([groups]):** همان جمع‌های `C` (فقط حساب‌های `active`؛ درآمد/هزینه فقط ریشه‌ها؛ اشخاص مثبت = بدهکاران، منفی = بستانکاران؛
 *   بدهی‌ها = جمع قدر مطلق + ماندهٔ وام‌ها (مبلغ − اقساط پرداخت‌شده)؛ WebView: سرمایهٔ صفر ⇒ اولیهٔ نقد/بانک/دارایی − اولیهٔ بدهی −
 *   وام‌های `alreadySpent`، کمینه ۰ (اشخاص جا می‌افتند). **B157 (Native):** سرمایه = جمع سرفصل‌های سرمایه +
 *   [OpeningEquityRules.openingEquity] (همان ردیف ۳۰۰۲ ترازنامه).
 * - **فهرست حساب‌ها ([drill]):** ریشه‌ها با زیرحساب‌ها، جست‌وجو در نام/کد و «بدون صفر». **B32:** WebView ریشه را با
 *   `parentId === null` می‌گیرد و حساب‌هایی که فیلد `parentId` ندارند (بانک‌ها، صندوق، اشخاص، سرمایه) هرگز فهرست نمی‌شوند («۰ حساب
 *   کل» زیر کارت ۲۱۵٬۲۶۸٬۰۰۰)؛ Native هر حساب بی والد را ریشه می‌داند.
 * - **ریز اسناد حساب ([overlay]):** اسناد بازه که حساب یا زیرحساب‌هایش را لمس می‌کنند، `Qr` نزولی، با طرف حساب `Oe`.
 */
object BalancesRules {
    data class Spec(val key: String, val code: String, val title: String)

    val GROUPS: List<Spec> = listOf(
        Spec("expense", "5", "هزینه‌ها"), Spec("income", "4", "درآمدها"), Spec("bank", "120", "بانک‌ها"), Spec("cash", "110", "صندوق‌ها"),
        Spec("debtors", "131", "بدهکاران"), Spec("creditors", "132", "بستانکاران"), Spec("asset", "140", "دارایی‌ها"),
        Spec("liability", "200", "بدهی‌ها و تعهدات"), Spec("equity", "300", "سرمایه"),
    )
    const val ALL_LABEL = "تمام تراکنش‌ها"

    /** گروه‌هایی که مانده‌شان «تا پایان بازه» است (B33). */
    val STOCK_GROUPS = setOf("bank", "cash", "person", "asset", "liability", "equity")

    fun period(kind: String?, today: String, customStart: String = "", customEnd: String = ""): AdvancedPeriodRange =
        AdvancedPeriodRules.ledgerFilter(kind, today, customStart, customEnd, ALL_LABEL)

    private fun all(range: AdvancedPeriodRange) = range.start.isEmpty() && range.end.isEmpty()

    fun inRange(t: LedgerDocument, range: AdvancedPeriodRange): Boolean = AdvancedPeriodRules.contains(range, ReportCalendar.dateKey(t.date))

    /** `ee`: مانده‌ی هر حساب (به ترتیب [accounts]) با قاعدهٔ B33. */
    fun balances(accounts: List<Account>, docs: List<LedgerDocument>, range: AdvancedPeriodRange): List<AccountBalance> {
        val flows = webViewBalances(accounts, docs, range)
        if (range.end.isEmpty()) return flows
        val stocks = LedgerBalanceCalculator.balancesForAll(accounts, docs.filter { ReportCalendar.dateKey(it.date) <= range.end })
        return accounts.indices.map { if (accounts[it].group in STOCK_GROUPS) stocks[it] else flows[it] }
    }

    /** مانده‌های WebView (`Nr` روی اسناد همان بازه برای همهٔ گروه‌ها؛ فقط مستند، B33). */
    fun webViewBalances(accounts: List<Account>, docs: List<LedgerDocument>, range: AdvancedPeriodRange): List<AccountBalance> =
        LedgerBalanceCalculator.balancesForAll(accounts, if (all(range)) docs else docs.filter { inRange(it, range) })

    private fun active(a: Account) = a.active == true

    /** کارت‌های نُه‌گانه. [webView] true = کارت «سرمایه» WebView (بی اشخاص، کف ۰؛ فقط مستند، B157). */
    fun groups(accounts: List<Account>, balances: List<AccountBalance>, loans: List<Loan>, installments: List<Installment>, webView: Boolean = false): List<BalanceGroup> {
        val bal = accounts.indices.associate { i -> i to balances[i] }
        fun sum(pred: (Account) -> Boolean, abs: Boolean = false): Pair<Long, Boolean> {
            var s = 0L
            var invalid = false
            accounts.forEachIndexed { i, a ->
                if (active(a) && pred(a)) {
                    s += if (abs) kotlin.math.abs(bal[i]!!.balance) else bal[i]!!.balance
                    invalid = invalid || bal[i]!!.invalidAmount
                }
            }
            return s to invalid
        }
        val expense = sum({ it.group == "expense" && it.parentId == null })
        val income = sum({ it.group == "income" && it.parentId == null })
        val cash = sum({ it.group == "cash" })
        val bank = sum({ it.group == "bank" })
        var debtors = 0L
        var creditors = 0L
        var personInvalid = false
        accounts.forEachIndexed { i, a ->
            if (active(a) && a.group == "person") {
                val b = bal[i]!!.balance
                if (b > 0) debtors += b else if (b < 0) creditors += kotlin.math.abs(b)
                personInvalid = personInvalid || bal[i]!!.invalidAmount
            }
        }
        val asset = sum({ it.group == "asset" })
        val liability = sum({ it.group == "liability" }, abs = true)
        val loansLeft = loans.sumOf { loan ->
            val paid = installments.filter { it.loanId == loan.id && it.status == "paid" }.sumOf { it.amount ?: 0L }
            maxOf(0L, (loan.amount ?: 0L) - paid)
        }
        var equity = sum({ it.group == "equity" })
        equity = if (webView) {
            if (equity.first == 0L) OpeningEquityRules.webViewBalancesCard(accounts, loans) to equity.second else equity
        } else {
            // B157: سرفصل‌های سرمایه + سرمایهٔ افتتاحیهٔ خودکار (همان ردیف ۳۰۰۲ ترازنامه، با اشخاص و بی کف ۰).
            (equity.first + OpeningEquityRules.openingEquity(accounts, loans)) to equity.second
        }
        val values = mapOf(
            "expense" to expense, "income" to income, "bank" to bank, "cash" to cash, "debtors" to (debtors to personInvalid),
            "creditors" to (creditors to personInvalid), "asset" to asset, "liability" to ((liability.first + loansLeft) to liability.second),
            "equity" to equity,
        )
        return GROUPS.map { BalanceGroup(it.key, it.code, it.title, values[it.key]!!.first, values[it.key]!!.second) }
    }

    /** حساب‌های سرفصل [key] (`F` در `ce`). */
    fun members(key: String, accounts: List<Account>, balances: List<AccountBalance>): List<Pair<Account, AccountBalance>> =
        accounts.indices.map { accounts[it] to balances[it] }.filter { (a, b) ->
            active(a) && when (key) {
                "debtors" -> a.group == "person" && b.balance > 0
                "creditors" -> a.group == "person" && b.balance < 0
                else -> a.group == key
            }
        }

    /**
     * فهرست سرفصل [key] با جست‌وجوی [search] (نام بی‌حساسیت به حروف یا کد) و [noZero] («بدون صفر»). [webViewRoots] true = ریشه فقط
     * `parentId === null` صریح ([webViewHasParentField] می‌گوید فیلد در دادهٔ خام بود؛ B32).
     */
    fun drill(
        key: String,
        accounts: List<Account>,
        balances: List<AccountBalance>,
        search: String = "",
        noZero: Boolean = false,
        webViewHasParentField: ((Account) -> Boolean)? = null,
    ): List<BalanceAccountRow> {
        val members = members(key, accounts, balances)
        val q = search.trim().lowercase()
        fun shown(b: Long) = if (key == "creditors") kotlin.math.abs(b) else b
        fun matches(a: Account) = q.isEmpty() || (a.name ?: "").lowercase().contains(q) || (a.code ?: "").contains(q)
        val roots = members.filter { (a, _) -> a.parentId == null && (webViewHasParentField?.invoke(a) ?: true) }
        val children = members.filter { it.first.parentId != null }.groupBy { it.first.parentId }
        return roots.map { (parent, pb) ->
            val kids = children[parent.id].orEmpty()
            val shownKids = kids.filter { (c, cb) -> !(noZero && cb.balance == 0L) && matches(c) }
                .map { (c, cb) -> BalanceAccountRow(c, shown(cb.balance), emptyList(), false) }
            BalanceAccountRow(parent, shown(pb.balance), shownKids, kids.isNotEmpty()) to (matches(parent) || shownKids.isNotEmpty())
        }.filter { (row, matched) -> if (noZero && row.amount == 0L && row.children.isEmpty()) false else matched }.map { it.first }
    }

    private fun low(v: String?) = (v ?: "").trim().lowercase()

    /** `_e` در `ne`: حساب با نام/بانک/شناسه، وگرنه نام بی «بانک ». */
    fun findAccount(value: String?, accounts: List<Account>, extra: ExpenseIncomeRules.AccountText): Account? {
        val s = low(value)
        if (s.isEmpty()) return null
        return accounts.firstOrNull { low(it.name) == s || low(extra.text(it, "bankName")).let { b -> b.isNotEmpty() && b == s } || it.id?.text == s }
            ?: accounts.firstOrNull { low(it.name).replace(Regex("^بانک\\s+"), "") == s.replace(Regex("^بانک\\s+"), "") }
    }

    /** طرف حساب ردیف `Oe` در `ne`. */
    fun party(t: LedgerDocument, selected: Account, names: Set<String>, accounts: List<Account>, extra: ExpenseIncomeRules.AccountText): Pair<String, Account?> {
        fun has(v: String?) = low(v).let { it.isNotEmpty() && it in names }
        if (t.isCompound) {
            val src = t.sources.filter { !it.account.isNullOrEmpty() }
            val dst = t.destinations.filter { !it.account.isNullOrEmpty() }
            val inSrc = src.any { has(it.account) }
            val inDst = dst.any { has(it.account) }
            val pool = (if (inSrc && !inDst) dst else if (inDst && !inSrc) src else dst + src).filter { !has(it.account) }
            for (leg in pool) findAccount(leg.account, accounts, extra)?.let { return (it.name ?: "") to it }
            if (pool.isNotEmpty()) return (pool[0].account ?: "") to findAccount(pool[0].account, accounts, extra)
        }
        val fromSide = has(t.account) || (t.hasCheck && has(t.checkLinkedBank))
        val toSide = has(t.category) || has(t.destinationAccount)
        if (t.type == "transfer") {
            val list = (if (fromSide) listOf(t.destinationAccount, if (t.category != "انتقال") t.category else "", t.title)
            else listOf(t.account, if (t.hasCheck) t.checkLinkedBank else null, t.destinationAccount)).filter { !it.isNullOrEmpty() && !has(it) }
            for (v in list) findAccount(v, accounts, extra)?.let { return (it.name ?: "") to it }
            val name = list.firstOrNull() ?: t.destinationAccount?.takeIf { it.isNotEmpty() } ?: t.account?.takeIf { it.isNotEmpty() } ?: (selected.name ?: "")
            return name to findAccount(list.firstOrNull(), accounts, extra)
        }
        if (fromSide || (!toSide && (selected.group == "bank" || selected.group == "cash"))) {
            val pool = listOf(t.category, t.destinationAccount, t.title).filter { !it.isNullOrEmpty() && !has(it) }
            val categoryAccount = findAccount(t.category, accounts, extra)
            if (categoryAccount != null && categoryAccount.parentId != null) return (categoryAccount.name ?: "") to categoryAccount
            for (v in listOf(t.title, t.category, t.destinationAccount)) {
                if (v.isNullOrEmpty() || has(v)) continue
                findAccount(v, accounts, extra)?.let { return (it.name ?: "") to it }
            }
            return (pool.firstOrNull() ?: t.category?.takeIf { it.isNotEmpty() } ?: t.title?.takeIf { it.isNotEmpty() } ?: (selected.name ?: "")) to null
        }
        val pool = listOf(t.account, if (t.hasCheck) t.checkLinkedBank else null, t.destinationAccount, t.category, t.title).filter { !it.isNullOrEmpty() && !has(it) }
        for (v in pool) findAccount(v, accounts, extra)?.let { return (it.name ?: "") to it }
        return (pool.firstOrNull() ?: t.account?.takeIf { it.isNotEmpty() } ?: t.category?.takeIf { it.isNotEmpty() } ?: (selected.name ?: "")) to null
    }

    /** ریز اسناد [account] در بازه: اسناد [periodDocs] که حساب یا زیرحساب‌هایش را لمس می‌کنند، `Qr` نزولی. */
    fun overlay(
        account: Account,
        accounts: List<Account>,
        periodDocs: List<ReportDocument>,
        allDocs: List<LedgerDocument>,
        extra: ExpenseIncomeRules.AccountText = ExpenseIncomeRules.AccountText { _, _ -> null },
    ): List<BalanceOverlayRow> {
        val tree = AccountTree(accounts)
        val names = tree.descendantsById[account.id] ?: setOf(low(account.name))
        // B156: سند با شناسهٔ پیوند معتبر فقط به همان سرفصل (و نیاکانش) می‌رسد؛ فیلد بی‌شناسه با نام مثل پیش.
        val keys = tree.keysOf(account, names)
        fun has(v: String?, id: String?) = keys.has(tree.ref(v, id, ::low))
        val touching = periodDocs.filter { d ->
            val t = d.document
            if (t.isCompound) t.sources.any { has(it.account, it.accountId) } || t.destinations.any { has(it.account, it.accountId) }
            else has(t.account, t.accountId) || has(t.category, t.categoryId) || has(t.destinationAccount, t.destinationAccountId) ||
                (t.hasCheck && has(t.checkLinkedBank, t.checkLinkedBankId))
        }
        val sorted = JsArraySort.sorted(touching) { a, b -> TodayTransactionRules.compareKeysDesc(a.sortKey, b.sortKey) }
        return sorted.map { d ->
            val t = d.document
            val number = (t.documentNumber ?: t.id)?.text
            val reversedBy = if (t.isReversal) null else allDocs.firstOrNull { it.isReversal && it.reversalOfDocNumber?.text == number }?.let { (it.documentNumber ?: it.id)?.text }
            val (party, partyAccount) = party(t, account, names, accounts, extra)
            BalanceOverlayRow(
                t.position, (t.title?.takeIf { it.isNotEmpty() } ?: t.category ?: ""), ReportCalendar.dateKey(t.date), t.documentNumber?.text, t.account,
                t.amount ?: 0L, t.amount == null, t.type, t.isReversal, t.reversalOfDocNumber?.text, reversedBy, party, partyAccount,
            )
        }
    }
}

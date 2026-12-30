package com.maymoney.app.domain.usecase.reports.advanced

import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.AccountBalance
import com.maymoney.app.domain.model.AdvancedPeriodRange
import com.maymoney.app.domain.model.Installment
import com.maymoney.app.domain.model.LedgerDocument
import com.maymoney.app.domain.model.Loan
import com.maymoney.app.domain.model.StatementDocument
import com.maymoney.app.domain.model.TrialBalanceReport
import com.maymoney.app.domain.model.TrialBalanceRow
import com.maymoney.app.domain.model.TrialStatementRow
import com.maymoney.app.domain.usecase.home.JsArraySort
import com.maymoney.app.domain.usecase.home.TodayTransactionRules
import com.maymoney.app.domain.usecase.ledger.AccountTree
import com.maymoney.app.domain.usecase.ledger.LedgerBalanceCalculator
import com.maymoney.app.domain.usecase.reports.ReportCalendar

/**
 * «ترازنامه آزمایشی استاندارد» (`tq` در `067-inline.js`، بند 9-6)، فقط-خواندنی.
 *
 * - **بازه:** گزینه‌های `tq` ([AdvancedPeriodRules.ledgerFilter]: تمام اسناد / امروز / این هفته B7 / این ماه / سال B6 / دستی).
 * - **گردش (۴ ستونه):** `Nr` = [LedgerBalanceCalculator] روی اسناد بازه؛ **مانده:** روی همهٔ اسناد تا پایان بازه (WebView هم
 *   همین کار را می‌کند). وقتی سرفصل درآمد/هزینه وجود دارد، اسناد وام/قسط (`loanId`/`installmentId`) از حساب‌های درآمد/هزینه کنار
 *   می‌روند.
 * - **ستون ماهیت:** درآمد/بدهی/سرمایه مانده‌ی مثبت ⇒ بستانکار؛ هزینه/بانک/صندوق/دارایی/شخص (و بقیه) مثبت ⇒ بدهکار؛ منفی برعکس.
 * - **سرفصل‌ها:** هزینه‌ها، درآمدها، صندوق‌ها، بانک‌ها، اشخاص، دارایی‌ها، بدهی‌ها، سرمایه؛ هر کدام ریشه‌ها با یک سطح زیرحساب؛
 *   بدهی‌ها + ردیف هر وام (کد ۲۰۰۳، زیر «وام بانکی»/۲۰۰۲ اگر باشد)؛ سرمایه + «سرمایه اولیه (تراز افتتاحیه)» یا «کسری …» از
 *   مانده‌های اولیه منهای وام‌های `alreadySpent`.
 * - **B36 (فقط Native):** WebView «اشخاص» را از همهٔ حساب‌های شخص (ریشه و زیرحساب) تخت می‌سازد و مانده‌ی زیرحساب را که در مانده‌ی
 *   والدش هم هست دوباره می‌شمارد (بدهکار اشخاص ۱٬۸۰۰٬۰۰۰ به‌جای ۱٬۴۰۰٬۰۰۰ در fixture `b36`)؛ Native اشخاص را مثل بقیهٔ سرفصل‌ها با
 *   ریشه و زیرحساب می‌سازد ([report] با `webView = true` رفتار WebView).
 * - **B37 (فقط Native، هم‌راستا با B33 تأییدشدهٔ مالک):** WebView ردیف وام‌ها را در هر بازه با مبلغ کل وام و همهٔ اقساط پرداخت‌شده
 *   می‌سازد، حتی اقساطی که پس از پایان بازه پرداخت شده‌اند یا وامی که پس از آن دریافت شده؛ Native ماندهٔ وام را تا پایان بازه
 *   (وام با `receiveDate` ≤ پایان، اقساط با `paidDate` ≤ پایان) و گردش آن را در خود بازه (مبلغ وامِ دریافت‌شده در بازه، اقساط
 *   پرداخت‌شده در بازه) می‌دهد. با «تمام اسناد» یکسان‌اند.
 * - **ریز صورتحساب ([statement]):** اسناد بازه که `account`/`category`/`destinationAccount`/`feeAccount` آن‌ها نام حساب یا یکی از
 *   زیرحساب‌هایش است، `Qr` نزولی.
 */
object TrialBalanceRules {
    const val ALL_LABEL = "تمام اسناد مالی"

    data class Spec(val key: String, val group: String, val label: String)

    val GROUPS: List<Spec> = listOf(
        Spec("group:expense", "expense", "هزینه‌ها"), Spec("group:income", "income", "درآمدها"), Spec("group:cash", "cash", "صندوق‌ها"),
        Spec("group:bank", "bank", "بانک‌ها"), Spec("group:person", "person", "اشخاص"), Spec("group:asset", "asset", "دارایی‌ها"),
        Spec("group:liability", "liability", "بدهی‌ها"), Spec("group:equity", "equity", "سرمایه"),
    )

    fun period(kind: String?, today: String, customStart: String = "", customEnd: String = ""): AdvancedPeriodRange =
        AdvancedPeriodRules.ledgerFilter(kind, today, customStart, customEnd, ALL_LABEL)

    /** گزینه‌های برگهٔ «فیلتر بازه زمانی» (B6: برچسب سال از امروز). */
    fun chips(today: String): List<Pair<String, String>> = listOf(
        "all" to "تمام اسناد", "today" to "امروز", "week" to "این هفته", "month" to "این ماه", "year" to AdvancedPeriodRules.trialYearChipLabel(today),
        "custom" to "بازه دستی",
    )

    private fun all(range: AdvancedPeriodRange) = range.start.isEmpty() && range.end.isEmpty()

    fun inRange(t: LedgerDocument, range: AdvancedPeriodRange): Boolean = AdvancedPeriodRules.contains(range, ReportCalendar.dateKey(t.date))

    /** `Y`: ستون ماهیت. */
    fun sides(group: String?, balance: Long): Pair<Long, Long> {
        val credit = group == "income" || group == "liability" || group == "equity"
        return if (credit) (if (balance >= 0) 0L to balance else -balance to 0L) else (if (balance >= 0) balance to 0L else 0L to -balance)
    }

    private class Ledger(val flows: AccountBalance, val stock: AccountBalance)

    /** ترازنامه در بازهٔ [range]. [webView] true = رفتار WebView (اشخاص تخت B36، وام‌ها بی بازه B37). */
    fun report(
        accounts: List<Account>,
        docs: List<StatementDocument>,
        loans: List<Loan>,
        installments: List<Installment>,
        range: AdvancedPeriodRange,
        webView: Boolean = false,
    ): TrialBalanceReport {
        val periodDocs = if (all(range)) docs else docs.filter { inRange(it.report.document, range) }
        val stockDocs = if (range.end.isEmpty()) docs else docs.filter { ReportCalendar.dateKey(it.report.document.date) <= range.end }
        val hasIncomeExpense = accounts.any { it.group == "income" || it.group == "expense" }
        fun nonLoan(list: List<StatementDocument>) = if (hasIncomeExpense) list.filter { !it.loanOrInstallment } else list
        fun led(list: List<StatementDocument>) = LedgerBalanceCalculator.balancesForAll(accounts, list.map { it.report.document })
        val flows = led(periodDocs)
        val flowsIe = led(nonLoan(periodDocs))
        val stocks = led(stockDocs)
        val stocksIe = led(nonLoan(stockDocs))
        val ledger = accounts.indices.associate { i ->
            val ie = accounts[i].group == "income" || accounts[i].group == "expense"
            accounts[i].id to Ledger(if (ie) flowsIe[i] else flows[i], if (ie) stocksIe[i] else stocks[i])
        }
        fun leaf(a: Account, level: Int, icon: String?): TrialBalanceRow {
            val l = ledger[a.id]
            val (debit, credit) = sides(a.group, l?.stock?.balance ?: 0L)
            return TrialBalanceRow(
                "acc-${a.id?.text}", a.name ?: "", a.code, level, a.group ?: "", icon, l?.flows?.totalDebits ?: 0L, l?.flows?.totalCredits ?: 0L, debit, credit, a,
                emptyList(), (l?.flows?.invalidAmount ?: false) || (l?.stock?.invalidAmount ?: false),
            )
        }
        val childrenOf = accounts.filter { it.parentId != null }.groupBy { it.parentId }
        fun node(a: Account, icon: String? = a.picture): TrialBalanceRow =
            leaf(a, 2, icon).copy(id = "parent-${a.id?.text}", children = childrenOf[a.id].orEmpty().map { leaf(it, 3, it.picture) })
        val roots = accounts.filter { it.parentId == null }
        val ids = accounts.mapNotNull { it.id }.toSet()
        var totalDebits = 0L
        var totalCredits = 0L
        var debitBalance = 0L
        var creditBalance = 0L
        var invalid = false
        val groups = GROUPS.map { spec ->
            val rows: MutableList<TrialBalanceRow> = when {
                spec.group == "person" && webView -> accounts.filter { it.group == "person" }.map { leaf(it, 2, it.picture ?: "👤").copy(id = "person-${it.id?.text}") }.toMutableList()
                spec.group == "person" -> accounts.filter { it.group == "person" && (it.parentId == null || it.parentId !in ids) }
                    .map { node(it, it.picture ?: "👤").copy(id = "person-${it.id?.text}") }.toMutableList()
                else -> roots.filter { it.group == spec.group }.map { node(it) }.toMutableList()
            }
            if (spec.group == "liability") loanRows(loans, installments, range, webView).forEach { row ->
                val index = rows.indexOfFirst { it.level == 2 && it.account != null && (it.account.code?.trim()?.toDoubleOrNull() == 2002.0 || it.account.name?.trim() == "وام بانکی") }
                if (index < 0) rows += row
                else {
                    val parent = rows[index]
                    if (parent.children.none { it.id == row.id }) {
                        rows[index] = parent.copy(
                            children = parent.children + row.copy(level = parent.level + 1, code = ""),
                            totalDebits = parent.totalDebits + row.totalDebits, totalCredits = parent.totalCredits + row.totalCredits,
                            debitBalance = parent.debitBalance + row.debitBalance, creditBalance = parent.creditBalance + row.creditBalance,
                        )
                    }
                }
            }
            if (spec.group == "equity") {
                val openingNet = accounts.sumOf { a ->
                    val b = a.initialBalance ?: 0L
                    when (a.group) { "bank", "cash", "asset", "person", "expense" -> b; "liability", "income", "equity" -> -b; else -> 0L }
                } - loans.filter { it.alreadySpent == true }.sumOf { it.amount ?: 0L }
                if (openingNet > 0) rows += TrialBalanceRow("opening-equity-balance", "سرمایه اولیه (تراز افتتاحیه)", "3002", 2, "equity", "💰", 0L, openingNet, 0L, openingNet, null, emptyList(), false)
                else if (openingNet < 0) rows += TrialBalanceRow("opening-equity-balance", "کسری سرمایه اولیه (تراز افتتاحیه)", "3002", 2, "equity", "💰", 0L, 0L, -openingNet, 0L, null, emptyList(), false)
            }
            val row = TrialBalanceRow(
                spec.key, spec.label, null, 1, spec.group, null, rows.sumOf { it.totalDebits }, rows.sumOf { it.totalCredits }, rows.sumOf { it.debitBalance },
                rows.sumOf { it.creditBalance }, null, rows, rows.any { it.invalidAmount || it.children.any { c -> c.invalidAmount } },
            )
            totalDebits += row.totalDebits
            totalCredits += row.totalCredits
            debitBalance += row.debitBalance
            creditBalance += row.creditBalance
            invalid = invalid || row.invalidAmount
            row
        }
        return TrialBalanceReport(groups, totalDebits, totalCredits, debitBalance, creditBalance, invalid)
    }

    /** ردیف وام‌ها (B37 در Native؛ [webView] = همهٔ زمان‌ها). */
    fun loanRows(loans: List<Loan>, installments: List<Installment>, range: AdvancedPeriodRange, webView: Boolean): List<TrialBalanceRow> = loans.mapNotNull { loan ->
        val paidList = installments.filter { it.loanId == loan.id && it.status == "paid" }
        val amount = loan.amount ?: 0L
        val name = "${loan.name ?: ""}${if (loan.alreadySpent == true) " (تسهیلات اول دوره)" else ""}"
        val icon = loan.icon?.takeIf { it.isNotEmpty() } ?: "🏦"
        if (webView || all(range)) {
            val paid = paidList.sumOf { it.amount ?: 0L }
            val left = maxOf(0L, amount - paid)
            if (left > 0 || paid > 0) TrialBalanceRow("loan-${loan.id?.text}", name, "2003", 2, "liability", icon, paid, amount, 0L, left, null, emptyList(), false) else null
        } else {
            fun key(v: String?) = ReportCalendar.dateKey(v)
            val received = key(loan.receiveDate)
            if (range.end.isNotEmpty() && received.isNotEmpty() && received > range.end) return@mapNotNull null
            val paidToEnd = paidList.filter { range.end.isEmpty() || key(it.paidDate).isEmpty() || key(it.paidDate) <= range.end }.sumOf { it.amount ?: 0L }
            val paidInRange = paidList.filter { key(it.paidDate).isNotEmpty() && AdvancedPeriodRules.contains(range, key(it.paidDate)) }.sumOf { it.amount ?: 0L }
            val receivedInRange = if (received.isNotEmpty() && AdvancedPeriodRules.contains(range, received)) amount else 0L
            val left = maxOf(0L, amount - paidToEnd)
            if (left > 0 || paidToEnd > 0) TrialBalanceRow("loan-${loan.id?.text}", name, "2003", 2, "liability", icon, paidInRange, receivedInRange, 0L, left, null, emptyList(), false) else null
        }
    }

    /**
     * کد نمایش‌داده‌شدهٔ ردیف: لایهٔ 099 WebView کد حساب را هیچ‌جا نشان نمی‌دهد، پس فقط ردیف‌های بی حساب (وام‌ها ۲۰۰۳، سرمایهٔ
     * افتتاحیه ۳۰۰۲) کد را نگه می‌دارند.
     */
    fun shownCode(row: TrialBalanceRow): String? = row.code?.takeIf { it.isNotEmpty() && row.account == null }

    private fun matches(row: TrialBalanceRow, q: String) = row.name.lowercase().contains(q) || (row.code?.let { it.isNotEmpty() && it.contains(q) } ?: false)

    /** فیلتر جدول اصلی (`Ce`): «بدون صفر» سرفصل تمام‌صفر را پنهان می‌کند؛ جست‌وجو نام سرفصل یا نام/کد ردیف‌های آن. */
    fun filterGroups(groups: List<TrialBalanceRow>, search: String, noZero: Boolean): List<TrialBalanceRow> {
        val q = search.trim().lowercase()
        return groups.filter { g ->
            if (noZero && g.isZero) return@filter false
            q.isEmpty() || g.name.lowercase().contains(q) || g.children.any { matches(it, q) }
        }
    }

    /** فیلتر ردیف‌های پنجرهٔ سرفصل (`ge`). */
    fun filterRows(group: TrialBalanceRow, search: String, noZero: Boolean): List<TrialBalanceRow> {
        val q = search.trim().lowercase()
        return group.children.filter { r ->
            if (noZero && r.isZero) return@filter false
            q.isEmpty() || matches(r, q) || r.children.any { matches(it, q) }
        }
    }

    /** زیرحساب‌های نمایش‌داده‌شدهٔ یک ردیف باز (`Y`). */
    fun filterChildren(row: TrialBalanceRow, search: String, noZero: Boolean): List<TrialBalanceRow> {
        val q = search.trim().lowercase()
        return row.children.filter { c -> !(noZero && c.isZero) && (q.isEmpty() || matches(c, q)) }
    }

    /** ردیف‌هایی که با جست‌وجو خودکار باز می‌شوند (`useEffect` روی `N`). */
    fun autoExpanded(group: TrialBalanceRow, search: String): Set<String> {
        val q = search.trim().lowercase()
        if (q.isEmpty()) return emptySet()
        return group.children.filter { r -> r.children.any { matches(it, q) } }.map { it.id }.toSet()
    }

    private fun low(v: String?) = (v ?: "").trim().lowercase()

    /** «ریز صورتحساب [account]» (`xe`). */
    fun statement(account: Account, accounts: List<Account>, periodDocs: List<StatementDocument>, allDocs: List<LedgerDocument>): List<TrialStatementRow> {
        val tree = AccountTree(accounts)
        val names = tree.descendantsById[account.id] ?: setOf(low(account.name))
        // B156: شناسهٔ پیوند معتبر فقط همان سرفصل؛ بی‌شناسه با نام.
        val keys = tree.keysOf(account, names)
        fun has(v: String?, id: String?) = keys.has(tree.ref(v, id, ::low))
        val touching = periodDocs.filter { d ->
            val t = d.report.document
            has(t.account, t.accountId) || has(t.category, t.categoryId) || has(t.destinationAccount, t.destinationAccountId) || has(t.feeAccount, t.feeAccountId)
        }
        val sorted = JsArraySort.sorted(touching) { a, b -> TodayTransactionRules.compareKeysDesc(a.report.sortKey, b.report.sortKey) }
        return sorted.map { d ->
            val t = d.report.document
            val number = (t.documentNumber ?: t.id)?.text
            val reversedBy = if (t.isReversal) null
            else d.reversedByDocNumber?.takeIf { it.isNotEmpty() } ?: allDocs.firstOrNull { it.isReversal && it.reversalOfDocNumber?.text == number }?.let { it.documentNumber?.text }
            TrialStatementRow(
                t.position, t.title?.takeIf { it.isNotEmpty() } ?: t.category ?: "", ReportCalendar.dateKey(t.date), t.documentNumber?.text, t.amount ?: 0L, t.amount == null,
                t.type, t.isReversal, t.reversalOfDocNumber?.text, reversedBy,
            )
        }
    }
}

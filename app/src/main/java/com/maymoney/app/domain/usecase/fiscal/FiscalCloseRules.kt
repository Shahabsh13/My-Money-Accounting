package com.maymoney.app.domain.usecase.fiscal

import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.AccountBalance
import com.maymoney.app.domain.model.FiscalAccountLine
import com.maymoney.app.domain.model.FiscalCarriedBalance
import com.maymoney.app.domain.model.FiscalCloseDecision
import com.maymoney.app.domain.model.FiscalCloseLine
import com.maymoney.app.domain.model.FiscalClosePlan
import com.maymoney.app.domain.model.FiscalCloseRequest
import com.maymoney.app.domain.model.FiscalCloseSnapshot
import com.maymoney.app.domain.model.FiscalCloseSummary
import com.maymoney.app.domain.model.FiscalOpeningDocument
import com.maymoney.app.domain.model.FiscalYear
import com.maymoney.app.domain.model.FiscalYearWrite
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.usecase.ledger.AccountTree
import com.maymoney.app.domain.usecase.ledger.JsText
import com.maymoney.app.domain.usecase.ledger.LedgerBalanceCalculator
import kotlin.math.abs

/**
 * «بستن سال مالی» اتوماتیک و دستی (برگردان `G4`/`yS` در `067-inline.js`؛ فاز C، C-9 بخش ۲) با تصمیم‌های مالک ۲۰۲۶-۱۲-۲۹ و اصلاح‌های فقط
 * Native (ممیزی «فاز C — C-9»):
 * - **B128** سند افتتاحیه فقط رکورد سال تازه است (`openingDocument`)، نه سند زندهٔ دفتر؛ مانده‌ها فقط با `initialBalance` منتقل می‌شوند:
 *   هر سرفصل غیرموقت ماندهٔ «خودش» را می‌گیرد ([ownBalances]: ماندهٔ درختی منهای ماندهٔ درختی فرزندان مستقیم) تا ماندهٔ درختی همهٔ
 *   سرفصل‌ها پس از بستن دقیقاً همان ماندهٔ پایان سال باشد (WebView مانده‌ی درختی را روی والد و فرزند هر دو می‌گذاشت و سند انتقال زنده
 *   هم ثبت می‌کرد)؛ مقصد سود/زیان `+ net`؛ موقت‌ها ۰. پس از ساختن، مانده‌ها با موتور دفترکل بازسنجی می‌شوند و هر ناهمخوانی (نام تکراری،
 *   شاخهٔ موقت/دائم درهم) ⇒ هیچ نوشتن و پیام [STRUCTURE_MISMATCH].
 * - **B131** سود/زیان با ماندهٔ علامت‌دار حساب‌های موقت (WebView `Math.abs`).
 * - **B132** سال فعال بسته (همهٔ دوره‌ها بسته) هرگز دوباره بسته نمی‌شود ([ALL_CLOSED]).
 * - **B133** جمع درآمد/هزینه از ماندهٔ «خودِ» هر سرفصل موقت (WebView والد و فرزند را دوبار می‌شمرد: «خوراک» ۵٬۸۹۰٬۰۰۰ + «نان و لبنیات» ۱٬۳۲۰٬۰۰۰).
 * - **B134** سرفصل‌های غیرفعال هم بسته/منتقل می‌شوند (WebView `!N.active` را کنار می‌گذاشت و مانده‌شان گم می‌شد).
 * - **B135** شناسهٔ سال تازه `fy-<سال>` اگر دورهٔ دیگری داشت، دوره پاک نمی‌شود و شناسهٔ یکتا `fy-<سال>-<Date.now()>` می‌گیرد؛ کلید
 *   غیرعددی شمارهٔ سند در بیشینه نادیده گرفته می‌شود (WebView `NaN`).
 * - **B136** حساب مقصد سود/زیان که در سرفصل‌ها نیست ⇒ هیچ نوشتن و پیام (WebView سود را روی حساب ناموجود می‌گذاشت و گم می‌شد).
 */
object FiscalCloseRules {
    const val CLOSING_CATEGORY = "بستن حساب‌ها"
    const val OPENING_CATEGORY = "سند افتتاحیه"
    const val ALL_CLOSED = "همهٔ دوره‌های مالی بسته شده‌اند؛ برای ادامه، یک دوره مالی جدید تعریف کنید."
    const val STRUCTURE_MISMATCH =
        "ساختار سرفصل‌ها (نام تکراری یا حساب موقت و دائم در یک شاخه) اجازهٔ انتقال دقیق مانده‌ها را نمی‌دهد؛ سال مالی بسته نشد."
    const val AUTO_ERROR_PREFIX = "خطا در بستن سال مالی: "
    const val MANUAL_ERROR_PREFIX = "خطا در ثبت بستن دستی: "
    private const val YEAR_PREFIX = "سال مالی"
    private val PERMANENT_GROUPS = setOf("bank", "cash", "asset", "person", "liability", "equity")

    fun missingDestination(name: String): String = "حساب «$name» برای انتقال سود/زیان در سرفصل‌ها وجود ندارد؛ ابتدا آن را تعریف کنید."

    fun isTemporary(group: String?): Boolean = group == "income" || group == "expense"

    /** پیام موفقیت `G4` (اتوماتیک `Oe`، دستی `$e`). */
    fun toast(mode: String, title: String): String =
        if (mode == FiscalCloseRequest.MANUAL) "عملیات بستن دستی به پایان رسید و «$title» فعال شد ✓"
        else "سال مالی با موفقیت بسته شد و «$title» ایجاد گردید ✓"

    /** پیشوند پیام خطای `catch` همان کنش. */
    fun errorPrefix(mode: String): String = if (mode == FiscalCloseRequest.MANUAL) MANUAL_ERROR_PREFIX else AUTO_ERROR_PREFIX

    // ---- مانده‌ها --------------------------------------------------------------------------------------------------

    /**
     * ماندهٔ «خودِ» هر سرفصل: ماندهٔ درختی ([balances]، `Nr`) منهای ماندهٔ درختی فرزندان مستقیم نام‌دار (`parentId === id`، مثل
     * `buildAccountTree`). جمع آن روی هر شاخه همان ماندهٔ درختی ریشهٔ شاخه است.
     */
    fun ownBalances(accounts: List<Account>, balances: List<AccountBalance>): LongArray {
        val own = LongArray(accounts.size) { balances.getOrNull(it)?.balance ?: 0L }
        val byId = HashMap<LegacyId, MutableList<Int>>()
        accounts.forEachIndexed { i, a -> a.id?.let { byId.getOrPut(it) { mutableListOf() }.add(i) } }
        accounts.forEachIndexed { i, a ->
            if (a.name.isNullOrEmpty()) return@forEachIndexed
            val parent = a.parentId ?: return@forEachIndexed
            val child = balances.getOrNull(i)?.balance ?: 0L
            byId[parent]?.forEach { p -> if (p != i) own[p] -= child }
        }
        return own
    }

    /** جمع‌های Native پیش‌نمایش/بستن: درآمد و هزینه از ماندهٔ خودِ همهٔ سرفصل‌های موقت (فعال یا نه؛ B131/B133/B134). */
    fun totals(accounts: List<Account>, balances: List<AccountBalance>): Pair<Long, Long> {
        val own = ownBalances(accounts, balances)
        var income = 0L
        var expense = 0L
        accounts.forEachIndexed { i, a ->
            when (a.group) {
                "income" -> income += own[i]
                "expense" -> expense += own[i]
            }
        }
        return income to expense
    }

    /**
     * ردیف‌های تراز آزمایشی Native: موقت با ماندهٔ درختی علامت‌دار ناصفر (B131)، دائم با ماندهٔ ناصفر یا (`parentId !== null` و گردش)؛
     * همهٔ سرفصل‌ها، فعال یا نه (B134). ماهیت دائم مثل `yS`.
     */
    fun lines(accounts: List<Account>, balances: List<AccountBalance>, explicitRoots: Set<Int>): Pair<List<FiscalAccountLine>, List<FiscalAccountLine>> {
        val temporary = ArrayList<FiscalAccountLine>()
        val permanent = ArrayList<FiscalAccountLine>()
        accounts.forEachIndexed { index, account ->
            val balance = balances.getOrNull(index) ?: return@forEachIndexed
            val group = account.group
            if (isTemporary(group)) {
                if (balance.balance != 0L) temporary.add(line(account, balance.balance, debit = true, invalid = balance.invalidAmount))
            } else if (group in PERMANENT_GROUPS) {
                val amount = balance.balance
                if (amount != 0L || (index !in explicitRoots && balance.entriesCount > 0L)) {
                    val debit = if (group == "liability" || group == "equity") false else amount >= 0L
                    permanent.add(line(account, amount, debit, balance.invalidAmount))
                }
            }
        }
        return temporary to permanent
    }

    private fun line(account: Account, amount: Long, debit: Boolean, invalid: Boolean) = FiscalAccountLine(
        accountId = account.id,
        name = account.name,
        code = account.code,
        group = account.group,
        isSubsidiary = account.parentId != null,
        endingBalance = amount,
        debitNature = debit,
        invalidAmount = invalid,
    )

    /** `yS` پیش‌فرض مقصد: نخستین «سرمایه» که نامش «انباشته» دارد، وگرنه «سود (زیان) انباشته». */
    fun defaultDestination(accounts: List<Account>): String =
        accounts.firstOrNull { it.group == "equity" && (it.name ?: "").contains("انباشته") }?.name?.takeIf { it.isNotEmpty() }
            ?: FiscalYearPageRules.DEFAULT_PROFIT_DESTINATION

    // ---- طرح بستن -------------------------------------------------------------------------------------------------

    /**
     * طرح «بستن سال مالی» سال فعال `Iq` روی [snapshot] (مانده‌ها `Nr` در `snapshot.balances`) و درخواست [request].
     * [today] امروز تهران، [nowMillis] `__hesabnoNextId()` (سند اختتامیه؛ سند افتتاحیه `+ 2` مثل فراخوانی دوم `+ 1`).
     */
    fun plan(snapshot: FiscalCloseSnapshot, request: FiscalCloseRequest, today: String, nowMillis: Long): FiscalCloseDecision {
        val balances = snapshot.balances
        val explicitRoots = snapshot.explicitRoots
        val periods = FiscalYearPageRules.displayPeriods(snapshot.periods, today)
        val active = FiscalYearPageRules.active(periods, snapshot.activeIdRaw)
        if (active.isClosed) return FiscalCloseDecision.Refuse(ALL_CLOSED)
        val accounts = snapshot.accounts
        val destination = request.profitDestinationAccount.nonEmpty() ?: defaultDestination(accounts)
        val destinationIndex = accounts.indexOfFirst { it.name == destination }
        if (destinationIndex < 0) return FiscalCloseDecision.Refuse(missingDestination(destination))

        val startYear = FiscalYearPageRules.yearOf(active.year.startDate, today)
        val nextYear = startYear + 1
        val closingDate = request.closingDate.nonEmpty() ?: active.year.endDate.nonEmpty() ?: "$startYear/12/" + lastDay(startYear)
        val newTitle = request.newYearTitle.nonEmpty() ?: "$YEAR_PREFIX $nextYear"
        val newStart = request.newYearStartDate.nonEmpty() ?: "$nextYear/01/01"
        val newEnd = request.newYearEndDate.nonEmpty() ?: "$nextYear/12/" + lastDay(nextYear)

        val (income, expense) = totals(accounts, balances)
        val net = income - expense
        val (temporary, permanent) = lines(accounts, balances, explicitRoots)
        val temporaryLines = temporary.map { FiscalCloseLine(it.accountId, it.name, it.code, it.group, it.endingBalance, closedAmount = it.endingBalance) }
        val permanentLines = permanent.map {
            FiscalCloseLine(it.accountId, it.name, it.code, it.group, it.endingBalance, openingBalance = it.endingBalance, nature = if (it.debitNature) "debit" else "credit")
        }
        val transferred = permanentLines.sumOf { if (it.endingBalance > 0L) it.endingBalance else 0L }

        // B128: مانده‌ی خودِ هر سرفصل غیرموقت؛ موقت‌ها ۰؛ مقصد + net.
        val own = ownBalances(accounts, balances)
        val carried = accounts.mapIndexed { i, a ->
            if (isTemporary(a.group)) a.copy(initialBalance = 0L)
            else {
                val value = own[i] + if (i == destinationIndex) net else 0L
                if (a.initialBalance == null && value == 0L) a else a.copy(initialBalance = value)
            }
        }
        if (!verified(accounts, balances, carried, destination, net)) return FiscalCloseDecision.Refuse(STRUCTURE_MISMATCH)

        var newId = "fy-" + FiscalYearPageRules.yearOf(newStart, today)
        if (periods.any { it !== active && it.year.id == LegacyId(newId, false) }) newId = "$newId-$nowMillis" // B135

        val activeTitle = active.year.title.orEmpty()
        val notes = request.closingNotes.nonEmpty()
        val closingNumber = nextDocumentNumber(snapshot.transactions)
        val closingDocument = Transaction(
            position = snapshot.transactions.size,
            id = LegacyId(nowMillis.toString(), true),
            documentNumber = LegacyId(closingNumber.toString(), true),
            title = "سند اختتامیه $activeTitle",
            category = CLOSING_CATEGORY,
            amount = abs(net),
            date = closingDate,
            time = "23:59",
            type = if (net >= 0L) "income" else "expense",
            method = null,
            account = destination,
            destinationAccount = null,
            project = null,
            familyMember = null,
            notes = notes ?: ("بستن خودکار حساب‌های موقت و صدور سند اختتامیه $activeTitle · سود/زیان: " + if (net >= 0L) "سود خالص" else "زیان خالص"),
            description = null,
            hasManualDescription = null,
            attachment = null,
            isCompound = null,
            compoundSourcesJson = null,
            compoundDestinationsJson = null,
            isReversal = null,
            reversalOfDocNumber = null,
            reversedByDocNumber = null,
            feeAmount = null,
            feeAccount = null,
            isRefundReceipt = null,
            refundCategoryGroup = null,
            check = null,
            extraJson = null,
        )
        val opening = FiscalOpeningDocument(
            id = LegacyId((nowMillis + 2).toString(), true),
            documentNumber = 1L,
            title = "سند افتتاحیه $newTitle",
            category = OPENING_CATEGORY,
            account = permanentLines.firstOrNull { it.group == "bank" }?.accountName ?: "صندوق اصلی",
            destinationAccount = destination,
            amount = transferred,
            type = "transfer",
            date = newStart,
            time = "08:00",
            notes = "سند افتتاحیه و انتقال مانده حساب‌های دائم از $activeTitle به $newTitle",
            lines = permanentLines,
        )
        val summary = FiscalCloseSummary(
            totalIncome = income,
            totalExpense = expense,
            netProfitLoss = net,
            profitDestinationAccount = destination,
            totalPermanentTransferred = transferred,
            permanentAccounts = permanentLines,
            temporaryAccounts = temporaryLines,
            closingDate = closingDate,
        )
        val fresh = FiscalYear(
            position = 0,
            id = LegacyId(newId, false),
            title = newTitle,
            startDate = newStart,
            endDate = newEnd,
            isClosed = false,
            status = "active",
            previousFiscalYearId = active.year.id,
            closedBy = null,
            closingDocNumber = null,
            summaryJson = null,
            archivedTransactionsJson = null,
            extraJson = null,
        )
        val closed = FiscalYearWrite(
            year = active.year.copy(position = 1, isClosed = true, status = "closed", closedBy = request.mode, closingDocNumber = LegacyId(closingNumber.toString(), true)),
            closedAt = "$closingDate 23:59",
            openingDocNumber = 1L,
            closingNotes = notes ?: ("بستن سال مالی به صورت " + if (request.mode == FiscalCloseRequest.AUTO) "خودکار" else "دستی"),
            nextFiscalYearId = newId,
            summary = summary,
            archivedTransactions = snapshot.transactions + closingDocument,
            archivedAccounts = accounts,
            carriedBalances = carried.map { FiscalCarriedBalance(it.id, it.initialBalance) },
        )
        val others = periods.filter { it !== active }.mapIndexed { i, p -> FiscalYearWrite(p.year.copy(position = i + 2)) }
        val plan = FiscalClosePlan(
            periods = listOf(FiscalYearWrite(fresh, openingDocument = opening), closed) + others,
            activeId = newId,
            accounts = carried,
            newYearTitle = newTitle,
            toast = toast(request.mode, newTitle),
        )
        return FiscalCloseDecision.Close(plan)
    }

    /**
     * بازسنجی B128 با موتور دفترکل: پس از بستن (بی هیچ سند زنده) ماندهٔ درختی هر سرفصل غیرموقت = ماندهٔ پایان سال (+ net برای مقصد و
     * نیاکانش) و هر سرفصل موقت ۰.
     */
    fun verified(accounts: List<Account>, balances: List<AccountBalance>, carried: List<Account>, destination: String, net: Long): Boolean {
        val after = LedgerBalanceCalculator.balancesForAll(carried, emptyList())
        val tree = AccountTree(accounts)
        val destinationKey = JsText.nameKey(destination)
        return accounts.indices.all { i ->
            val a = accounts[i]
            val expected = if (isTemporary(a.group)) 0L
            else (balances.getOrNull(i)?.balance ?: 0L) + if (tree.descendantsById[a.id]?.contains(destinationKey) == true) net else 0L
            after.getOrNull(i)?.balance == expected
        }
    }

    /** `o.reduce((he, ae) => Math.max(he, ae.documentNumber || ae.id || 0), 0) + 1`؛ کلید غیرعددی نادیده (B135؛ WebView `NaN`). */
    fun nextDocumentNumber(transactions: List<Transaction>): Long {
        var max = 0L
        for (t in transactions) {
            val key = truthy(t.documentNumber) ?: truthy(t.id) ?: continue
            val value = key.trim().toLongOrNull() ?: key.trim().toDoubleOrNull()?.takeIf { it == Math.floor(it) && !it.isInfinite() }?.toLong() ?: continue
            if (value > max) max = value
        }
        return max + 1
    }

    /** کلید سند `documentNumber || id` (truthy جاوااسکریپت؛ رشتهٔ «0» truthy است). */
    fun documentKey(t: Transaction): String? = truthy(t.documentNumber) ?: truthy(t.id)

    private fun truthy(id: LegacyId?): String? {
        if (id == null || id.text.isEmpty()) return null
        if (id.isNumber && id.text.toDoubleOrNull() == 0.0) return null
        return id.text
    }

    private fun String?.nonEmpty(): String? = this?.takeIf { it.isNotEmpty() }

    private fun lastDay(year: Int): String = com.maymoney.app.domain.JalaliCalendar.daysInMonth(year, 12).toString().padStart(2, '0')
}

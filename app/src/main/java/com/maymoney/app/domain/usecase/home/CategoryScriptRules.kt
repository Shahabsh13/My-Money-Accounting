package com.maymoney.app.domain.usecase.home

import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.CategoryBarItem
import com.maymoney.app.domain.model.LedgerDocument
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.usecase.ledger.JsText
import com.maymoney.app.domain.usecase.ledger.LedgerStep
import java.util.Locale

/**
 * قواعد اسکریپت `159-hesabno-horizontal-category-compound-split` (ردیف‌های دیدنی نمودار افقی سرفصل‌ها)،
 * یک‌به‌یک: تطبیق سرفصل با نام/شناسه (`accountFor`، اولین مورد)، `totalsFor`، برگشت سند با منفی کردن سند اصلی، تقسیم
 * سند مرکب بین ردیف‌ها و «سایر …»، و ۷ سرفصل بزرگ‌تر.
 *
 * تصمیم صاحب پروژه (۱۴۰۵/۰۹/۲۰، سؤال ۱ گذر ناسازگاری‌ها): قاعدهٔ `Cs` هسته همه‌جا معیار است — هر چک برگشتی/لغوشده
 * (`debtCanceled`، `bounced`/`refunded`/`returned`/… یا متن «برگشت/مسترد»؛ [LedgerStep.isCanceledCheck]) اصل سند را خنثی
 * می‌کند و فقط کارمزد می‌ماند، هم در سند ساده و هم مرکب. `totalsFor` اسکریپت 159 فقط `bounced` سند ساده را حذف می‌کرد
 * ([webViewTotalsFor] همان رفتار را برای سند آزمون مرجع نگه می‌دارد).
 */
object CategoryScriptRules {
    private val loanPattern = Regex("(وام|تسهیلات)")

    /** `clean`: جمع کردن فاصله‌ها و trim (null یعنی رشتهٔ خالی). */
    fun clean(value: String?): String = TodayTransactionRules.clean(value)

    /** `asciiDigits`. */
    fun asciiDigits(value: String?): String = TodayTransactionRules.digits(value.orEmpty())

    /** `normalizedDate`: پیشوند `yyyy/m/d` با ارقام لاتین و صفر جلو؛ رشتهٔ خالی اگر جور نباشد. */
    fun normalizedDate(value: String?): String {
        val match = Regex("""^(\d{4})/(\d{1,2})/(\d{1,2})""").find(asciiDigits(value).replace('-', '/')) ?: return ""
        val (y, m, d) = match.destructured
        return "$y/${m.padStart(2, '0')}/${d.padStart(2, '0')}"
    }

    /** `accountFor`: اولین سرفصل با نام برابر (بی‌حساسیت به حروف) یا `String(id) === asciiDigits(reference)`. */
    fun accountFor(reference: String?, accounts: List<Account>): Account? {
        val name = clean(reference).lowercase(Locale.ROOT)
        val id = asciiDigits(reference)
        return accounts.firstOrNull { account ->
            clean(account.name).lowercase(Locale.ROOT) == name || (account.id?.text ?: "undefined") == id
        }
    }

    /**
     * B156: سرفصل فیلد سند با شناسهٔ پیوند [linkId] اگر معتبر است (سرفصلی با همین شناسه و همان نام)، وگرنه [accountFor] با نام (اولین
     * هم‌نام). پس «مسکن» هزینه و «مسکن» درآمد دیگر گروه هم را نمی‌گیرند.
     */
    private fun linkedAccount(reference: String?, linkId: String?, accounts: List<Account>): Account? {
        if (linkId != null) {
            val linked = accounts.filter { it.id?.text == linkId }
            if (linked.size == 1 && JsText.nameKey(linked[0].name) == JsText.nameKey(reference)) return linked[0]
        }
        return accountFor(reference, accounts)
    }

    private fun groupOf(reference: String?, accounts: List<Account>, linkId: String? = null): String =
        linkedAccount(reference, linkId, accounts)?.let { clean(it.group).lowercase(Locale.ROOT) }.orEmpty()

    private fun categoryName(reference: String?, accounts: List<Account>, fallback: String): String {
        val accountName = accountFor(reference, accounts)?.name
        return clean(accountName?.takeIf { it.isNotEmpty() } ?: reference?.takeIf { it.isNotEmpty() } ?: fallback)
    }

    private fun otherCategory(name: String?, expense: Boolean): String {
        val value = clean(name)
        if (expense && (value == "پرداخت مرکب" || value == "سند مرکب")) return "سایر هزینه‌ها"
        if (!expense && (value == "دریافت مرکب" || value == "سند مرکب")) return "سایر درآمدها"
        return value.ifEmpty { if (expense) "سایر هزینه‌ها" else "سایر درآمدها" }
    }

    /**
     * (درآمد، هزینه) Native: سند با چک برگشتی/لغوشده (قاعدهٔ `Cs`) فقط کارمزدش را دارد (همان علامت 159)؛ بقیه
     * [webViewTotalsFor].
     */
    fun totalsFor(t: LedgerDocument, accounts: List<Account>): Pair<Long, Long> {
        if (LedgerStep.isCanceledCheck(t.hasCheck, t.checkStatus, t.checkDebtCanceled)) {
            return 0L to (t.feeAmount ?: 0L) * (if (t.isReversal) -1L else 1L)
        }
        return webViewTotalsFor(t, accounts)
    }

    /** `totalsFor` خود 159 (فقط سند): (درآمد، هزینه). مبالغ نامعتبر صفرند (`Number(...) || 0`)؛ فقط `bounced` ساده لغو. */
    fun webViewTotalsFor(t: LedgerDocument, accounts: List<Account>): Pair<Long, Long> {
        var income = 0L
        val direction = if (t.isReversal) -1L else 1L
        var expense = (t.feeAmount ?: 0L) * direction
        if (t.isCompound) {
            t.sources.forEach { leg ->
                if (!leg.account.isNullOrEmpty() && groupOf(leg.account, accounts, leg.accountId) == "income") income += (leg.amount ?: 0L) * direction
            }
            t.destinations.forEach { leg ->
                if (!leg.account.isNullOrEmpty() && groupOf(leg.account, accounts, leg.accountId) == "expense") expense += (leg.amount ?: 0L) * direction
            }
            return income to expense
        }
        val group = groupOf(t.category, accounts, t.categoryId)
        val isPerson = linkedAccount(t.category, t.categoryId, accounts)?.group == "person"
        val bounced = t.hasCheck && t.checkStatus == "bounced"
        val amount = t.amount ?: 0L
        if (t.type == "income") {
            if (!bounced && (group == "income" || (group.isEmpty() && !isPerson && !t.isReversal))) income += amount
            else if (!bounced && (group == "expense" || t.isReversal)) expense -= amount
        } else if (t.type == "expense") {
            if (!bounced && (group == "expense" || (group.isEmpty() && !isPerson && !t.isReversal))) expense += amount
            else if (!bounced && (group == "income" || t.isReversal)) income -= amount
        }
        return income to expense
    }

    /** نتیجهٔ `categoryTotals`: (مخرج درصدها، ردیف‌ها). */
    data class Result(val total: Long, val items: List<CategoryBarItem>)

    /**
     * `categoryTotals` برای [expense] (هزینه) یا درآمد. [documents] اسناد بازه‌اند (تاریخ از قبل با [normalizedDate]
     * سنجیده شده)؛ [reversalSource] سند اصلی یک سند برگشتی را با `String(reversalOfDocNumber)` برمی‌گرداند.
     */
    fun categoryTotals(
        documents: List<LedgerDocument>,
        accounts: List<Account>,
        expense: Boolean,
        reversalSource: (LedgerDocument) -> LedgerDocument?,
    ): Result {
        val mode = if (expense) "expense" else "income"
        val buckets = LinkedHashMap<String, Long>()
        fun add(name: String, amount: Long) {
            val key = clean(name)
            if (key.isEmpty() || amount == 0L) return
            buckets[key] = (buckets[key] ?: 0L) + amount
        }
        var total = 0L
        for (t in documents) {
            val source = if (t.isReversal && t.reversalOfDocNumber != null) reversalSource(t) else null
            val basis = source ?: t
            val sign = if (source != null) -1L else 1L
            val (income, exp) = totalsFor(basis, accounts)
            val value = (if (expense) exp else income) * sign
            if (value == 0L) continue
            total += value
            if (basis.isCompound && !LedgerStep.isCanceledCheck(basis.hasCheck, basis.checkStatus, basis.checkDebtCanceled)) {
                val legs = if (expense) basis.destinations else basis.sources
                var distributed = 0L
                legs.forEach { leg ->
                    if (leg.account.isNullOrEmpty() || groupOf(leg.account, accounts, leg.accountId) != mode) return@forEach
                    val amount = (leg.amount ?: 0L) * sign
                    add(otherCategory(categoryName(leg.account, accounts, ""), expense), amount)
                    distributed += amount
                }
                val fee = if (expense) (basis.feeAmount ?: 0L) * sign else 0L
                if (fee != 0L) {
                    add(categoryName(basis.feeAccount, accounts, FEE_CATEGORY), fee)
                    distributed += fee
                }
                if (value != distributed) add(otherCategory(basis.category, expense), value - distributed)
                continue
            }
            if (expense) {
                val fee = (basis.feeAmount ?: 0L) * sign
                if (fee != 0L) add(categoryName(basis.feeAccount, accounts, FEE_CATEGORY), fee)
                val principal = value - fee
                if (principal != 0L && basis.type != "transfer") {
                    add(otherCategory(basis.category?.takeIf { it.isNotEmpty() } ?: basis.destinationAccount, expense), principal)
                }
            } else {
                add(otherCategory(basis.category?.takeIf { it.isNotEmpty() } ?: basis.account, expense), value)
            }
        }
        val items = buckets.entries
            .filter { it.value > 0L }
            .sortedByDescending { it.value }
            .take(MAX_ITEMS)
            .map { (name, amount) ->
                CategoryBarItem(
                    name = name,
                    amount = amount,
                    picture = clean(accountFor(name, accounts)?.picture).ifEmpty { null },
                    loanLogo = loanPattern.containsMatchIn(clean(name)),
                )
            }
        return Result(maxOf(0L, total), items)
    }

    /** `String(candidate.documentNumber != null ? candidate.documentNumber : candidate.id)`. */
    fun documentKey(t: Transaction): String? = t.documentNumber?.text ?: t.id?.text

    private const val MAX_ITEMS = 7
    const val FEE_CATEGORY = "هزینه کارمزد و بهره"
}

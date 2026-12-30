package com.maymoney.app.domain.usecase.ledger

import com.maymoney.app.domain.model.AccountLinkCounts
import com.maymoney.app.domain.model.AccountLinkField
import com.maymoney.app.domain.model.AccountLinkPlan
import com.maymoney.app.domain.model.AccountLinkTarget
import com.maymoney.app.domain.model.DocumentAccountRefs
import com.maymoney.app.domain.model.LegAccountRef
import com.maymoney.app.domain.model.LinkFieldPlan
import com.maymoney.app.domain.model.LinkFieldRef

/**
 * B155 — پیوند سند به سرفصل با شناسهٔ پایدار به‌جای نام.
 *
 * WebView در سند فقط نام سرفصل را نگه می‌دارد (`account`، `destinationAccount`، `category`، `feeAccount`، `check.linkedBank` و حساب
 * اقلام سند مرکب)؛ تغییر نام سرفصل پیوند اسناد را می‌شکند و نام تکراری اسناد دو سرفصل را قاطی می‌کند. Native کنار هر نام شناسهٔ
 * سرفصل را هم ذخیره می‌کند. این کلاس قاعدهٔ خالص «نام ⇒ شناسه» است که مهاجرت پایگاه (۱ ⇒ ۲)، نوشتن اسناد، بازیابی پشتیبان و تغییر
 * نام همه از آن استفاده می‌کنند:
 *
 * - تطبیق نام مثل دفترکل با `nameKey` (trim + lowercase).
 * - سرفصل بی‌شناسه یا با شناسهٔ تکراری (دادهٔ قدیمی) پیوندپذیر نیست.
 * - نام تکراری میان گروه‌ها با فیلد و نوع سند جدا می‌شود (مثلاً «مسکن» در `category` سند هزینه ⇒ سرفصل هزینه، در سند درآمد ⇒
 *   سرفصل درآمد): گروه‌ها به ترتیب ترجیح بررسی می‌شوند و نخستین ردیفی که نامزد دارد باید دقیقاً یک نامزد داشته باشد؛ وگرنه مبهم است
 *   و شناسه null می‌ماند (رفتار با نام، مثل پیش).
 * - شناسهٔ موجود تا وقتی سرفصلش هنوز همان نام فیلد را دارد نگه داشته می‌شود (پیوند ثبت‌شده با افزودن سرفصل هم‌نام بعدی گم نمی‌شود).
 */
class AccountLinkResolver(targets: List<AccountLinkTarget>) {
    private val linkable: List<AccountLinkTarget>
    private val byId: Map<String, AccountLinkTarget>
    private val byName: Map<String, List<AccountLinkTarget>>
    private val allNames: Set<String>

    init {
        val idCounts = targets.mapNotNull { it.id }.groupingBy { it }.eachCount()
        linkable = targets.filter { it.id != null && idCounts[it.id] == 1 }
        byId = linkable.associateBy { it.id!! }
        byName = linkable.filter { JsText.nameKey(it.name).isNotEmpty() }.groupBy { JsText.nameKey(it.name) }
        allNames = targets.map { JsText.nameKey(it.name) }.filter { it.isNotEmpty() }.toSet()
    }

    /** وضعیت یک نام: پیوند خورد، مبهم، بی سرفصل یا خالی. */
    enum class Status { LINKED, AMBIGUOUS, UNMATCHED, EMPTY }

    /** شناسهٔ پیوند [name] در [field] سندی از نوع [type]، با نگه داشتن [currentId] اگر هنوز معتبر است؛ و وضعیت آن. */
    fun match(name: String?, currentId: String?, field: AccountLinkField, type: String?): Pair<String?, Status> {
        val key = JsText.nameKey(name)
        if (key.isEmpty()) return null to Status.EMPTY
        if (currentId != null && byId[currentId]?.let { JsText.nameKey(it.name) == key } == true) return currentId to Status.LINKED
        val candidates = byName[key]
        if (candidates.isNullOrEmpty()) return null to if (key in allNames) Status.AMBIGUOUS else Status.UNMATCHED
        if (candidates.size == 1) return candidates[0].id to Status.LINKED
        val seen = HashSet<String?>()
        for (tier in tiers(field, type)) {
            seen += tier
            val inTier = candidates.filter { it.group in tier }
            if (inTier.size == 1) return inTier[0].id to Status.LINKED
            if (inTier.size > 1) return null to Status.AMBIGUOUS
        }
        val rest = candidates.filter { it.group !in seen }
        return if (rest.size == 1) rest[0].id to Status.LINKED else null to Status.AMBIGUOUS
    }

    /** فقط شناسه (بی وضعیت). */
    fun resolve(name: String?, currentId: String?, field: AccountLinkField, type: String?): String? = match(name, currentId, field, type).first

    /** آیا [id] شناسهٔ یکتای یک سرفصل است (پیوندپذیر)؟ */
    fun isLinkable(id: String?): Boolean = id != null && byId.containsKey(id)

    /**
     * گذر پیوند روی [documents] و [legs]: شناسهٔ هر نام (با نگه داشتن پیوند معتبر)؛ خروجی فقط سطرهای تغییرکرده و شمارش همهٔ نام‌ها.
     * `check.linkedBank` فقط وقتی سند شیء چک دارد.
     */
    fun relink(documents: List<DocumentAccountRefs>, legs: List<LegAccountRef>): AccountLinkPlan {
        var linked = 0
        var ambiguous = 0
        var unmatched = 0
        val ambiguousNames = sortedSetOf<String>()
        fun count(name: String?, status: Status) {
            when (status) {
                Status.LINKED -> linked++
                Status.AMBIGUOUS -> { ambiguous++; ambiguousNames += JsText.trim(name.orEmpty()) }
                Status.UNMATCHED -> unmatched++
                Status.EMPTY -> Unit
            }
        }
        fun link(name: String?, current: String?, field: AccountLinkField, type: String?): String? {
            val (id, status) = match(name, current, field, type)
            count(name, status)
            return id
        }
        val changedDocuments = documents.mapNotNull { d ->
            val next = d.copy(
                accountId = link(d.account, d.accountId, AccountLinkField.ACCOUNT, d.type),
                destinationAccountId = link(d.destinationAccount, d.destinationAccountId, AccountLinkField.DESTINATION, d.type),
                categoryId = link(d.category, d.categoryId, AccountLinkField.CATEGORY, d.type),
                feeAccountId = link(d.feeAccount, d.feeAccountId, AccountLinkField.FEE_ACCOUNT, d.type),
                checkLinkedBankId = if (d.hasCheck) link(d.checkLinkedBank, d.checkLinkedBankId, AccountLinkField.CHECK_LINKED_BANK, d.type) else null,
            )
            next.takeIf { it != d }
        }
        val changedLegs = legs.mapNotNull { l ->
            val field = if (l.side == SIDE_SOURCE) AccountLinkField.SOURCE_LEG else AccountLinkField.DESTINATION_LEG
            val next = l.copy(accountId = link(l.account, l.accountId, field, l.type))
            next.takeIf { it != l }
        }
        return AccountLinkPlan(changedDocuments, changedLegs, AccountLinkCounts(linked, ambiguous, unmatched, ambiguousNames.toList()))
    }

    /**
     * B156: گذر پیوند روی نام‌های بیرون از اسناد ([LinkFieldRef]: بودجه، دوره‌ای، میانبر، وام، قسط و …) با همان قاعده؛ خروجی فقط مرجع‌های
     * تغییرکرده و شمارش همهٔ نام‌ها.
     */
    fun relinkFields(refs: List<LinkFieldRef>): LinkFieldPlan {
        var linked = 0
        var ambiguous = 0
        var unmatched = 0
        val ambiguousNames = sortedSetOf<String>()
        val changed = refs.mapNotNull { r ->
            val (id, status) = match(r.name, r.id, r.field, r.type)
            when (status) {
                Status.LINKED -> linked++
                Status.AMBIGUOUS -> { ambiguous++; ambiguousNames += JsText.trim(r.name.orEmpty()) }
                Status.UNMATCHED -> unmatched++
                Status.EMPTY -> Unit
            }
            r.copy(id = id).takeIf { it != r }
        }
        return LinkFieldPlan(changed, AccountLinkCounts(linked, ambiguous, unmatched, ambiguousNames.toList()))
    }

    private companion object {
        const val SIDE_SOURCE = "source"
        val WALLET: Set<String?> = setOf("bank", "cash", "asset", "person")
        val BALANCE: Set<String?> = WALLET + setOf("liability", "equity")
        val EXPENSE: Set<String?> = setOf("expense")
        val INCOME: Set<String?> = setOf("income")
        val PROFIT_LOSS: Set<String?> = EXPENSE + INCOME

        /**
         * ردیف‌های ترجیح گروه: `account`/`destinationAccount` کیف پول/طرف حساب، سپس بدهی/سرمایه، سپس هزینه/درآمد؛ `category` سند
         * هزینه ⇒ هزینه، سند درآمد ⇒ درآمد؛ `feeAccount` بانک/صندوق/دارایی سپس هزینه؛ `check.linkedBank` بانک؛ اقلام سند مرکب مثل
         * فرم (پرداخت: مبدأ کیف پول، مقصد هزینه؛ دریافت: مبدأ درآمد، مقصد کیف پول).
         */
        fun tiers(field: AccountLinkField, type: String?): List<Set<String?>> = when (field) {
            AccountLinkField.ACCOUNT, AccountLinkField.DESTINATION -> listOf(WALLET, setOf("liability", "equity"), PROFIT_LOSS)
            AccountLinkField.CATEGORY -> when (type) {
                "expense" -> listOf(EXPENSE, BALANCE, INCOME)
                "income" -> listOf(INCOME, BALANCE, EXPENSE)
                else -> listOf(BALANCE, PROFIT_LOSS)
            }
            AccountLinkField.FEE_ACCOUNT -> listOf(setOf("bank", "cash", "asset"), EXPENSE, BALANCE + INCOME)
            AccountLinkField.CHECK_LINKED_BANK -> listOf(setOf("bank"), setOf("cash", "asset"), BALANCE + PROFIT_LOSS)
            AccountLinkField.SOURCE_LEG -> if (type == "income") listOf(INCOME, BALANCE, EXPENSE) else listOf(BALANCE, PROFIT_LOSS)
            AccountLinkField.DESTINATION_LEG -> if (type == "expense") listOf(EXPENSE, BALANCE, INCOME) else listOf(BALANCE, PROFIT_LOSS)
        }
    }
}

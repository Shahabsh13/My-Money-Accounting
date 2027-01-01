package com.maymoney.app.domain.usecase.transactions

import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.PickerAccount
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.model.TransactionDraft
import com.maymoney.app.domain.model.TransactionDraftError
import com.maymoney.app.domain.model.TransactionListKey
import com.maymoney.app.domain.model.TransactionTemplate

/**
 * قواعد فرم ثبت سند ساده در `067-inline.js` (`Vq`): گروه‌های مجاز هر ردیف (`we`/`Ge`)، برچسب‌ها (`kt`/`xt`)،
 * فهرست خطاها (`nt`، شاخهٔ غیرمرکب و غیرچک)، شمارهٔ سند بعدی (`ie`) و شیء سند نهایی (`Xs`). قاعدهٔ حسابداری
 * تازه‌ای ندارد؛ همان رکوردی را می‌سازد که WebView می‌سازد.
 */
object AddTransactionRules {
    const val FEE_ACCOUNT = "هزینه کارمزد و بهره"

    /** گروه‌های مجاز ردیف اول (`we`). */
    fun partyGroups(type: String): List<String> = when (type) {
        "income" -> listOf("income", "person", "liability", "equity", "asset")
        "expense" -> listOf("expense", "person", "asset", "liability", "equity")
        else -> listOf("bank", "cash")
    }

    /** گروه‌های مجاز ردیف دوم (`Ge`). */
    val walletGroups: List<String> = listOf("bank", "cash")

    /** برچسب ردیف اول (`kt`). */
    fun partyLabel(type: String): String = when (type) {
        "income" -> "دریافت از:"
        "expense" -> "پرداخت به:"
        else -> "از حساب:"
    }

    /** برچسب ردیف دوم (`xt`). */
    fun walletLabel(type: String): String = if (type == "expense") "از حساب:" else "به حساب:"

    /** کارمزد فقط برای پرداخت و انتقال (`de`). */
    fun feeApplies(type: String): Boolean = type == "expense" || type == "transfer"

    /** `Ne`: سرفصل کلی درآمد/هزینه (بی‌والد و دارای زیرمجموعه) قابل انتخاب نهایی نیست. */
    fun isDetailed(party: Account, accounts: List<Account>): Boolean =
        (party.group != "expense" && party.group != "income") || party.parentId != null ||
            accounts.none { it.parentId != null && it.parentId == party.id }

    /**
     * خطاهای `nt` هر دو شاخه: سند مرکب ([CompoundDocumentRules.validate]، [money] قالب `Ze`) یا سند ساده ([validate]).
     */
    fun validateAny(draft: TransactionDraft, accounts: List<Account>, money: (Long) -> String): List<TransactionDraftError> = when {
        draft.compound -> CompoundDocumentRules.validate(draft, accounts, money)
        // C-4b: روش «چک صیادی» (`zt`).
        CheckFormRules.applies(draft) -> CheckFormRules.validate(draft, accounts)
        else -> validate(draft, accounts)
    }

    /** رکورد نهایی هر سه شاخه (`Bt` مرکب، `Xs` چک با حساب سیستمی `Kt` از [accounts]، یا `Xs` ساده). */
    fun buildAny(draft: TransactionDraft, id: Long, documentNumber: Long, time: String, today: String, accounts: List<Account> = emptyList()): Transaction = when {
        draft.compound -> CompoundDocumentRules.build(draft, id, documentNumber, time, today)
        CheckFormRules.applies(draft) -> CheckFormRules.build(
            draft,
            CheckFormRules.systemAccount(draft.type, accounts)?.name ?: CheckFormRules.systemName(draft.type),
            id, documentNumber, time, today,
        )
        else -> build(draft, id, documentNumber, time, today)
    }

    /** خطاهای `nt` به همان ترتیب WebView. */
    fun validate(draft: TransactionDraft, accounts: List<Account>): List<TransactionDraftError> {
        val errors = ArrayList<TransactionDraftError>()
        if (draft.amount <= 0) errors += TransactionDraftError("amount", "مبلغ تراکنش مشخص نشده است.")
        val party = draft.party
        if (party == null) {
            errors += TransactionDraftError("party", "${partyLabel(draft.type)} انتخاب نشده است.")
        } else if (!isDetailed(party, accounts)) {
            errors += TransactionDraftError(
                "partyDetailed",
                "سرفصل «${party.name.orEmpty()}» سرفصل کلی است؛ لطفاً یکی از زیرمجموعه‌های دقیق آن را انتخاب کنید.",
            )
        }
        val wallet = draft.wallet
        if (wallet == null) {
            errors += TransactionDraftError("wallet", "${walletLabel(draft.type)} انتخاب نشده است.")
        } else if (party != null && wallet.id == party.id) {
            errors += TransactionDraftError("walletSame", "حساب مبدأ و مقصد نمی‌توانند یکسان باشند.")
        }
        if (draft.date.isNullOrEmpty()) errors += TransactionDraftError("date", "تاریخ سند مشخص نشده است.")
        if (feeApplies(draft.type) && draft.feeEnabled && draft.feeAmount <= 0) {
            errors += TransactionDraftError("fee", "مبلغ کارمزد مشخص نشده است.")
        }
        return errors
    }

    /**
     * شمارهٔ سند بعدی (`ie`): کوچک‌ترین عدد مثبتی که شمارهٔ سند عددی مثبت (یا اگر نبود، شناسهٔ عددی مثبت کمتر از
     * یک میلیون) هیچ سندی نیست.
     */
    fun nextDocumentNumber(keys: List<TransactionListKey>): Long {
        val used = HashSet<Double>()
        for (key in keys) {
            val doc = key.documentNumber?.takeIf { it.isNumber }?.text?.toDoubleOrNull()?.takeIf { it > 0 }
            val id = key.id?.takeIf { it.isNumber }?.text?.toDoubleOrNull()?.takeIf { it > 0 && it < 1e6 }
            (doc ?: id)?.let(used::add)
        }
        var next = 1L
        while (next.toDouble() in used) next++
        return next
    }

    /**
     * شیء سند `Xs` (شاخهٔ غیرمرکب و غیرچک) برای فرم معتبر. C-2: پروژه، عضو خانواده و پیوست از فیلدهای صریح فرم
     * (`ne || undefined`، `Ee || undefined`، مرجع پیوست).
     */
    fun build(draft: TransactionDraft, id: Long, documentNumber: Long, time: String, today: String): Transaction {
        val party = requireNotNull(draft.party)
        val wallet = requireNotNull(draft.wallet)
        val description = draft.description.trim()
        val transfer = draft.type == "transfer"
        val fee = feeApplies(draft.type) && draft.feeEnabled
        val date = draft.date?.takeIf { it.contains('/') } ?: today
        return Transaction(
            position = 0,
            id = LegacyId(id.toString(), true),
            documentNumber = LegacyId(documentNumber.toString(), true),
            title = description.ifEmpty { if (transfer) "انتقال به ${wallet.name.orEmpty()}" else party.name.orEmpty() },
            category = if (transfer) "انتقال" else party.name,
            amount = draft.amount,
            date = date,
            time = time,
            type = draft.type,
            method = "normal",
            account = if (transfer) party.name else wallet.name,
            destinationAccount = if (transfer) wallet.name else null,
            project = draft.project?.takeIf { it.isNotEmpty() },
            familyMember = draft.familyMember?.takeIf { it.isNotEmpty() },
            notes = description.ifEmpty { null },
            description = null,
            hasManualDescription = description.isNotEmpty(),
            attachment = draft.attachment?.takeIf { it.isNotEmpty() },
            isCompound = null,
            compoundSourcesJson = null,
            compoundDestinationsJson = null,
            isReversal = null,
            reversalOfDocNumber = null,
            reversedByDocNumber = null,
            feeAmount = if (fee) draft.feeAmount else null,
            feeAccount = if (fee) FEE_ACCOUNT else null,
            isRefundReceipt = null,
            refundCategoryGroup = null,
            check = null,
            extraJson = null,
        )
    }

    /** ردیف اول فرم از قالب میانبر (`U(a.find(name === to))`): اولین حساب (فعال یا نه) با همان نام. */
    fun templateParty(template: TransactionTemplate, accounts: List<PickerAccount>): Account? =
        template.to?.let { to -> accounts.firstOrNull { it.account.name == to }?.account }

    /**
     * ردیف دوم فرم از قالب میانبر (`V(...)`): حساب هم‌نام با `from`، وگرنه تنها بانک منطبق `_0`، وگرنه (اگر `from`
     * ناخالی است) حساب بانکی موقت `{id: -999, group: "bank", code: "12099", name: from, picture: "🏦"}`.
     */
    fun templateWallet(template: TransactionTemplate, accounts: List<PickerAccount>): Account? {
        val from = template.from?.takeIf { it.isNotBlank() } // B229: میانبر بی حساب (`fromAccount: ""`) ⇒ ردیف دوم خالی.
        template.fromId?.takeIf { it.isNotEmpty() }?.let { id -> accounts.firstOrNull { it.account.id?.text == id }?.let { return it.account } }
        if (from != null) accounts.firstOrNull { it.account.name == from }?.let { return it.account }
        matchBank(from, accounts)?.let { return it }
        if (from.isNullOrEmpty()) return null
        return Account(
            sourceKey = "hesabno:accounts_v5", position = -1, id = LegacyId("-999", true), group = "bank", code = "12099", name = from,
            picture = "\uD83C\uDFE6", parentId = null, active = true, pinned = null, system = null, locked = null, initialBalance = null,
            nature = null, extraJson = null,
        )
    }

    /** `_0(name, accounts)`: تنها حساب بانکی که `bankName` یا نامش پس از نرمال‌سازی (ی/ک، بدون فاصله و «بانک») برابر است. */
    fun matchBank(name: String?, accounts: List<PickerAccount>): Account? {
        if (name.isNullOrEmpty()) return null
        fun norm(v: String?) = (v ?: "").replace('\u064A', '\u06CC').replace('\u0643', '\u06A9')
            .replace(Regex("[\\s\u200C]+"), "").replace("بانک", "").lowercase(java.util.Locale.ROOT)
        val bank = norm(name)
        if (bank.isEmpty() || bank == "شتاب") return null
        val matches = accounts.filter { it.account.group == "bank" && (norm(it.bankName) == bank || norm(it.account.name) == bank) }
        return matches.singleOrNull()?.account
    }
}

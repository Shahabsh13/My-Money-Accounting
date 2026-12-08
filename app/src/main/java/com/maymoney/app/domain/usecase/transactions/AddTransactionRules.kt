package com.maymoney.app.domain.usecase.transactions

import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.model.TransactionDraft
import com.maymoney.app.domain.model.TransactionDraftError
import com.maymoney.app.domain.model.TransactionListKey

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

    /** شیء سند `Xs` (شاخهٔ غیرمرکب و غیرچک) برای فرم معتبر. */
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
            project = null,
            familyMember = null,
            notes = description.ifEmpty { null },
            description = null,
            hasManualDescription = description.isNotEmpty(),
            attachment = null,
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
}

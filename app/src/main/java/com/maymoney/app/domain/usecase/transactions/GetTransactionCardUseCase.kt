package com.maymoney.app.domain.usecase.transactions

import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.model.TransactionCardDetails
import com.maymoney.app.domain.model.TransactionCardLeg
import com.maymoney.app.domain.model.TransactionReferenceFields
import com.maymoney.app.domain.repository.TransactionEditRepository
import com.maymoney.app.domain.usecase.home.BankCatalog

/**
 * جزئیات کارت بازشدهٔ «دفتر تراکنش‌ها و اسناد» (فاز C، C-1b) برای سند [Transaction.position]: بخش `ie && (...)` کامپوننت `R9`
 * (`067-inline.js`) با نقشه‌های `ae` (اصلاحیه به سند اصلی)، `Z` (شمارهٔ سند به سند) و حالت دکمه‌های اسکریپت 201 (قفل سند
 * پیوست‌دار، برچسب لغو سند وابسته، پنهان شدن «اصلاحی») و 218 (سند مرکب «اصلاحی» ندارد). فقط خواندن.
 */
class GetTransactionCardUseCase(
    private val repository: TransactionEditRepository,
    private val references: (Transaction) -> TransactionReferenceFields,
    private val legs: (String?) -> List<TransactionCardLeg>,
    /** لوگوی بانک با نام کوتاه (`BankLogoRepository.logo`). */
    private val logo: suspend (String) -> ByteArray? = { null },
) {
    suspend operator fun invoke(position: Int): TransactionCardDetails? {
        val t = repository.getWithLegsAt(position) ?: return null
        val candidates = repository.getReferenceCandidates()
        val f = references(t)
        val key = LinkedDocumentRules.documentNumber(t)
        val keys = listOfNotNull(t.reversalOfDocNumber, t.reversedByDocNumber).mapNotNull { LinkedDocumentRules.truthyText(it) }
        val byKey = if (keys.isEmpty()) emptyList() else repository.getByDocumentKeys(keys.distinct())
        // `Z`: Map(documentNumber || id → آخرین سند با همان کلید؛ برابری سخت نوع/مقدار مثل Map جاوااسکریپت).
        val z = { k: LegacyId? -> if (k == null) null else (byKey + candidates).filter { LinkedDocumentRules.documentNumber(it) == k }.maxByOrNull { it.position } }
        // `ae`: Map(reversalOfDocNumber → آخرین اصلاحیه).
        val ae = candidates.filter { it.isReversal == true && LinkedDocumentRules.truthyText(it.reversalOfDocNumber) != null && it.reversalOfDocNumber == key }
            .maxByOrNull { it.position }
        val fe = ae ?: if (LinkedDocumentRules.truthyText(t.reversedByDocNumber) != null) z(t.reversedByDocNumber) else null
        val ze = if (t.isReversal == true && LinkedDocumentRules.truthyText(t.reversalOfDocNumber) != null) z(t.reversalOfDocNumber) else null

        val items = (candidates + byKey + t).distinctBy { it.position }.sortedBy { it.position }
        val parents = LinkedDocumentRules.parentsFor(t, items, references)
        val linked = LinkedDocumentRules.linkedDocuments(t, items, references)
        val expense = t.type == "expense"
        val sources = legs(t.compoundSourcesJson)
        val destinations = legs(t.compoundDestinationsJson)
        return TransactionCardDetails(
            position = t.position,
            documentKey = key,
            title = t.title?.takeIf { it.isNotEmpty() } ?: t.category?.takeIf { it.isNotEmpty() } ?: "تراکنش",
            amountWithFee = t.amount?.let { it + (t.feeAmount ?: 0) },
            date = t.date,
            type = t.type,
            account = t.account,
            destinationAccount = t.destinationAccount,
            category = t.category,
            method = method(t),
            feeAmount = t.feeAmount,
            project = t.project?.takeIf { it.isNotEmpty() },
            familyMember = t.familyMember?.takeIf { it.isNotEmpty() },
            description = t.description?.takeIf { it.isNotEmpty() },
            isCompound = t.isCompound == true,
            legsFrom = if (expense) destinations else sources,
            legsTo = if (expense) sources else destinations,
            attachment = t.attachment?.takeIf { it.isNotEmpty() },
            isReversal = t.isReversal == true,
            reversalOf = if (t.isReversal == true) t.reversalOfDocNumber?.text.orEmpty() else null,
            reversalParentPosition = ze?.position,
            reversalParentHasCheck = ze?.check != null,
            refundReceipt = LinkedDocumentRules.isRefund(t, f),
            // `De = !!Fe`؛ شماره `Fe.documentNumber || Fe.id || A.reversedByDocNumber`.
            correctedBy = fe?.let { LinkedDocumentRules.truthyText(LinkedDocumentRules.documentNumber(it)) ?: t.reversedByDocNumber?.text.orEmpty() },
            correctedPosition = fe?.position,
            correctedIsRefund = fe != null && LinkedDocumentRules.isRefund(fe, references(fe)),
            check = t.check,
            locked = linked.isNotEmpty() || f.resolutionAccount != null,
            dependent = parents.isNotEmpty(),
            cancelLabel = LinkedDocumentRules.cancelLabel(t, f),
            refundable = expense && t.method != "check" && t.check == null,
            bankMarks = bankMarks(listOfNotNull(t.account, t.destinationAccount, t.category)),
        )
    }

    /** `resolveBank` اسکریپت 069: متن (بی «•»/«از» آغازین) برابر «بانک » + نام کوتاه یک بانک. */
    private suspend fun bankMarks(names: List<String>): Map<String, ByteArray> {
        val out = LinkedHashMap<String, ByteArray>()
        for (name in names) {
            val text = name.replace(Regex("\\s+"), " ").trim().replace(Regex("^•\\s*"), "").replace(Regex("^از\\s+"), "")
            val bank = BankCatalog.banks.sortedByDescending { it.shortName.length }.firstOrNull { text == "بانک " + it.shortName } ?: continue
            logo(bank.shortName)?.let { out[name] = it }
        }
        return out
    }

    /** روش کارت (`F`): چک (روش یا شیء چک یا «چک» در حساب/دسته)، نقدی («صندوق»/«نقد» در حساب‌ها)، وگرنه بانک. */
    private fun method(t: Transaction): String {
        val account = t.account.orEmpty()
        val destination = t.destinationAccount.orEmpty()
        return when {
            t.method == "check" || t.check != null || account.contains("چک") || t.category.orEmpty().contains("چک") -> "check"
            account.contains("صندوق") || account.contains("نقد") || destination.contains("صندوق") || destination.contains("نقد") -> "cash"
            else -> "bank"
        }
    }
}

package com.maymoney.app.domain.usecase.transactions

import com.maymoney.app.domain.model.AddTransactionResult
import com.maymoney.app.domain.model.CompoundLegRecord
import com.maymoney.app.domain.model.CorrectionOpen
import com.maymoney.app.domain.model.RefundContext
import com.maymoney.app.domain.model.RefundSavePlan
import com.maymoney.app.domain.model.RefundSaveResult
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.model.TransactionDraft
import com.maymoney.app.domain.model.TransactionReferenceFields
import com.maymoney.app.domain.repository.CorrectionWriteRepository
import com.maymoney.app.domain.repository.TransactionAttachmentRepository
import com.maymoney.app.domain.repository.TransactionEditRepository
import com.maymoney.app.domain.repository.TransactionListRepository
import com.maymoney.app.domain.usecase.ledger.LedgerAccountsSource

/**
 * «اصلاحی / برگشت وجه» (فاز C برش C-2) فقط در پایگاه دادهٔ Native:
 * - [open]: دکمهٔ کارت (`o(A)` = `Te`): قالب سند اصلاحی، پیش‌پر فرم و وضعیت زبانه‌های 133 (B61/B62).
 * - [contextFor]: سند اصلاحی موجود (ویرایش) ⇒ وضعیت زبانه‌ها برای سند اصلی آن.
 * - [saveCorrection]: `Y` = `onUpdate`: سند تازه در ابتدای آرایه (یا جایگزینی سند موجود) و `reversedByDocNumber` سند اصلی، در یک تراکنش.
 * - [saveRefund]: «ثبت برگشت وجه» پنل 133 (رسید تازه به انتهای آرایه، سرفصل «برگشت وجه»، `refundAmount`/`refundStatus`).
 * - [openReceipt]/[saveReceipt]: پنجرهٔ «ویرایش مبلغ برگشت وجه» اسکریپت 132 برای رسید موجود.
 */
class CorrectionDocumentUseCase(
    private val repository: TransactionEditRepository,
    private val list: TransactionListRepository,
    private val accounts: LedgerAccountsSource,
    private val writer: CorrectionWriteRepository,
    private val references: (Transaction) -> TransactionReferenceFields,
    private val legs: (String?) -> List<CompoundLegRecord>,
    private val clock: () -> Long,
    private val timeOfDay: () -> String,
    private val attachments: TransactionAttachmentRepository? = null,
) {
    private var lastId = 0L

    private fun nextId(): Long {
        var id = clock()
        if (id <= lastId) id = lastId + 1
        lastId = id
        return id
    }

    /** سندهای پیونددار (رسیدها و اسناد اصلاحی همه `reversalOfDocNumber` دارند) به ترتیب آرایه. */
    private suspend fun linked(): List<Transaction> = repository.getReferenceCandidates().sortedBy { it.position }

    /** دکمهٔ «اصلاحی» / «اصلاحی / برگشت وجه» کارت سند [position]؛ null وقتی سندی نیست. [today] امروز (`Rt()`). */
    suspend fun open(position: Int, today: String): CorrectionOpen? {
        val original = repository.getWithLegsAt(position) ?: return null
        val template = CorrectionDocumentRules.template(
            original, nextId(), AddTransactionRules.nextDocumentNumber(list.getListKeys()), today, timeOfDay(), clock(),
            legs(original.compoundSourcesJson), legs(original.compoundDestinationsJson),
        )
        val prefill = TransactionEditRules.prefill(template, accounts.accounts(), legs(template.compoundSourcesJson), legs(template.compoundDestinationsJson))
        val context = if (template.type == "transfer") null else CorrectionDocumentRules.context(original, linked(), references)
        return CorrectionOpen(template, original, prefill, context)
    }

    /** سند اصلی سند اصلاحی [correction] (`documentNumber || id` برابر `reversalOfDocNumber`، اولین در آرایه) یا null. */
    suspend fun originalOf(correction: Transaction): Transaction? {
        val key = correction.reversalOfDocNumber ?: return null
        return repository.getByDocumentKeys(listOf(key.text))
            .firstOrNull { it.position != correction.position && LinkedDocumentRules.documentNumber(it) == key }
    }

    /** وضعیت زبانه‌های «اصلاح سند / برگشت وجه» برای ویرایش سند اصلاحی موجود [correction] (نه انتقال). */
    suspend fun contextFor(correction: Transaction): RefundContext? {
        if (correction.type == "transfer") return null
        val original = originalOf(correction) ?: return null
        val items = linked().filter { it.position != correction.position } + correction
        return CorrectionDocumentRules.context(original, items, references)
    }

    /**
     * «ثبت نهایی سند اصلاحیه» (`Bt` + `Y`): [template] قالب [open] (سند تازه) یا سند اصلاحی موجود در [existingPosition]. فرم ناقص
     * هیچ نمی‌نویسد.
     */
    suspend fun saveCorrection(
        template: Transaction,
        existingPosition: Int?,
        draft: TransactionDraft,
        today: String,
        money: (Long) -> String = AddTransactionUseCase::defaultMoney,
    ): AddTransactionResult {
        val all = accounts.accounts()
        val errors = AddTransactionRules.validateAny(draft, all, money)
        if (errors.isNotEmpty()) return AddTransactionResult.Invalid(errors)
        val stored = draft.copy(attachment = AddTransactionUseCase.storeAttachment(draft.attachment, attachments))
        val time = timeOfDay()
        val record = if (existingPosition != null) {
            TransactionEditRules.apply(template, stored, time, today).copy(position = existingPosition)
        } else {
            val id = template.id?.text?.toLongOrNull() ?: nextId()
            val built = AddTransactionRules.buildAny(stored, id, 0, template.time?.takeIf { it.isNotEmpty() } ?: time, today)
            built.copy(
                id = template.id ?: built.id,
                documentNumber = LinkedDocumentRules.documentNumber(template),
                method = if (stored.compound) "normal" else template.method?.takeIf { it.isNotEmpty() } ?: "normal",
                isReversal = template.isReversal,
                reversalOfDocNumber = template.reversalOfDocNumber,
            )
        }
        val key = record.reversalOfDocNumber
        val targets = if (record.isReversal == true && key != null) {
            repository.getByDocumentKeys(listOf(key.text))
                .filter { it.position != existingPosition && LinkedDocumentRules.documentNumber(it) == key }
                .map { it.position }
        } else {
            emptyList()
        }
        val saved = writer.saveCorrection(record, existingPosition, targets, LinkedDocumentRules.documentNumber(record))
        return AddTransactionResult.Saved(saved)
    }

    /**
     * «ثبت برگشت وجه» پنل فرم برای سند اصلی [originalPosition]: [value] مبلغ، [date] تاریخ لاتین فرم (B64)، [description] شرح؛ [today]
     * امروز.
     */
    suspend fun saveRefund(originalPosition: Int, value: Long, date: String?, description: String, today: String): RefundSaveResult {
        val original = repository.getAt(originalPosition)
        val items = linked()
        CorrectionDocumentRules.validateNew(original, items, references, value)?.let { return RefundSaveResult.Invalid(it) }
        original!!
        val all = accounts.accounts()
        val group = CorrectionDocumentRules.refundCategoryGroup(original, references(original), all)
        val (income, created) = CorrectionDocumentRules.ensureIncomeAccount(all, nextId())
        val receipt = CorrectionDocumentRules.receipt(
            original, nextId(), CorrectionDocumentRules.nextDocumentNumber(list.getListKeys()), income, group, value, date, today, timeOfDay(),
            description,
        )
        val receipts = CorrectionDocumentRules.refundEntries(items, original, references) + receipt
        val plan = RefundSavePlan(
            receipt = receipt,
            isNew = true,
            categoryAccountId = income.id,
            refundOfDocNumber = LinkedDocumentRules.documentNumber(original),
            createdAccount = if (created) income else null,
            original = CorrectionDocumentRules.originalChange(original, receipts),
        )
        return RefundSaveResult.Saved(writer.saveRefund(plan))
    }

    /** پنجرهٔ «ویرایش مبلغ برگشت وجه» (132) برای رسید [position]: وضعیت با سند اصلی، یا null وقتی رسید/سند اصلی پیدا نمی‌شود. */
    suspend fun openReceipt(position: Int): Pair<Transaction, RefundContext>? {
        val receipt = repository.getAt(position)?.takeIf { it.isRefundReceipt == true } ?: return null
        val key = CorrectionDocumentRules.refundOf(receipt, references(receipt))
        val original = repository.getByDocumentKeys(listOf(key)).firstOrNull { CorrectionDocumentRules.docText(it) == key } ?: return null
        return receipt to CorrectionDocumentRules.context(original, linked(), references, receipt)
    }

    /** «ثبت واریزی برگشت وجه» پنجرهٔ 132 برای رسید [receiptPosition] با مبلغ تازهٔ [value]. */
    suspend fun saveReceipt(receiptPosition: Int, value: Long): RefundSaveResult {
        val (receipt, context) = openReceipt(receiptPosition) ?: return RefundSaveResult.Invalid("سند پرداختی اصلی پیدا نشد.")
        val original = repository.getAt(context.original.position)
        val items = linked()
        CorrectionDocumentRules.validateEdit(original, receipt, items, references, value)?.let { return RefundSaveResult.Invalid(it) }
        original!!
        val all = accounts.accounts()
        val group = CorrectionDocumentRules.refundCategoryGroup(original, references(original), all)
        val (income, created) = CorrectionDocumentRules.ensureIncomeAccount(all, nextId())
        val edited = CorrectionDocumentRules.editedReceipt(receipt, original, income, group, value)
        val receipts = CorrectionDocumentRules.refundEntries(items, original, references).map { if (it.position == receipt.position) edited else it }
        val plan = RefundSavePlan(
            receipt = edited,
            isNew = false,
            categoryAccountId = income.id,
            refundOfDocNumber = null,
            createdAccount = if (created) income else null,
            original = CorrectionDocumentRules.originalChange(original, receipts),
        )
        return RefundSaveResult.Saved(writer.saveRefund(plan))
    }
}

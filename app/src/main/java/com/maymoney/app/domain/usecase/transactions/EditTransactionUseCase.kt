package com.maymoney.app.domain.usecase.transactions

import com.maymoney.app.domain.model.AddTransactionResult
import com.maymoney.app.domain.model.CompoundLegRecord
import com.maymoney.app.domain.model.LinkedCancelOpen
import com.maymoney.app.domain.model.LinkedCancelResult
import com.maymoney.app.domain.model.LinkedDocumentNotice
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.model.TransactionDeleteResult
import com.maymoney.app.domain.model.TransactionDeleteUndo
import com.maymoney.app.domain.model.TransactionDraft
import com.maymoney.app.domain.model.TransactionEditOpen
import com.maymoney.app.domain.model.TransactionReferenceFields
import com.maymoney.app.domain.repository.TransactionAttachmentRepository
import com.maymoney.app.domain.repository.TransactionEditRepository
import com.maymoney.app.domain.usecase.ledger.LedgerAccountsSource

/**
 * ویرایش و حذف سند موجود (فاز C، برش C-1) فقط در پایگاه دادهٔ Native:
 * - [open]: قفل اسناد مرتبط 201 (پنجره)، سپس سند ساده، مرکب یا اصلاحی ([TransactionEditRules.unsupportedKind]، C-2) با پیش‌پر فرم.
 * - [update]: اعتبارسنجی `nt` ([AddTransactionRules.validate]) و جایگزینی در همان ترتیب (`Y` = `onUpdate`).
 * - [delete]: «بله، حذف شود» (`oe` = `onDelete`)؛ قفل 201 دوباره بررسی می‌شود (مثل رهگیری کلیک 201)، سند حذف و
 *   `reversedByDocNumber === documentNumber || id` از اسناد دیگر پاک می‌شود.
 *
 * - C-1b: [snapshot]/[restore] («برگرداندن» پیام کوتاه پس از حذف، `__hesabnoUndoTransaction`)، [cancelOpen]/[cancel] (لغو سند
 *   وابسته از کارت فهرست، `showCancelDialog`/`cancelLinkedDocument` اسکریپت 201).
 *
 * [references] فیلدهای پیوند `extraJson` هر سند را از لایهٔ داده می‌دهد. **اصلاح فقط Native (B40):** در WebView لمس ردیف سند
 * گزارش‌ها فرم ویرایش را بی بررسی قفل 201 باز می‌کند (قفل فقط ردیف‌های خانه و دکمه‌های کارت فهرست را رهگیری می‌کند)؛ Native قفل
 * را از هر ورودی اعمال می‌کند.
 */
class EditTransactionUseCase(
    private val repository: TransactionEditRepository,
    private val accounts: LedgerAccountsSource,
    private val references: (Transaction) -> TransactionReferenceFields,
    private val legs: (String?) -> List<CompoundLegRecord> = { emptyList() },
    private val attachments: TransactionAttachmentRepository? = null,
    private val timeOfDay: () -> String,
) {
    suspend fun open(position: Int): TransactionEditOpen {
        val t = repository.getWithLegsAt(position) ?: return TransactionEditOpen.Missing
        LinkedDocumentRules.lock(t, repository.getReferenceCandidates(), references)?.let { return TransactionEditOpen.Locked(it) }
        val kind = TransactionEditRules.unsupportedKind(t, isDependent(t))
        if (kind != null) return TransactionEditOpen.Unsupported(kind)
        return TransactionEditOpen.Editable(t, prefill(t))
    }

    /** پیش‌پر فرم (C-2: با ردیف‌های مرکب). */
    suspend fun prefill(t: Transaction) =
        TransactionEditRules.prefill(t, accounts.accounts(), legs(t.compoundSourcesJson), legs(t.compoundDestinationsJson))

    /** محتوای پیوست `attref:` برای پیش‌نمایش فرم (null یعنی پیدا نشد؛ B66). */
    suspend fun resolveAttachment(stored: String?): String? {
        if (stored == null || !AttachmentRules.isRef(stored)) return null
        return attachments?.read(AttachmentRules.sanitizeId(stored))
    }

    /** سند وابسته: `parentsFor(t)` ناخالی (نامزدها با `documentNumber`/`id` برابر مرجع‌های لاتین‌شدهٔ [t]). */
    private suspend fun isDependent(t: Transaction): Boolean {
        val refs = LinkedDocumentRules.references(t, references(t)).map { LinkedDocumentRules.latin(it).trim() }.filter { it.isNotEmpty() }.distinct()
        if (refs.isEmpty()) return false
        return LinkedDocumentRules.parentsFor(t, repository.getByDocumentKeys(refs), references).isNotEmpty()
    }

    /** ذخیرهٔ تغییرات سند [original] در ترتیب [position]؛ فرم ناقص هیچ نمی‌نویسد. */
    suspend fun update(
        position: Int,
        original: Transaction,
        draft: TransactionDraft,
        today: String,
        money: (Long) -> String = AddTransactionUseCase::defaultMoney,
    ): AddTransactionResult {
        val errors = AddTransactionRules.validateAny(draft, accounts.accounts(), money)
        if (errors.isNotEmpty()) return AddTransactionResult.Invalid(errors)
        val stored = draft.copy(attachment = AddTransactionUseCase.storeAttachment(draft.attachment, attachments))
        val updated = TransactionEditRules.apply(original, stored, timeOfDay(), today)
        return AddTransactionResult.Saved(repository.replaceAt(position, updated.copy(position = position)))
    }

    suspend fun delete(position: Int): TransactionDeleteResult {
        val t = repository.getAt(position) ?: return TransactionDeleteResult.Missing
        val candidates = repository.getReferenceCandidates()
        LinkedDocumentRules.lock(t, candidates, references)?.let { return TransactionDeleteResult.Locked(it) }
        val key = LinkedDocumentRules.documentNumber(t)
        val cleared = if (key == null) emptyList() else candidates
            .filter { it.position != position && it.reversedByDocNumber == key }
            .map { it.copy(reversedByDocNumber = null) }
        repository.deleteAt(position, cleared)
        return TransactionDeleteResult.Deleted(key)
    }

    /**
     * آنچه «برگرداندن» پس از [delete] همین ترتیب لازم دارد: سند با ردیف‌های مرکبش و نسخهٔ فعلی اسنادی که حذف `reversedByDocNumber`
     * آن‌ها را پاک می‌کند. پیش از [delete] صدا زده می‌شود؛ null وقتی سندی نیست.
     */
    suspend fun snapshot(position: Int): TransactionDeleteUndo? {
        val t = repository.getWithLegsAt(position) ?: return null
        val key = LinkedDocumentRules.documentNumber(t)
        val previous = if (key == null) emptyList() else repository.getReferenceCandidates().filter { it.position != position && it.reversedByDocNumber == key }
        return TransactionDeleteUndo(t, previous)
    }

    /**
     * «برگرداندن»: سند حذف‌شده در **همان ترتیب** پیشین و `reversedByDocNumber` پاک‌شده برمی‌گردند. **اصلاح فقط Native (B41):**
     * `__hesabnoUndoTransaction` در WebView سند را با `[se, ...Se]` در ابتدای آرایه می‌گذارد (ترتیب ثبت و ماندهٔ روان صورتحساب‌ها
     * عوض می‌شود) و `reversedByDocNumber` پاک‌شده را برنمی‌گرداند.
     */
    suspend fun restore(undo: TransactionDeleteUndo) {
        repository.restoreDeleted(undo.deleted, undo.previous)
    }

    /** اسناد لازم برای 201: همهٔ اسناد دارای کلید مرجع + اسناد اصلی [t] (`documentNumber`/`id` برابر مرجع‌های آن). */
    private suspend fun linkItems(t: Transaction): List<Transaction> {
        val candidates = repository.getReferenceCandidates()
        val refs = LinkedDocumentRules.references(t, references(t)).map { LinkedDocumentRules.latin(it).trim() }.filter { it.isNotEmpty() }.distinct()
        val parents = if (refs.isEmpty()) emptyList() else repository.getByDocumentKeys(refs)
        val all = (candidates + parents + t).distinctBy { it.position }
        return all.sortedBy { it.position }
    }

    /** قفل 201 دکمه‌های «ویرایش»/«حذف» کارت فهرست: پنجره اگر سند پیوست یا تسویهٔ جایگزین دارد، وگرنه null. */
    suspend fun lockNotice(position: Int): LinkedDocumentNotice? {
        val t = repository.getAt(position) ?: return null
        return LinkedDocumentRules.lock(t, linkItems(t), references)
    }

    /** لمس «لغو اصلاحی / لغو برگشت وجه / لغو سند پیوست»: سند وابستهٔ پیوست‌دار ⇒ پنجرهٔ قفل، وگرنه پنجرهٔ تأیید (رهگیری 201). */
    suspend fun cancelOpen(position: Int, separator: String = LinkedDocumentRules.FA_SEPARATOR): LinkedCancelOpen {
        val t = repository.getAt(position) ?: return LinkedCancelOpen.Missing
        val items = linkItems(t)
        val parents = LinkedDocumentRules.parentsFor(t, items, references)
        if (parents.isEmpty()) return LinkedCancelOpen.NotDependent
        val childLinks = LinkedDocumentRules.linkedDocuments(t, items, references)
        if (childLinks.isNotEmpty()) return LinkedCancelOpen.Locked(LinkedDocumentRules.notice(childLinks, null, references))
        return LinkedCancelOpen.Dialog(LinkedDocumentRules.cancelDialog(t, parents, items, references, separator))
    }

    /** «تأیید لغو …» (`cancelLinkedDocument`): سند و پاک‌سازی اسناد اصلی در یک تراکنش، یا پیام خطای پنجره. */
    suspend fun cancel(position: Int): LinkedCancelResult {
        val t = repository.getAt(position) ?: return LinkedCancelResult.Blocked(CANCEL_FAILED)
        val plan = LinkedDocumentRules.cancelPlan(t, linkItems(t), references) ?: return LinkedCancelResult.Blocked(CANCEL_FAILED)
        repository.cancelLinked(plan)
        return LinkedCancelResult.Cancelled(LinkedDocumentRules.documentNumber(t))
    }

    companion object {
        /** `.hesabno-linked-cancel-error` اسکریپت 201. */
        const val CANCEL_FAILED = "لغو انجام نشد؛ ابتدا اسناد وابسته به این سند را لغو کنید."
    }
}

package com.maymoney.app.domain.usecase.transactions

import com.maymoney.app.domain.model.AddTransactionResult
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.model.TransactionDeleteResult
import com.maymoney.app.domain.model.TransactionDraft
import com.maymoney.app.domain.model.TransactionEditOpen
import com.maymoney.app.domain.model.TransactionReferenceFields
import com.maymoney.app.domain.repository.TransactionEditRepository
import com.maymoney.app.domain.usecase.ledger.LedgerAccountsSource

/**
 * ویرایش و حذف سند موجود (فاز C، برش C-1) فقط در پایگاه دادهٔ Native:
 * - [open]: قفل اسناد مرتبط 201 (پنجره)، سپس فقط سند ساده ([TransactionEditRules.unsupportedKind]) با پیش‌پر فرم.
 * - [update]: اعتبارسنجی `nt` ([AddTransactionRules.validate]) و جایگزینی در همان ترتیب (`Y` = `onUpdate`).
 * - [delete]: «بله، حذف شود» (`oe` = `onDelete`)؛ قفل 201 دوباره بررسی می‌شود (مثل رهگیری کلیک 201)، سند حذف و
 *   `reversedByDocNumber === documentNumber || id` از اسناد دیگر پاک می‌شود.
 *
 * [references] فیلدهای پیوند `extraJson` هر سند را از لایهٔ داده می‌دهد. **اصلاح فقط Native (B40):** در WebView لمس ردیف سند
 * گزارش‌ها فرم ویرایش را بی بررسی قفل 201 باز می‌کند (قفل فقط ردیف‌های خانه و دکمه‌های کارت فهرست را رهگیری می‌کند)؛ Native قفل
 * را از هر ورودی اعمال می‌کند.
 */
class EditTransactionUseCase(
    private val repository: TransactionEditRepository,
    private val accounts: LedgerAccountsSource,
    private val references: (Transaction) -> TransactionReferenceFields,
    private val timeOfDay: () -> String,
) {
    suspend fun open(position: Int): TransactionEditOpen {
        val t = repository.getAt(position) ?: return TransactionEditOpen.Missing
        LinkedDocumentRules.lock(t, repository.getReferenceCandidates(), references)?.let { return TransactionEditOpen.Locked(it) }
        val kind = TransactionEditRules.unsupportedKind(t, isDependent(t))
        if (kind != null) return TransactionEditOpen.Unsupported(kind)
        return TransactionEditOpen.Editable(t, TransactionEditRules.prefill(t, accounts.accounts()))
    }

    /** سند وابسته: `parentsFor(t)` ناخالی (نامزدها با `documentNumber`/`id` برابر مرجع‌های لاتین‌شدهٔ [t]). */
    private suspend fun isDependent(t: Transaction): Boolean {
        val refs = LinkedDocumentRules.references(t, references(t)).map { LinkedDocumentRules.latin(it).trim() }.filter { it.isNotEmpty() }.distinct()
        if (refs.isEmpty()) return false
        return LinkedDocumentRules.parentsFor(t, repository.getByDocumentKeys(refs), references).isNotEmpty()
    }

    /** ذخیرهٔ تغییرات سند [original] در ترتیب [position]؛ فرم ناقص هیچ نمی‌نویسد. */
    suspend fun update(position: Int, original: Transaction, draft: TransactionDraft, today: String): AddTransactionResult {
        val errors = AddTransactionRules.validate(draft, accounts.accounts())
        if (errors.isNotEmpty()) return AddTransactionResult.Invalid(errors)
        val updated = TransactionEditRules.apply(original, draft, timeOfDay(), today)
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
}

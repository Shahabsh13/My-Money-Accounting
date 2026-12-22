package com.maymoney.app.domain.usecase.accounts

import com.maymoney.app.domain.model.AccountDeletePlan
import com.maymoney.app.domain.model.AccountDeleteUndo
import com.maymoney.app.domain.model.AccountPinOutcome
import com.maymoney.app.domain.model.AccountRecord
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.repository.AccountWriteRepository

/**
 * دکمه‌های نوشتن «سرفصل حساب‌ها» و انتخابگر حساب (فاز C، C-3): پیش‌نویس «افزودن …»، ذخیرهٔ فرم، سنجاق، فعال/غیرفعال‌سازی،
 * حذف/غیرفعال‌سازی با «برگرداندن». فقط پایگاه پیش‌نمایش Native از راه [AccountWriteRepository]؛ هرگز `kv_store`/WebView.
 * هر کنش فقط همان قلم لمس‌شده را تغییر می‌دهد (B71). [clock] زمان میلی‌ثانیه‌ای شناسه (`__hesabnoNextId` = `Date.now()` یکنوا).
 */
class EditAccountsUseCase(
    private val repository: AccountWriteRepository,
    private val clock: () -> Long,
) {
    private var lastId = 0L

    /** `__hesabnoNextId()`. */
    private fun nextId(): Long {
        var id = clock()
        if (id <= lastId) id = lastId + 1
        lastId = id
        return id
    }

    suspend fun records(): List<AccountRecord> = repository.records()

    suspend fun recordAt(position: Int): AccountRecord? = repository.records().firstOrNull { it.position == position }

    /** پیش‌نویس «افزودن …» در گروه [groupId] زیر سرگروه [parentPosition] (null = سطح اول). */
    suspend fun newDraft(groupId: String, parentPosition: Int?, picker: Boolean): AccountRecord {
        val records = repository.records()
        val parentId: LegacyId? = parentPosition?.let { p -> records.firstOrNull { it.position == p }?.id }
        return AccountWriteRules.newDraft(records, groupId, parentId, LegacyId(nextId().toString(), true), picker)
    }

    /**
     * ذخیرهٔ رکورد فرم: [editingPosition] null ⇒ افزودن به انتها (`[...Q, K]`)، وگرنه جایگزینی همان قلم با نگه داشتن کلیدهای
     * ناشناخته (`{...he, ...K}`). جای ذخیره‌شده یا null اگر قلم ویرایشی دیگر نیست.
     */
    suspend fun save(record: AccountRecord, editingPosition: Int?): Int? {
        if (editingPosition == null) return repository.append(record)
        return if (repository.replace(editingPosition, record)) editingPosition else null
    }

    /** سنجاق قلم [position] (سقف ۱۵ ⇒ هیچ نوشتن). */
    suspend fun togglePin(position: Int): AccountPinOutcome {
        val records = repository.records()
        val outcome = AccountWriteRules.pinOutcome(records, position)
        if (outcome != AccountPinOutcome.LIMIT) {
            repository.update(AccountWriteRules.togglePinned(records, AccountWriteRules.samePositions(records, position)), AccountWriteRules.PIN_KEYS)
        }
        return outcome
    }

    /** «فعال‌سازی»/«غیرفعال‌سازی» قلم [position]. */
    suspend fun toggleActive(position: Int) {
        val records = repository.records()
        repository.update(AccountWriteRules.toggleActive(records, AccountWriteRules.samePositions(records, position)), AccountWriteRules.ACTIVE_KEYS)
    }

    /** «تأیید و حذف»: برنامهٔ پرسش دوم (قفل، غیرفعال‌سازی یا حذف) بی نوشتن. */
    suspend fun deletePlan(position: Int): AccountDeletePlan =
        AccountWriteRules.deletePlan(repository.records(), position, repository.usedNames())

    /** «بله» پرسش غیرفعال‌سازی. */
    suspend fun deactivate(plan: AccountDeletePlan.Deactivate) {
        repository.update(AccountWriteRules.deactivate(repository.records(), plan.positions), AccountWriteRules.DEACTIVATE_KEYS)
    }

    /** «بله» پرسش حذف: قلم‌ها حذف و برای «برگرداندن» نگه داشته می‌شوند. */
    suspend fun delete(plan: AccountDeletePlan.Delete): AccountDeleteUndo = AccountDeleteUndo(repository.delete(plan.positions))

    /** «برگرداندن»: قلم‌ها سر جای اصلی‌شان (B74). */
    suspend fun undo(undo: AccountDeleteUndo) = repository.restore(undo.removed)
}

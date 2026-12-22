package com.maymoney.app.domain.usecase.budgets

import com.maymoney.app.domain.model.BudgetEntry
import com.maymoney.app.domain.model.BudgetFormDraft
import com.maymoney.app.domain.model.BudgetSaveResult
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.repository.BudgetWriteRepository

/**
 * دکمه‌های نوشتن «بودجه‌بندی هوشمند» (فاز C، C-6): ثبت/ویرایش از فرم `Dq`، حذف، مدل ۵۰-۳۰-۲۰. فقط پایگاه پیش‌نمایش Native از
 * راه [BudgetWriteRepository]؛ هرگز `kv_store`/WebView. [clock] زمان میلی‌ثانیه‌ای شناسه (`__hesabnoNextId` = `Date.now()` یکنوا).
 */
class EditBudgetUseCase(
    private val repository: BudgetWriteRepository,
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

    /** قلم [position] برای فرم ویرایش؛ null اگر دیگر نیست. */
    suspend fun entryAt(position: Int): BudgetEntry? = repository.entries().firstOrNull { it.position == position }

    /**
     * «ثبت و اعمال بودجه‌بندی» ([editingPosition] null) یا «ذخیره تغییرات بودجه»: نامعتبر ⇒ هیچ نوشتن؛ تازه ⇒ ابتدای آرایه؛
     * ویرایش ⇒ همان قلم (B52) با شناسه و `createdAt` خودش.
     */
    suspend fun save(draft: BudgetFormDraft, editingPosition: Int?, today: String): BudgetSaveResult {
        val errors = BudgetWriteRules.validate(draft)
        if (errors.any) return BudgetSaveResult.Invalid(errors)
        if (editingPosition == null) {
            val entry = BudgetWriteRules.record(draft, null, LegacyId(nextId().toString(), true), today)
            repository.insertFirst(entry)
            return BudgetSaveResult.Saved(entry, edited = false)
        }
        val editing = entryAt(editingPosition) ?: return BudgetSaveResult.Missing
        val entry = BudgetWriteRules.record(draft, editing, null, today)
        if (!repository.replaceAt(editingPosition, entry)) return BudgetSaveResult.Missing
        return BudgetSaveResult.Saved(entry.copy(position = editingPosition), edited = true)
    }

    /** سطل کارت (`Q`): فقط همان قلم (B52). */
    suspend fun delete(position: Int): Boolean = repository.deleteAt(position)

    /**
     * «تولید و اعمال خودکار» (`he`): بودجه‌های ماه [month] سال [year] برداشته (B55) و چهار بودجهٔ مدل به انتها افزوده می‌شوند.
     * شناسه‌ها مثل WebView `__hesabnoNextId() + 1 … + 4` (هر کدام با فراخوانی جدا). [income] درآمد پایهٔ مدل: Native درآمد ماه
     * جاری صفحه ([BudgetPageRules.monthIncome]، B58 تصمیم مالک 2026-12-22)؛ ≤ ۰ ⇒ ۳۵۰ میلیون.
     */
    suspend fun applyModel(year: String, month: String, today: String, income: Long): List<BudgetEntry> {
        val ids = (1..4).map { nextId() + it }
        val entries = BudgetWriteRules.model(income, year, month, today, ids)
        repository.replaceMonth(BudgetWriteRules.modelRemovals(repository.entries(), year, month), entries)
        return entries
    }
}

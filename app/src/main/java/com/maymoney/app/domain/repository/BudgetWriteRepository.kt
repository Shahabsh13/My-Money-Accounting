package com.maymoney.app.domain.repository

import com.maymoney.app.domain.model.BudgetEntry

/**
 * نوشتن جدول `budgets` پایگاه پیش‌نمایش Native (فاز C، C-6)؛ هرگز `kv_store`/WebView. هر متد چندسطری در یک تراکنش Room و
 * قلم‌هایی که دست نمی‌خورند بی‌تغییر می‌مانند (ترتیب‌ها پیوسته).
 */
interface BudgetWriteRepository {
    /** همهٔ بودجه‌ها به ترتیب آرایهٔ اصلی. */
    suspend fun entries(): List<BudgetEntry>

    /** بودجهٔ تازه در ابتدای آرایه (`[ne, ...F]`)؛ بقیه یک خانه پایین می‌روند. */
    suspend fun insertFirst(entry: BudgetEntry)

    /** جایگزینی قلم [position] با [entry]؛ کلیدهایی که فرم نمی‌شناسد از قلم قبلی می‌مانند (B53). false یعنی قلم نبود. */
    suspend fun replaceAt(position: Int, entry: BudgetEntry): Boolean

    /** حذف فقط قلم [position] (B52)؛ false یعنی قلم نبود. */
    suspend fun deleteAt(position: Int): Boolean

    /** مدل ۵۰-۳۰-۲۰: حذف قلم‌های [removePositions] و افزودن [append] به انتهای آرایه (`[...kept, ...Ee]`). */
    suspend fun replaceMonth(removePositions: List<Int>, append: List<BudgetEntry>)

    /** جمع `amount` همهٔ اسناد درآمد (`a.filter(type === "income")`)؛ مبلغ غیرعددی صفر (قاعدهٔ مالک). */
    suspend fun incomeTotal(): Long
}

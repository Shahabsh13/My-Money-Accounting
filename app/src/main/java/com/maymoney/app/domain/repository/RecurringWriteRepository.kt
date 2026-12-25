package com.maymoney.app.domain.repository

import com.maymoney.app.domain.model.RecurringRule
import com.maymoney.app.domain.model.Transaction

/**
 * نوشتن جدول `recurring_rules` (و سند «ثبت نوبت جاری» در `transactions`) پایگاه پیش‌نمایش Native (فاز C، C-7)؛ هرگز
 * `kv_store`/WebView. هر تغییر چندسطری در یک تراکنش Room؛ قلم‌های دست‌نخورده بازنویسی نمی‌شوند و ترتیب‌ها پیوسته می‌مانند.
 */
interface RecurringWriteRepository {
    /** همهٔ قاعده‌ها به ترتیب آرایهٔ اصلی. */
    suspend fun rules(): List<RecurringRule>

    /** قاعدهٔ تازه در ابتدای آرایه (`[E, ...V]`). */
    suspend fun insertFirst(rule: RecurringRule)

    /**
     * جایگزینی قاعدهٔ [position] با رکورد فرم [rule] (B104: کلیدهایی که فرم نمی‌شناسد، مثل `project`، از قاعدهٔ قبلی می‌مانند؛
     * [carried] کلیدهایی که فرم از قاعدهٔ قبلی برمی‌دارد، اگر مقدار قبلی نوعِ غیرمنتظره داشت همان‌طور می‌ماند). false یعنی نبود.
     */
    suspend fun replaceAt(position: Int, rule: RecurringRule, carried: Set<String>): Boolean

    /** به‌روزرسانی همان قاعده با [rule] (`{...C, …}`: همهٔ کلیدهای دیگر می‌مانند). false یعنی نبود. */
    suspend fun updateAt(position: Int, rule: RecurringRule): Boolean

    /** حذف فقط قاعدهٔ [position]. */
    suspend fun deleteAt(position: Int): Boolean

    /** «ثبت نوبت جاری»: سند [document] در ابتدای اسناد و به‌روزرسانی قاعدهٔ [position] با [rule]، در یک تراکنش. */
    suspend fun register(position: Int, rule: RecurringRule, document: Transaction): Boolean
}

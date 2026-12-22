package com.maymoney.app.domain.repository

import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.AccountRecord

/**
 * نوشتن سرفصل‌های `hesabno:accounts_v5` در پایگاه پیش‌نمایش Native (فاز C، C-3)؛ هرگز `kv_store`/WebView. هر نوشتن چندسطری
 * در یک تراکنش Room و ترتیب‌ها پیوسته می‌مانند.
 */
interface AccountWriteRepository {
    /** همهٔ سرفصل‌های کلید فعال به ترتیب آرایهٔ اصلی. */
    suspend fun records(): List<AccountRecord>

    /** جایگزینی قلم [position] با [record]؛ کلیدهای ناشناختهٔ قلم قبلی می‌مانند. false یعنی قلم نبود. */
    suspend fun replace(position: Int, record: AccountRecord): Boolean

    /**
     * چند تغییر با هم در یک تراکنش (سنجاق، فعال/غیرفعال، غیرفعال‌سازی گروهی): فقط کلیدهای [keys] (نام کلید JS، مثل `pinned`) از
     * رکورد نوشته می‌شوند و بقیهٔ قلم دست نمی‌خورد.
     */
    suspend fun update(records: List<AccountRecord>, keys: Set<String>)

    /** افزودن به انتهای آرایه (`[...Q, K]`)؛ جای تازه را برمی‌گرداند. */
    suspend fun append(record: AccountRecord): Int

    /** حذف قلم‌های [positions]؛ قلم‌های حذف‌شده (با همهٔ کلیدها و جای اصلی) برای «برگرداندن». */
    suspend fun delete(positions: List<Int>): List<Account>

    /** برگرداندن قلم‌های حذف‌شده سر جای اصلی‌شان. */
    suspend fun restore(removed: List<Account>)

    /**
     * نام‌هایی که در اسناد آمده‌اند: `account`، `destinationAccount`، `category`، `check.linkedBank` (مثل `usedAccountNames` App)
     * و در Native همچنین `feeAccount` و حساب ردیف‌های سند مرکب (B72).
     */
    suspend fun usedNames(): Set<String>
}

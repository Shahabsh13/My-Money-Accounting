package com.maymoney.app.domain.repository

import com.maymoney.app.domain.model.Transaction

/**
 * خواندن و تغییر یک سند موجود در پایگاه دادهٔ Native (فاز C، برش C-1). هرگز به `kv_store` یا دادهٔ WebView دست نمی‌زند.
 */
interface TransactionEditRepository {
    /** سند با ترتیب [position] (همراه ردیف‌های سند مرکب) یا null. */
    suspend fun getAt(position: Int): Transaction?

    /**
     * اسنادی که ممکن است به سند دیگری پیوند داشته باشند یا پیوند بپذیرند: `reversalOfDocNumber`، `reversedByDocNumber` یا
     * `extraJson` غیر null (نامزدهای قفل اسناد مرتبط 201؛ بقیهٔ اسناد هیچ کلید مرجعی ندارند).
     */
    suspend fun getReferenceCandidates(): List<Transaction>

    /**
     * اسنادی که `documentNumber` یا `id` آن‌ها (متن) یکی از [keys] است؛ نامزدهای «سند اصلی» (`parentsFor`) یک سند وابسته.
     */
    suspend fun getByDocumentKeys(keys: List<String>): List<Transaction>

    /** سند [position] را با [transaction] (همان ترتیب) جایگزین می‌کند؛ سند ساده ردیف `transaction_legs` ندارد. */
    suspend fun replaceAt(position: Int, transaction: Transaction): Transaction

    /**
     * در یک تراکنش: اسناد [updated] (هر کدام با ترتیب خودش) بازنویسی، سند [position] حذف و ترتیب اسناد بعدی یکی کم می‌شود
     * (`filter` آرایهٔ JS).
     */
    suspend fun deleteAt(position: Int, updated: List<Transaction>)
}

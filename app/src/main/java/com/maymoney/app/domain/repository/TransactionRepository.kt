package com.maymoney.app.domain.repository

import com.maymoney.app.domain.model.Transaction

/** مخزن [Transaction]؛ قرارداد دامنه که لایهٔ داده پیاده می‌کند. */
interface TransactionRepository : ListRepository<Transaction> {
    /** اسناد بین دو تاریخ شمسی `yyyy/MM/dd` (شامل دو سر)، به ترتیب اصلی. */
    suspend fun getBetweenDates(fromDate: String, toDate: String): List<Transaction>

    /** اسنادی که شیء `check` دارند (هر روشی)، به ترتیب اصلی و با ردیف‌ها. */
    suspend fun getWithEmbeddedCheck(): List<Transaction>

    /**
     * اولین سند غیربرگشتی (به ترتیب اصلی) که `String(documentNumber ?? id)` آن برابر [key] است؛ همان جست‌وجوی
     * سند اصلی برگشتی در اسکریپت‌های خانه.
     */
    suspend fun findFirstNonReversalByDocumentKey(key: String): Transaction?
}

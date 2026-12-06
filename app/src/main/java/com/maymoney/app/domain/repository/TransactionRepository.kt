package com.maymoney.app.domain.repository

import com.maymoney.app.domain.model.Transaction

/** مخزن [Transaction]؛ قرارداد دامنه که لایهٔ داده پیاده می‌کند. */
interface TransactionRepository : ListRepository<Transaction> {
    /** اسناد بین دو تاریخ شمسی `yyyy/MM/dd` (شامل دو سر)، به ترتیب اصلی. */
    suspend fun getBetweenDates(fromDate: String, toDate: String): List<Transaction>
}

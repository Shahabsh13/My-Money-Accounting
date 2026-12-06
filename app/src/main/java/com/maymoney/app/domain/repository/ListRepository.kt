package com.maymoney.app.domain.repository

/**
 * قرارداد پایهٔ مخزن‌هایی که یک آرایهٔ مرتب از نسخهٔ WebView را نگه می‌دارند.
 * ترتیب خروجی همیشه همان ترتیب اصلی (`position`) است.
 */
interface ListRepository<T> {
    /** همهٔ اقلام به ترتیب اصلی. */
    suspend fun getAll(): List<T>

    /** جایگزینی اتمی کل فهرست با [items] (برای مهاجرت/بازیابی آینده). */
    suspend fun replaceAll(items: List<T>)

    /** تعداد اقلام ذخیره‌شده. */
    suspend fun count(): Int
}

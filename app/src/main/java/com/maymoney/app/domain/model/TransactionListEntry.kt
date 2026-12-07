package com.maymoney.app.domain.model

/** یک ردیف فهرست تخت تراکنش‌ها: سرتیتر روز یا سند (با ترتیب آن در آرایهٔ اصلی). */
sealed interface TransactionListEntry {
    /** سرتیتر روز. */
    data class Header(val day: TransactionListDay) : TransactionListEntry

    /** سند با [position] در آرایهٔ اصلی. */
    data class Item(val position: Int) : TransactionListEntry
}

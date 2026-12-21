package com.maymoney.app.domain.model

/**
 * آنچه «برگرداندن» پیام کوتاه پس از حذف سند لازم دارد (`__hesabnoUndoTransaction`): سند حذف‌شده با ردیف‌های سند مرکب
 * ([deleted]، با ترتیب اصلی [Transaction.position]) و نسخهٔ پیش از حذف اسنادی که `reversedByDocNumber` آن‌ها پاک شد ([previous]).
 */
data class TransactionDeleteUndo(val deleted: Transaction, val previous: List<Transaction>)

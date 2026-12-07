package com.maymoney.app.domain.model

/**
 * نمایهٔ فهرست تراکنش‌ها برای یک فیلتر: ردیف‌های تخت به ترتیب WebView، [count] تعداد کل اسناد
 * («N سند مالی ثبت‌شده در سیستم»؛ در WebView با زبانه/جست‌وجو تغییر نمی‌کند) و [reversalCount] تعداد کل اسناد اصلاحی (نشان زبانهٔ «اصلاحی»).
 */
data class TransactionListIndex(
    val entries: List<TransactionListEntry>,
    val count: Int,
    val reversalCount: Int,
)

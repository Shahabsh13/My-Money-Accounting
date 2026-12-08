package com.maymoney.app.domain.repository

import com.maymoney.app.domain.model.Transaction

/**
 * نوشتن سند تازه در پایگاه دادهٔ Native (مرحلهٔ ۵د، آزمایشی و فقط پیش‌نمایش debug). هرگز به `kv_store` یا دادهٔ
 * WebView دست نمی‌زند.
 */
interface TransactionWriteRepository {
    /** [transaction] را به انتهای آرایهٔ اسناد اضافه می‌کند (ترتیب = تعداد فعلی) و همان سند با ترتیب نهایی را برمی‌گرداند. */
    suspend fun append(transaction: Transaction): Transaction
}

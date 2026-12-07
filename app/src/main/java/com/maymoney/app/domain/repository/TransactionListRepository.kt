package com.maymoney.app.domain.repository

import com.maymoney.app.domain.model.TransactionListKey

/** خواندن سبک اسناد برای فهرست تراکنش‌ها (فقط-خواندنی). */
interface TransactionListRepository {
    /** ستون‌های سبک همهٔ اسناد به ترتیب اصلی. */
    suspend fun getListKeys(): List<TransactionListKey>

    /**
     * ترتیب اسنادی که جست‌وجوی سراسری WebView را برآورده می‌کنند: [raw] متن کوچک‌شده (عنوان، شرح، سرفصل،
     * حساب‌ها، پروژه، عضو خانواده، بانک چک)، [ascii] با ارقام لاتین (شمارهٔ سند، عطف، شماره/صیادی چک) و
     * [num] همان `qNum` (ascii بدون `,` `/` `٬` و فاصله؛ تطبیق مبلغ فقط وقتی ناخالی و تمام‌رقم است).
     */
    suspend fun searchPositions(raw: String, ascii: String, num: String): Set<Int>
}

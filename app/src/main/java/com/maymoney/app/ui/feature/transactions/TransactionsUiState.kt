package com.maymoney.app.ui.feature.transactions

import com.maymoney.app.domain.model.TransactionListFilter

/**
 * وضعیت صفحهٔ تراکنش‌ها (فقط-خواندنی): زبانهٔ فعال، متن جست‌وجو، «N سند مالی ثبت‌شده در سیستم» و نشان «اصلاحی».
 * ردیف‌ها جدا و صفحه‌بندی‌شده در [TransactionsViewModel.rows] هستند.
 */
data class TransactionsUiState(
    val filter: TransactionListFilter = TransactionListFilter.All,
    val query: String = "",
    val countText: String = "",
    val reversalCount: String? = null,
    val errorMessage: String? = null,
    /** مقدار خام `hesabno:theme` (فقط "light" روشن است). */
    val themeRaw: String? = null,
)

package com.maymoney.app.domain.model

/**
 * «سند افتتاحیه» سال تازه (`X` در `G4`؛ فاز C، C-9 بخش ۲). B128 (تصمیم مالک ۲۰۲۶-۱۲-۲۹): فقط رکورد سال است (کلید `openingDocument` سال
 * تازه، دیدنی/چاپی) و هرگز سند زندهٔ دفتر نمی‌شود؛ مانده‌ها فقط با `initialBalance` منتقل می‌شوند. [lines] ردیف‌های دائم منتقل‌شده.
 */
data class FiscalOpeningDocument(
    val id: LegacyId,
    val documentNumber: Long,
    val title: String,
    val category: String,
    val account: String,
    val destinationAccount: String,
    val amount: Long,
    val type: String,
    val date: String,
    val time: String,
    val notes: String,
    val lines: List<FiscalCloseLine>,
)

package com.maymoney.app.domain.model

/**
 * سند تازهٔ وام/قسط (`onAddTransaction` لایهٔ `wrapPaymentJsx` + `Fe` App): `{amount, type, account, category, date, description,
 * isLoanTransaction: true, loanId, installmentId?, documentNumber, title, notes?, hasManualDescription?, attachment?, id}`. کلیدهای پیوند
 * ستون ندارند و لایهٔ داده در `extraJson` می‌نویسد.
 */
data class LoanDocumentDraft(
    val id: LegacyId,
    val documentNumber: LegacyId,
    val amount: Long?,
    val type: String,
    val account: String,
    val category: String,
    val date: String,
    val description: String,
    val loanId: LegacyId?,
    val installmentId: LegacyId?,
    val notes: String? = null,
    val attachment: String? = null,
)

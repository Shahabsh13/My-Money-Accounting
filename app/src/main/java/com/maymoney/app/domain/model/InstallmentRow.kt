package com.maymoney.app.domain.model

/** ردیف «زمان‌بندی اقساط» با برچسب‌های آماده (تاریخ‌ها با قالب 105) و مبلغ Long. */
data class InstallmentRow(
    val id: LegacyId?,
    val loanId: LegacyId?,
    val loanName: String,
    val numberText: String,
    val label: String,
    val dueText: String,
    val overdue: Boolean,
    val paid: Boolean,
    val paidText: String?,
    val amount: Long,
    val iconKind: LoanIconKind,
    val glyph: String?,
    /** فاز C (C-5): ترتیب قسط در `hesabno:installments` (کنش‌های پرداخت/لغو). */
    val position: Int = -1,
)

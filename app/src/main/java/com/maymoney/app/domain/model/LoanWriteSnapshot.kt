package com.maymoney.app.domain.model

/** دادهٔ کنش‌های نوشتن: `hesabno:loans` و `hesabno:installments` به ترتیب اصلی و همهٔ اسناد. */
data class LoanWriteSnapshot(
    val loans: List<Loan>,
    val installments: List<Installment>,
    val documents: List<LoanDocumentRef>,
)

package com.maymoney.app.domain.model

/** دادهٔ خام صفحه: `hesabno:loans` و `hesabno:installments` به ترتیب اصلی و امروز تهران (`Rt`، `yyyy/MM/dd`). */
data class LoanPageSource(
    val loans: List<Loan>,
    val installments: List<Installment>,
    val today: String,
)

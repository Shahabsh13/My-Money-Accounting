package com.maymoney.app.domain.model

/**
 * نتیجهٔ یک کنش: آرایه‌های کامل تازهٔ وام‌ها و اقساط (مثل `setLoans`/`setInstallments`)، اسنادی که حذف می‌شوند (ترتیب اصلی) و اسناد
 * تازه به ترتیب ساخت (هر کدام مثل `Fe` به ابتدای آرایه می‌رود). [toast] پیام `Fe` یا null.
 */
data class LoanWritePlan(
    val loans: List<Loan>,
    val installments: List<Installment>,
    val removeDocuments: List<Int> = emptyList(),
    val newDocuments: List<LoanDocumentDraft> = emptyList(),
    val toast: String? = null,
)

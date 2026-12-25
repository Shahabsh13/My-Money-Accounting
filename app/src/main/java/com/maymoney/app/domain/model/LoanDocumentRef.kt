package com.maymoney.app.domain.model

/**
 * سند `hesabno:transactions` به اندازه‌ای که کنش‌های نوشتن صفحهٔ وام‌ها (فاز C، برش C-5) لازم دارند: شمارهٔ سند بعدی
 * (`wrapPaymentJsx`)، اسناد پیوستهٔ قسط (`Xt`/`Lt`) و قفل 194. [loanId]/[installmentId] کلیدهای پیوند `extraJson` (null = نبود).
 */
data class LoanDocumentRef(
    val position: Int,
    val id: LegacyId?,
    val documentNumber: LegacyId?,
    val type: String?,
    val loanId: LegacyId?,
    val installmentId: LegacyId?,
)

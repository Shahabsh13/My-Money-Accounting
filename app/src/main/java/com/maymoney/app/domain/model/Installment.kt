package com.maymoney.app.domain.model

/**
 * قسط یک وام؛ `loanId` به شناسهٔ JS وام اشاره دارد.
 *
 * منبع در نسخهٔ WebView: `hesabno:installments`. مبالغ Long به همان واحدی‌اند که JS ذخیره کرده و تاریخ‌ها
 * رشتهٔ شمسی `yyyy/MM/dd`. فیلد null یعنی کلید در شیء اصلی نبود.
 */
data class Installment(
    /** ترتیب قلم در آرایهٔ اصلی JS. */
    val position: Int,
    /** شناسهٔ JS (عدد یا رشته). */
    val id: LegacyId?,
    val loanId: LegacyId?,
    val loanName: String?,
    val loanType: String?,
    val installmentNumber: Long?,
    val totalInstallments: Long?,
    val amount: Long?,
    val dueDate: String?,
    val status: String?,
    val paidDate: String?,
    val paidFromAccount: String?,
    val transactionId: LegacyId?,
    val notes: String?,
    /** کلیدهای ناشناخته/قدیمی، null صریح یا مقادیر با نوع غیرمنتظره، به‌صورت JSON؛ برای حفظ بی‌اتلاف داده. */
    val extraJson: String?,
)

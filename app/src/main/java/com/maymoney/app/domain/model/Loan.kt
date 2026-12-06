package com.maymoney.app.domain.model

/**
 * وام بانکی، خرید اقساطی، قرعه‌کشی یا سایر تعهدات اقساطی.
 *
 * منبع در نسخهٔ WebView: `hesabno:loans`. مبالغ Long به همان واحدی‌اند که JS ذخیره کرده و تاریخ‌ها
 * رشتهٔ شمسی `yyyy/MM/dd`. فیلد null یعنی کلید در شیء اصلی نبود.
 */
data class Loan(
    /** ترتیب قلم در آرایهٔ اصلی JS. */
    val position: Int,
    /** شناسهٔ JS (عدد یا رشته). */
    val id: LegacyId?,
    val type: String?,
    val name: String?,
    val amount: Long?,
    val receiveDate: String?,
    val icon: String?,
    val alreadySpent: Boolean?,
    val destinationAccount: String?,
    val hasDownPayment: Boolean?,
    val downPaymentAmount: Long?,
    val downPaymentAccount: String?,
    val downPaymentDate: String?,
    val sellerOrProvider: String?,
    val isLotteryReceived: Boolean?,
    val lotteryReceivedDate: String?,
    val lotteryReceivedAccount: String?,
    val lotteryRoundNote: String?,
    val hasUpfrontFee: Boolean?,
    val upfrontFeeAmount: Long?,
    val upfrontFeeAccount: String?,
    val totalRepaymentAmount: Long?,
    val installmentsCount: Long?,
    val installmentAmount: Long?,
    val firstDueDate: String?,
    val periodInterval: Long?,
    val description: String?,
    val reminder: Boolean?,
    val reminderDaysBefore: Long?,
    val status: String?,
    val createdAt: String?,
    /** کلیدهای ناشناخته/قدیمی، null صریح یا مقادیر با نوع غیرمنتظره، به‌صورت JSON؛ برای حفظ بی‌اتلاف داده. */
    val extraJson: String?,
)

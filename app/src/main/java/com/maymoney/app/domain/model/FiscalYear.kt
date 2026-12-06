package com.maymoney.app.domain.model

/**
 * سال مالی؛ خلاصه و اسناد بایگانی‌شده به‌صورت JSON خام.
 *
 * منبع در نسخهٔ WebView: `hesabno:fiscal_years`. مبالغ Long به همان واحدی‌اند که JS ذخیره کرده و تاریخ‌ها
 * رشتهٔ شمسی `yyyy/MM/dd`. فیلد null یعنی کلید در شیء اصلی نبود.
 */
data class FiscalYear(
    /** ترتیب قلم در آرایهٔ اصلی JS. */
    val position: Int,
    /** شناسهٔ JS (عدد یا رشته). */
    val id: LegacyId?,
    val title: String?,
    val startDate: String?,
    val endDate: String?,
    val isClosed: Boolean?,
    val status: String?,
    val previousFiscalYearId: LegacyId?,
    val closedBy: String?,
    val closingDocNumber: LegacyId?,
    val summaryJson: String?,
    val archivedTransactionsJson: String?,
    /** کلیدهای ناشناخته/قدیمی، null صریح یا مقادیر با نوع غیرمنتظره، به‌صورت JSON؛ برای حفظ بی‌اتلاف داده. */
    val extraJson: String?,
)

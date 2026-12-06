package com.maymoney.app.domain.model

/**
 * بودجه (سقف هزینهٔ یک دسته در یک دوره).
 *
 * منبع در نسخهٔ WebView: `hesabno:budgets`. مبالغ Long به همان واحدی‌اند که JS ذخیره کرده و تاریخ‌ها
 * رشتهٔ شمسی `yyyy/MM/dd`. فیلد null یعنی کلید در شیء اصلی نبود.
 */
data class Budget(
    /** ترتیب قلم در آرایهٔ اصلی JS. */
    val position: Int,
    /** شناسهٔ JS (عدد یا رشته). */
    val id: LegacyId?,
    val title: String?,
    val category: String?,
    val period: String?,
    val periodYear: Long?,
    val periodMonth: Long?,
    val periodLabel: String?,
    val limitAmount: Long?,
    val alertThresholdPercent: Long?,
    val rollover: Boolean?,
    val notes: String?,
    val status: String?,
    val createdAt: String?,
    /** کلیدهای ناشناخته/قدیمی، null صریح یا مقادیر با نوع غیرمنتظره، به‌صورت JSON؛ برای حفظ بی‌اتلاف داده. */
    val extraJson: String?,
)

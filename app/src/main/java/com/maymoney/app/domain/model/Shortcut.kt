package com.maymoney.app.domain.model

/**
 * میانبر ثبت سریع؛ `amount` در JS رشته است و رشته می‌ماند.
 *
 * منبع در نسخهٔ WebView: `hesabno:shortcuts`. مبالغ Long به همان واحدی‌اند که JS ذخیره کرده و تاریخ‌ها
 * رشتهٔ شمسی `yyyy/MM/dd`. فیلد null یعنی کلید در شیء اصلی نبود.
 */
data class Shortcut(
    /** ترتیب قلم در آرایهٔ اصلی JS. */
    val position: Int,
    /** شناسهٔ JS (عدد یا رشته). */
    val id: LegacyId?,
    val name: String?,
    val type: String?,
    val amount: String?,
    val fromAccount: String?,
    val toAccount: String?,
    val project: String?,
    val familyMember: String?,
    val description: String?,
    val enabled: Boolean?,
    /** کلیدهای ناشناخته/قدیمی، null صریح یا مقادیر با نوع غیرمنتظره، به‌صورت JSON؛ برای حفظ بی‌اتلاف داده. */
    val extraJson: String?,
)

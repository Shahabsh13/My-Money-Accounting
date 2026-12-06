package com.maymoney.app.domain.model

/**
 * چک در فهرست مستقل چک‌ها (جدا از چکِ داخل سند).
 *
 * منبع در نسخهٔ WebView: `hesabno:checks`. مبالغ Long به همان واحدی‌اند که JS ذخیره کرده و تاریخ‌ها
 * رشتهٔ شمسی `yyyy/MM/dd`. فیلد null یعنی کلید در شیء اصلی نبود.
 */
data class Cheque(
    /** ترتیب قلم در آرایهٔ اصلی JS. */
    val position: Int,
    /** شناسهٔ JS (عدد یا رشته). */
    val id: LegacyId?,
    val type: String?,
    val sayadNumber: String?,
    val checkNumber: String?,
    val person: String?,
    val issuer: String?,
    val bank: String?,
    val amount: Long?,
    val dueDate: String?,
    val status: String?,
    /** کلیدهای ناشناخته/قدیمی، null صریح یا مقادیر با نوع غیرمنتظره، به‌صورت JSON؛ برای حفظ بی‌اتلاف داده. */
    val extraJson: String?,
)

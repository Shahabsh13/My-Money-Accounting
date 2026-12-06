package com.maymoney.app.domain.model

/**
 * سرفصل حساب (هزینه، درآمد، بانک، صندوق، شخص، دارایی، بدهی، سرمایه).
 *
 * منبع در نسخهٔ WebView: `hesabno:accounts_v5 / hesabno:accounts`. مبالغ Long به همان واحدی‌اند که JS ذخیره کرده و تاریخ‌ها
 * رشتهٔ شمسی `yyyy/MM/dd`. فیلد null یعنی کلید در شیء اصلی نبود.
 */
data class Account(
    /** کلید ذخیره‌سازی نسخهٔ WebView که این قلم از آن آمده است. */
    val sourceKey: String,
    /** ترتیب قلم در آرایهٔ اصلی JS. */
    val position: Int,
    /** شناسهٔ JS (عدد یا رشته). */
    val id: LegacyId?,
    val group: String?,
    val code: String?,
    val name: String?,
    val picture: String?,
    val parentId: LegacyId?,
    val active: Boolean?,
    val pinned: Boolean?,
    val system: Boolean?,
    val locked: Boolean?,
    val initialBalance: Long?,
    val nature: String?,
    /** کلیدهای ناشناخته/قدیمی، null صریح یا مقادیر با نوع غیرمنتظره، به‌صورت JSON؛ برای حفظ بی‌اتلاف داده. */
    val extraJson: String?,
)

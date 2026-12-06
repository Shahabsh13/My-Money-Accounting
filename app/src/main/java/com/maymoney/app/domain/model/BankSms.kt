package com.maymoney.app.domain.model

/**
 * پیامک بانکی صندوق «پیام‌بانک».
 *
 * منبع در نسخهٔ WebView: `hesabno:payambank:inbox`. مبالغ Long به همان واحدی‌اند که JS ذخیره کرده و تاریخ‌ها
 * رشتهٔ شمسی `yyyy/MM/dd`. فیلد null یعنی کلید در شیء اصلی نبود.
 */
data class BankSms(
    /** ترتیب قلم در آرایهٔ اصلی JS. */
    val position: Int,
    /** شناسهٔ JS (عدد یا رشته). */
    val id: LegacyId?,
    val rawText: String?,
    val type: String?,
    val amount: Long?,
    val bankName: String?,
    val balance: Long?,
    val accountNumber: String?,
    val description: String?,
    val receivedAt: String?,
    val date: String?,
    val isRegistered: Boolean?,
    val registeredDocNumber: LegacyId?,
    /** کلیدهای ناشناخته/قدیمی، null صریح یا مقادیر با نوع غیرمنتظره، به‌صورت JSON؛ برای حفظ بی‌اتلاف داده. */
    val extraJson: String?,
)

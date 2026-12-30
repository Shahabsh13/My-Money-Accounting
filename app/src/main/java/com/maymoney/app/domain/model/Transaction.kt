package com.maymoney.app.domain.model

/**
 * سند/تراکنش: عادی، انتقال، سند مرکب، برگشتی و سند دارای چک.
 *
 * منبع در نسخهٔ WebView: `hesabno:transactions`. مبالغ Long به همان واحدی‌اند که JS ذخیره کرده و تاریخ‌ها
 * رشتهٔ شمسی `yyyy/MM/dd`. فیلد null یعنی کلید در شیء اصلی نبود.
 */
data class Transaction(
    /** ترتیب قلم در آرایهٔ اصلی JS. */
    val position: Int,
    /** شناسهٔ JS (عدد یا رشته). */
    val id: LegacyId?,
    val documentNumber: LegacyId?,
    val title: String?,
    val category: String?,
    val amount: Long?,
    val date: String?,
    val time: String?,
    val type: String?,
    val method: String?,
    val account: String?,
    val destinationAccount: String?,
    val project: String?,
    val familyMember: String?,
    val notes: String?,
    val description: String?,
    val hasManualDescription: Boolean?,
    val attachment: String?,
    val isCompound: Boolean?,
    val compoundSourcesJson: String?,
    val compoundDestinationsJson: String?,
    val isReversal: Boolean?,
    val reversalOfDocNumber: LegacyId?,
    val reversedByDocNumber: LegacyId?,
    val feeAmount: Long?,
    val feeAccount: String?,
    val isRefundReceipt: Boolean?,
    val refundCategoryGroup: String?,
    /** چکِ داخل سند؛ null یعنی سند شیء `check` نداشت. */
    val check: EmbeddedCheck?,
    /** کلیدهای ناشناخته/قدیمی، null صریح یا مقادیر با نوع غیرمنتظره، به‌صورت JSON؛ برای حفظ بی‌اتلاف داده. */
    val extraJson: String?,
    /**
     * B156: شناسه‌های سرفصل پیوندخورده کنار نام‌ها (فقط از پایگاه Room پر می‌شود؛ JSON پشتیبان/WebView هرگز آن را ندارد و نمی‌نویسد).
     * مانده‌ها و گزارش‌ها سند را با همین شناسه‌ها به سرفصل می‌بندند و فقط شناسهٔ null به نام برمی‌گردد.
     */
    val accountLinks: DocumentAccountLinks = DocumentAccountLinks.NONE,
)

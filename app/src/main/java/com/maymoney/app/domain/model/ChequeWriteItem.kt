package com.maymoney.app.domain.model

/**
 * یک سند برای کنش‌های نوشتن «مدیریت چک‌ها» (فاز C، برش C-4): خود سند، فیلدهای پیوند 201 ([fields])، کارت چک ([record]؛ null بی
 * شیء `check`)، اطلاعات پرداخت جایگزین ([replacement]؛ null وقتی `isCheckReplacementPayment !== true`) و دو کلید اضافهٔ چک که
 * «لغو ثبت پرداخت با حساب دیگر» (`cancelAccount` در 143) برمی‌گرداند.
 *
 * @property resolutionOriginalAccount `check.resolutionOriginalAccount` فقط وقتی رشته است (`typeof === "string"`؛ حتی خالی).
 * @property resolutionOriginalStatus `check.resolutionOriginalStatus` وقتی رشتهٔ غیرخالی است (falsy ⇒ null ⇒ `"bounced"`).
 * @property settlementDate `check.settlementDate` خام (اسکریپت 142).
 */
data class ChequeWriteItem(
    val transaction: Transaction,
    val fields: TransactionReferenceFields,
    val record: ChequeRecord?,
    val replacement: ChequeReplacementPayment?,
    val resolutionOriginalAccount: String? = null,
    val resolutionOriginalStatus: String? = null,
    val settlementDate: String? = null,
)

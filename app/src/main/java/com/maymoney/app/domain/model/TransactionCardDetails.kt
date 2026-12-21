package com.maymoney.app.domain.model

/**
 * جزئیات کارت بازشدهٔ فهرست تراکنش‌ها (`R9` در `067-inline.js` + اسکریپت‌های 201 و 218).
 *
 * @property documentKey `documentNumber || id` (`Te`).
 * @property method روش کارت (`F`): `check`، `cash` یا `bank`.
 * @property legsFrom/legsTo ردیف‌های سند مرکب برای جعبه‌های «به:»/«از:» (پرداخت: مقصدها سپس منابع؛ دریافت: منابع سپس مقصدها).
 * @property reversalOf `reversalOfDocNumber` سند اصلاحی (`A.isReversal`)؛ [reversalParentPosition] ترتیب سند اصلی (`ze`).
 * @property refundReceipt `isRefundReceipt || refundOfDocNumber != null` همین سند.
 * @property correctedBy سند اصلاحی/برگشت وجهِ این سند (`Fe`) یا شمارهٔ `reversedByDocNumber`؛ [correctedPosition] ترتیب آن.
 * @property locked قفل 201: سند پیوست یا `check.resolutionAccount` دارد («ویرایش» و «حذف» کم‌رنگ و پنجرهٔ قفل).
 * @property dependent سند وابسته (`parentsFor` ناخالی): «حذف» ← [cancelLabel] و دکمهٔ اصلاحی پنهان.
 * @property refundable برچسب «اصلاحی / برگشت وجه» (پرداخت غیرچکی) به‌جای «اصلاحی».
 * @property bankMarks لوگوی نام‌هایی از ردیف «از/به» که دقیقاً «بانک X» هستند (اسکریپت 069 `decorateExactBankNames`).
 */
data class TransactionCardDetails(
    val position: Int,
    val documentKey: LegacyId?,
    /** `title || category || "تراکنش"` (زیرعنوان پنجرهٔ حذف). */
    val title: String,
    /** `amount + (feeAmount || 0)` (مبلغ پنجرهٔ حذف `Ze(T.amount + (T.feeAmount || 0))`). */
    val amountWithFee: Long?,
    val date: String?,
    val type: String?,
    val account: String?,
    val destinationAccount: String?,
    val category: String?,
    val method: String,
    val feeAmount: Long?,
    val project: String?,
    val familyMember: String?,
    val description: String?,
    val isCompound: Boolean,
    val legsFrom: List<TransactionCardLeg>,
    val legsTo: List<TransactionCardLeg>,
    val attachment: String?,
    val isReversal: Boolean,
    val reversalOf: String?,
    val reversalParentPosition: Int?,
    val reversalParentHasCheck: Boolean,
    val refundReceipt: Boolean,
    val correctedBy: String?,
    val correctedPosition: Int?,
    val correctedIsRefund: Boolean,
    val check: EmbeddedCheck?,
    val locked: Boolean,
    val dependent: Boolean,
    val cancelLabel: String,
    val refundable: Boolean,
    val bankMarks: Map<String, ByteArray> = emptyMap(),
)

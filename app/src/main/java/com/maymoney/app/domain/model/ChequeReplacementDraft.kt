package com.maymoney.app.domain.model

/**
 * سند «پرداخت جایگزین» تازهٔ چک برگشتی (`resolve(id, "account", …)` در `134-hesabno-check-return-resolution.js`): [transaction]
 * ستون‌های سند و کلیدهای پیوند که ستون ندارند و لایهٔ داده در `extraJson` می‌نویسد: `relatedCheckDocNumber` (= `documentNumber ||
 * id` چک با همان نوع عدد/رشته)، `relatedCheckId` (= `id` چک) و `isCheckReplacementPayment: true`؛ [attachmentName] نام تصویر پیوست.
 */
data class ChequeReplacementDraft(
    val transaction: Transaction,
    val relatedCheckDocNumber: LegacyId?,
    val relatedCheckId: LegacyId?,
    val attachmentName: String? = null,
)

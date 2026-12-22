package com.maymoney.app.domain.model

/**
 * فیلدهای پیوند سند که در مدل دامنه ستون ندارند و از `extraJson` سند (و `check.extraJson`) خوانده می‌شوند؛ برای قفل اسناد
 * مرتبط اسکریپت 201 (`201-hesabno-linked-document-lock.js`).
 *
 * @property references مقدارهای کلیدهای مرجع `extraJson` (کلیدی که با `refKey` اسکریپت 201 می‌خورد، مثل `refundOfDocNumber` یا
 *   `sourceTransactionId`) به متن JS (`String(value)`؛ آرایه تخت می‌شود، شیء ⇒ `id`/`documentNumber`/`docNumber`)؛ null یعنی
 *   مقدار falsy که JS آن را `""` می‌خواند.
 * @property isCheckReplacementPayment `isCheckReplacementPayment` truthy.
 * @property hasRefundOfDocNumber `refundOfDocNumber != null`.
 * @property resolutionAccount `check.resolutionAccount` truthy (متن آن).
 * @property hasRefundState `refundAmount != null || refundStatus != null` (C-1b، `cancelLinkedDocument`).
 * @property checkReturnedWithCorrection `check.returnedWithCorrection === true` (C-1b، بازگرداندن چک اصلی).
 * @property refundOfDocNumber C-2: `String(refundOfDocNumber)` وقتی truthy است، وگرنه null (`refundEntries` اسکریپت‌های 132/133).
 * @property categoryAccountId C-2: `String(categoryAccountId)` وقتی `!= null` است (سرفصل منبع `refundCategoryGroup`).
 */
data class TransactionReferenceFields(
    val references: List<String?> = emptyList(),
    val isCheckReplacementPayment: Boolean = false,
    val hasRefundOfDocNumber: Boolean = false,
    val resolutionAccount: String? = null,
    val hasRefundState: Boolean = false,
    val checkReturnedWithCorrection: Boolean = false,
    val refundOfDocNumber: String? = null,
    val categoryAccountId: String? = null,
) {
    companion object {
        val NONE = TransactionReferenceFields()
    }
}

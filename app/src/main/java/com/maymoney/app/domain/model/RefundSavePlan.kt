package com.maymoney.app.domain.model

/**
 * نوشتن «ثبت برگشت وجه» (133) یا «ویرایش مبلغ برگشت وجه» (132) در یک تراکنش پایگاه داده.
 *
 * @property receipt رسید تازه (به انتهای آرایهٔ اسناد، مثل `all.push`) یا رسید ویرایش‌شده (در [Transaction.position] خودش).
 * @property isNew رسید تازه است.
 * @property categoryAccountId شناسهٔ سرفصل «برگشت وجه» که در `extraJson` رسید (`categoryAccountId`) نوشته می‌شود.
 * @property refundOfDocNumber `refundOfDocNumber` رسید تازه (`extraJson`)؛ null برای ویرایش.
 * @property createdAccount سرفصل درآمد «برگشت وجه» تازه (`ensureIncomeAccount`) یا null وقتی از قبل هست.
 * @property original تغییر سند اصلی: `refundAmount`/`refundStatus` و `reversedByDocNumber`.
 */
data class RefundSavePlan(
    val receipt: Transaction,
    val isNew: Boolean,
    val categoryAccountId: LegacyId?,
    val refundOfDocNumber: LegacyId?,
    val createdAccount: Account?,
    val original: LinkedCancelParentChange,
)

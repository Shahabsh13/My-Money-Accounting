package com.maymoney.app.domain.model

/**
 * نمای فقط-خواندنی یک سند برای قواعد مانده، دفترکل و تفکیک درآمد/هزینه (همان فیلدهایی که
 * `src/domain/ledger.js` و `reports.js` می‌خوانند). مقادیر بولی JS با «truthy» خوانده می‌شوند:
 * [isCompound]، [isReversal]، [isRefundReceipt] فقط وقتی true است که در JSON اصلی `true` بوده باشد.
 *
 * @property position ترتیب سند در آرایهٔ اصلی JS (همان `index` صورت‌حساب).
 * @property amount مبلغ؛ null یعنی عدد صحیح نبود (در JS به NaN یا رشتهٔ چسبیده می‌رسد).
 * @property hasCheck true یعنی سند شیء `check` داشت.
 */
data class LedgerDocument(
    val position: Int,
    val id: LegacyId?,
    val documentNumber: LegacyId?,
    val date: String?,
    val type: String?,
    val method: String?,
    val title: String?,
    val description: String?,
    val category: String?,
    val account: String?,
    val destinationAccount: String?,
    val feeAccount: String?,
    val amount: Long?,
    val feeAmount: Long?,
    val isCompound: Boolean,
    val isReversal: Boolean,
    val isRefundReceipt: Boolean,
    val refundCategoryGroup: String?,
    val reversalOfDocNumber: LegacyId?,
    val hasCheck: Boolean,
    val checkStatus: String?,
    val checkLinkedBank: String?,
    val checkDebtCanceled: Boolean?,
    val sources: List<LedgerLeg>,
    val destinations: List<LedgerLeg>,
)

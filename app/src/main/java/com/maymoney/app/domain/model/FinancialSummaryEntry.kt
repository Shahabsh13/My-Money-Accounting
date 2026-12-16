package com.maymoney.app.domain.model

/**
 * یک ردیف «صورتحساب» خلاصهٔ گزارش (`J` در `U9`): سند [source] (برای سند مرکب یک ردیف به ازای هر قلم مرتبط)، عنوان نمایش
 * [title] (`title - category`، یا نام حساب قلم)، [amount] سهم علامت‌دار این ردیف از جمع گزارش، [invalidAmount] مبلغ غیرعددی
 * (۰ در جمع، نشان ⚠ «مبلغ نامعتبر»)، [isReversal] سند اصلاحی با شمارهٔ سند اصلی [reversalOfDocNumber]، [isReversed] سندی که
 * سند اصلاحی دارد (خط‌خورده با «برگشت‌خورده») و [isIncome] رنگ سبز «+».
 */
data class FinancialSummaryEntry(
    val source: ReportDocument,
    val title: String,
    val amount: Long,
    val invalidAmount: Boolean,
    val isReversal: Boolean,
    val isReversed: Boolean,
    val reversalOfDocNumber: String?,
    val isIncome: Boolean,
)

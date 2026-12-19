package com.maymoney.app.domain.model

/** «ترازنامه آزمایشی»: سرفصل‌ها و جمع‌های چهار ستون. «اختلاف تراز» = |جمع ماندهٔ بدهکار − جمع ماندهٔ بستانکار|. */
data class TrialBalanceReport(
    val groups: List<TrialBalanceRow>,
    val totalDebits: Long,
    val totalCredits: Long,
    val debitBalance: Long,
    val creditBalance: Long,
    val invalidAmount: Boolean,
) {
    val difference: Long get() = kotlin.math.abs(debitBalance - creditBalance)
}

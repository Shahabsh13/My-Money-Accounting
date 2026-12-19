package com.maymoney.app.domain.model

/**
 * ردیف «ترازنامه آزمایشی» (`tq`، بند 9-6): سطح ۱ سرفصل‌های هشت‌گانه، سطح ۲ حساب‌های کل/اشخاص/وام‌ها/سرمایهٔ افتتاحیه، سطح ۳
 * زیرحساب‌ها. گردش بدهکار/بستانکار در بازه و ماندهٔ پایان بازه در ستون ماهیت. [account] حساب پشت ردیف (null برای سرفصل، وام و
 * سرمایهٔ افتتاحیه).
 */
data class TrialBalanceRow(
    val id: String,
    val name: String,
    val code: String?,
    val level: Int,
    val group: String,
    val icon: String?,
    val totalDebits: Long,
    val totalCredits: Long,
    val debitBalance: Long,
    val creditBalance: Long,
    val account: Account?,
    val children: List<TrialBalanceRow>,
    val invalidAmount: Boolean,
) {
    val hasChildren: Boolean get() = children.isNotEmpty()

    val isZero: Boolean get() = debitBalance == 0L && creditBalance == 0L && totalDebits == 0L && totalCredits == 0L
}

package com.maymoney.app.domain.model

/**
 * مانده و گردش یک حساب (همان ردیف `ledger.balancesForAll` در JS).
 *
 * @property invalidAmount true یعنی سندی با مبلغ غیرعددی این حساب را لمس کرد؛ JS در این حالت NaN یا رشته
 * می‌دهد و اعداد مانده/گردش معتبر نیستند.
 */
data class AccountBalance(
    val accountId: LegacyId?,
    val name: String?,
    val group: String?,
    val balance: Long,
    val initialBalance: Long,
    val totalDebits: Long,
    val totalCredits: Long,
    val transactionCount: Long,
    val invalidAmount: Boolean,
) {
    /** همان `entriesCount` نسخهٔ JS (همیشه برابر [transactionCount]). */
    val entriesCount: Long get() = transactionCount
}

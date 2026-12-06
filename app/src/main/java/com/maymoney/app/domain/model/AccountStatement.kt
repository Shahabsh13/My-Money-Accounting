package com.maymoney.app.domain.model

/**
 * صورت‌حساب یک حساب در یک بازه (همان خروجی `reporting.statement` در JS).
 * مانده پایانی = مانده ابتدای بازه + جمع تغییرهای بازه.
 *
 * @property invalidAmount true یعنی سندی با مبلغ غیرعددی حساب را لمس کرد و اعداد معتبر نیستند.
 */
data class AccountStatement(
    val accountId: LegacyId?,
    val name: String?,
    val group: String?,
    val openingBalance: Long,
    val entries: List<StatementEntry>,
    val closingBalance: Long,
    val initialBalance: Long,
    val finalBalance: Long,
    val totalDebits: Long,
    val totalCredits: Long,
    val invalidAmount: Boolean,
)

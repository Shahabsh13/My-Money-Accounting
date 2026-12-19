package com.maymoney.app.domain.model

/**
 * ردیف «ریز صورتحساب X» ترازنامه (`W` در `tq`): سند بازه که حساب یا زیرحساب‌هایش را لمس می‌کند، مبلغ خام سند (پرچم مبلغ نامعتبر،
 * تصمیم ۷)، نوع، سند اصلاحی و شمارهٔ سندی که آن را برگردانده.
 */
data class TrialStatementRow(
    val position: Int,
    val title: String,
    val date: String,
    val documentNumber: String?,
    val amount: Long,
    val invalidAmount: Boolean,
    val type: String?,
    val reversal: Boolean,
    val reversalOf: String?,
    val reversedBy: String?,
)

package com.maymoney.app.domain.model

/**
 * یک سند بایگانی‌شدهٔ سال بسته (`archivedTransactions`)، فقط فیلدهایی که فهرست «تراکنش‌های دوره مالی …» می‌خواند.
 *
 * @property amount مبلغ؛ null یعنی نبود یا عدد صحیح نبود ([invalidAmount] = true، تصمیم ۴: صفر و پرچم).
 */
data class FiscalArchivedDocument(
    val position: Int,
    val id: LegacyId?,
    val documentNumber: LegacyId?,
    val title: String?,
    val category: String?,
    val account: String?,
    val date: String?,
    val type: String?,
    val amount: Long?,
    val invalidAmount: Boolean,
)

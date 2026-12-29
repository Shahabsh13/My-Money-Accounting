package com.maymoney.app.domain.model

/**
 * یک سطر نوشتنی `fiscal_years` در بستن/بازگشایی (فاز C، C-9 بخش ۲): ستون‌های [year] به‌علاوهٔ کلیدهایی که لایهٔ داده در `summaryJson`/
 * `archivedTransactionsJson`/`extraJson` می‌گذارد. null یعنی آن کلید دست نمی‌خورد. [clearClosing] (بازگشایی، B130) همهٔ کلیدهای بستن
 * (`closedAt`، `closedBy`، `closingDocNumber`، `openingDocNumber`، `nextFiscalYearId`، `summary`، `archivedTransactions`، `archivedAccounts`،
 * `nativeCarriedBalances`) را برمی‌دارد.
 */
data class FiscalYearWrite(
    val year: FiscalYear,
    val closedAt: String? = null,
    val openingDocNumber: Long? = null,
    val closingNotes: String? = null,
    val nextFiscalYearId: String? = null,
    val summary: FiscalCloseSummary? = null,
    val archivedTransactions: List<Transaction>? = null,
    val archivedAccounts: List<Account>? = null,
    val carriedBalances: List<FiscalCarriedBalance>? = null,
    val openingDocument: FiscalOpeningDocument? = null,
    val clearClosing: Boolean = false,
)

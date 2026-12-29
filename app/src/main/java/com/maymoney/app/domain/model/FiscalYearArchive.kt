package com.maymoney.app.domain.model

/**
 * بایگانی یک سال بسته (فاز C، C-9 بخش ۲) که لایهٔ داده از `archivedTransactions`، `archivedAccounts`، `nextFiscalYearId` و
 * `nativeCarriedBalances` سطر `fiscal_years` می‌خواند. null یعنی کلید نبود (سال بستهٔ قدیمی یا نمونه).
 *
 * @property transactions اسناد بایگانی‌شده (همراه سند اختتامیه) به ترتیب آرایه.
 * @property accounts سرفصل‌های پیش از بستن.
 * @property nextFiscalYearId شناسهٔ سال بعدی خودساخته (`T`).
 * @property carriedBalances `initialBalance` هر سرفصل درست پس از بستن Native (برای نگهبان بازگشایی B129).
 */
data class FiscalYearArchive(
    val transactions: List<Transaction>?,
    val accounts: List<Account>?,
    val nextFiscalYearId: LegacyId?,
    val carriedBalances: List<FiscalCarriedBalance>?,
)

package com.maymoney.app.data.migration

import com.maymoney.app.data.mapper.TransactionLegMapper
import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.BankSms
import com.maymoney.app.domain.model.Budget
import com.maymoney.app.domain.model.CatalogItem
import com.maymoney.app.domain.model.CatalogMeta
import com.maymoney.app.domain.model.Cheque
import com.maymoney.app.domain.model.FiscalYear
import com.maymoney.app.domain.model.Installment
import com.maymoney.app.domain.model.Loan
import com.maymoney.app.domain.model.RecurringRule
import com.maymoney.app.domain.model.Shortcut
import com.maymoney.app.domain.model.StoredValue
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.model.UserProfile

/** تصویر کامل و تفکیک‌شدهٔ دادهٔ `kv_store` که در یک تراکنش در Room نوشته می‌شود. */
data class LegacySnapshot(
    val accounts: List<Account>,
    val transactions: List<Transaction>,
    val cheques: List<Cheque>,
    val loans: List<Loan>,
    val installments: List<Installment>,
    val budgets: List<Budget>,
    val fiscalYears: List<FiscalYear>,
    val shortcuts: List<Shortcut>,
    val recurringRules: List<RecurringRule>,
    val bankSms: List<BankSms>,
    val userProfile: UserProfile?,
    val catalogItems: List<CatalogItem>,
    val catalogMeta: List<CatalogMeta>,
    val storedValues: List<StoredValue>,
    val rawFallbackKeys: List<String>,
) {
    /** تعداد سطری که پس از نوشتن باید در هر جدول باشد. */
    fun expectedCounts(): Map<String, Int> = linkedMapOf(
        NativeTableNames.ACCOUNTS to accounts.size,
        NativeTableNames.TRANSACTIONS to transactions.size,
        NativeTableNames.TRANSACTION_LEGS to transactions.sumOf {
            (TransactionLegMapper.countOf(it.compoundSourcesJson) ?: 0) +
                (TransactionLegMapper.countOf(it.compoundDestinationsJson) ?: 0)
        },
        NativeTableNames.CHEQUES to cheques.size,
        NativeTableNames.LOANS to loans.size,
        NativeTableNames.INSTALLMENTS to installments.size,
        NativeTableNames.BUDGETS to budgets.size,
        NativeTableNames.FISCAL_YEARS to fiscalYears.size,
        NativeTableNames.SHORTCUTS to shortcuts.size,
        NativeTableNames.RECURRING_RULES to recurringRules.size,
        NativeTableNames.BANK_SMS to bankSms.size,
        NativeTableNames.USER_PROFILE to if (userProfile != null) 1 else 0,
        NativeTableNames.CATALOG_ITEMS to catalogItems.size,
        NativeTableNames.CATALOG_META to catalogMeta.size,
        NativeTableNames.STORED_VALUES to storedValues.size,
    )
}

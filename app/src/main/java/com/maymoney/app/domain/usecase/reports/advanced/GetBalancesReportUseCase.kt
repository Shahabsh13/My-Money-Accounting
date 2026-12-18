package com.maymoney.app.domain.usecase.reports.advanced

import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.Installment
import com.maymoney.app.domain.model.Loan
import com.maymoney.app.domain.model.StatementDocument
import com.maymoney.app.domain.repository.BankLogoRepository
import com.maymoney.app.domain.repository.InstallmentRepository
import com.maymoney.app.domain.repository.LoanRepository
import com.maymoney.app.domain.repository.ReportsAdvancedRepository
import com.maymoney.app.domain.usecase.ledger.LedgerAccountsSource

/**
 * دادهٔ فقط-خواندنی «گزارش مانده و دارایی‌ها» و «صورتحساب و گردش» (بند 9-5؛ [BalancesRules]، [StatementRules]): اسناد با یک خواندن
 * محدود (`BETWEEN` تا پایان بازه)، سرفصل‌های `accounts_v5`، وام‌ها و اقساط (کارت «بدهی‌ها و تعهدات» و سرمایه)، فیلدهای `extraJson`
 * حساب ([extra]: bankName) و کلیدهای لوگوی رسمی بانک. هیچ چیز نمی‌نویسد؛ `hesabno:currency` هرگز خوانده نمی‌شود.
 */
class GetBalancesReportUseCase(
    private val repository: ReportsAdvancedRepository,
    private val accounts: LedgerAccountsSource,
    private val loans: LoanRepository? = null,
    private val installments: InstallmentRepository? = null,
    private val logos: BankLogoRepository? = null,
    val extra: (Account, String) -> String? = { _, _ -> null },
) {
    suspend fun accounts(): List<Account> = accounts.accounts()

    /** اسناد تا [end] (خالی = همه) به ترتیب اصلی، با فیلدهای نمایشی ردیف. */
    suspend fun documents(end: String = ""): List<StatementDocument> =
        repository.statementDocumentsBetween(FIRST_DATE, end.ifEmpty { LAST_DATE })

    suspend fun loans(): List<Loan> = loans?.getAll().orEmpty()

    suspend fun installments(): List<Installment> = installments?.getAll().orEmpty()

    suspend fun logoKeys(): List<String> = logos?.keys().orEmpty()

    suspend fun logo(key: String): ByteArray? = logos?.logo(key)

    private companion object {
        const val FIRST_DATE = "0000/00/00"
        const val LAST_DATE = "9999/99/99"
    }
}

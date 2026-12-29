package com.maymoney.app.ui.feature.reports

import com.maymoney.app.data.mapper.AccountExtraFields
import com.maymoney.app.domain.model.Installment
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.Loan
import com.maymoney.app.domain.repository.InstallmentRepository
import com.maymoney.app.domain.repository.LoanRepository
import com.maymoney.app.domain.usecase.ledger.LedgerAccountsSource
import com.maymoney.app.domain.usecase.reports.advanced.GetBalancesReportUseCase
import com.maymoney.app.reports.AdvancedReportsTestData
import com.maymoney.app.reports.BalancesStatementTestData

/**
 * «گزارش مانده ها» و «صورتحساب» (بند 9-5) روی دادهٔ ساختگی مرجع بند ۹ با مخزن‌های جعلی فقط-خواندنی (اسناد بازه با فیلدهای نمایشی،
 * وام‌ها و اقساط seed، لوگوهای رسمی بانک)؛ امروز ۱۴۰۵/۰۹/۱۹ مثل مرجع‌ها.
 */
object BalancesUiTestData {
    class Setup(val stored: ReportsTestData.Stored, val advanced: ReportsAdvancedUiTestData.Advanced, val balances: BalancesViewModel, val statement: StatementViewModel)

    private class Loans(private val items: List<Loan>) : LoanRepository {
        override suspend fun getAll() = items
        override suspend fun replaceAll(items: List<Loan>) = error("read-only")
        override suspend fun count() = items.size
    }

    private class Installments(private val items: List<Installment>) : InstallmentRepository {
        override suspend fun getAll() = items
        override suspend fun replaceAll(items: List<Installment>) = error("read-only")
        override suspend fun count() = items.size
        override suspend fun getForLoan(loanId: LegacyId) = items.filter { it.loanId == loanId }
    }

    fun setup(
        theme: String? = null,
        edit: com.maymoney.app.domain.usecase.exports.EditExportedFilesUseCase? = null,
        clock: () -> com.maymoney.app.ui.feature.exported.ExportMoment = { com.maymoney.app.ui.feature.exported.ExportMoment(1767000000000L, 1404, 10, 8, 12, 50) },
    ): Setup {
        val values = mutableMapOf<String, String>()
        if (theme != null) values["hesabno:theme"] = theme
        val stored = ReportsTestData.Stored(values)
        val advanced = ReportsAdvancedUiTestData.Advanced(AdvancedReportsTestData.transactions, values)
        val accounts = LedgerAccountsSource(ReportsTestData.Accounts(AdvancedReportsTestData.accounts))
        val use = GetBalancesReportUseCase(
            advanced, accounts, Loans(BalancesStatementTestData.loans), Installments(BalancesStatementTestData.installments), ReportsAdvancedUiTestData.logos,
            AccountExtraFields::text,
        )
        val balances = BalancesViewModel(use, stored, { ReportsAdvancedUiTestData.today }, { ReportsAdvancedUiTestData.today }, edit, clock)
        val statement = StatementViewModel(use, stored, { ReportsAdvancedUiTestData.today }, edit, clock)
        balances.open()
        statement.open()
        return Setup(stored, advanced, balances, statement)
    }
}

package com.maymoney.app.ui.feature.reports

import com.maymoney.app.data.mapper.AccountExtraFields
import com.maymoney.app.domain.model.Installment
import com.maymoney.app.domain.model.LegacyId
import com.maymoney.app.domain.model.Loan
import com.maymoney.app.domain.model.ProjectFamilyEntry
import com.maymoney.app.domain.model.ProjectFamilyMetaRecord
import com.maymoney.app.domain.repository.InstallmentRepository
import com.maymoney.app.domain.repository.LoanRepository
import com.maymoney.app.domain.repository.ProjectFamilyPageRepository
import com.maymoney.app.domain.usecase.ledger.LedgerAccountsSource
import com.maymoney.app.domain.usecase.reports.advanced.GetBalancesReportUseCase
import com.maymoney.app.domain.usecase.reports.advanced.GetFamilyProjectReportUseCase
import com.maymoney.app.reports.AdvancedReportsTestData
import com.maymoney.app.reports.BalancesStatementTestData
import com.maymoney.app.reports.FamilyTrialTestData

/**
 * «اعضای خانواده و پروژه‌ها» و «ترازنامه آزمایشی» (بند 9-6) روی دادهٔ ساختگی مرجع بند ۹ با مخزن‌های جعلی فقط-خواندنی (اسناد، نام‌های
 * ذخیره‌شدهٔ پروژه/خانواده، وام‌ها و اقساط seed)؛ امروز ۱۴۰۵/۰۹/۱۹ مثل مرجع‌ها. [Names.reads] شمار خواندن نام‌ها (هیچ نوشتنی ندارد).
 */
object FamilyTrialUiTestData {
    class Setup(val stored: ReportsTestData.Stored, val advanced: ReportsAdvancedUiTestData.Advanced, val family: FamilyProjectViewModel, val trial: TrialBalanceViewModel, val names: Names)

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

    /** نام‌های `hesabno:projects` / `hesabno:familyMembers` مرجع؛ `family_members` قدیمی خالی. */
    class Names(private val projects: List<String?>, private val members: List<String?>, private val legacy: List<String?> = emptyList()) : ProjectFamilyPageRepository {
        var reads = 0
        private fun entries(list: List<String?>) = list.mapIndexed { i, n -> ProjectFamilyEntry(i, n, n ?: "") }
        override suspend fun getProjects() = entries(projects).also { reads++ }
        override suspend fun getFamilyMembers() = entries(members).also { reads++ }
        override suspend fun getLegacyFamilyMembers() = entries(legacy).also { reads++ }
        override suspend fun getProjectMeta(): List<ProjectFamilyMetaRecord> = emptyList()
        override suspend fun getFamilyMemberMeta(): List<ProjectFamilyMetaRecord> = emptyList()
        override suspend fun getDocumentProjects(): List<String> = emptyList()
        override suspend fun getDocumentFamilyMembers(): List<String> = emptyList()
    }

    /**
     * ساعت آزمون: هر خروجی یک میلی‌ثانیه پس از قبلی (`Date.now()` واقعی هرگز در دو کلیک پیاپی برابر نیست). شناسهٔ رکورد `exp-<now>` است و
     * `Vo` قلم هم‌شناسه را جایگزین می‌کند، پس ساعت ثابت دو خروجی پیاپی را یکی می‌کرد (run 52488829428). تاریخ/ساعت نمایشی ثابت می‌ماند.
     */
    fun advancingClock(): () -> com.maymoney.app.ui.feature.exported.ExportMoment {
        var next = 1767000000000L
        return { com.maymoney.app.ui.feature.exported.ExportMoment(next++, 1404, 10, 8, 12, 50) }
    }

    fun setup(
        theme: String? = null,
        names: Names = Names(FamilyTrialTestData.projects, FamilyTrialTestData.familyMembers),
        transactions: List<com.maymoney.app.domain.model.Transaction> = AdvancedReportsTestData.transactions,
        edit: com.maymoney.app.domain.usecase.exports.EditExportedFilesUseCase? = null,
        clock: () -> com.maymoney.app.ui.feature.exported.ExportMoment = advancingClock(),
    ): Setup {
        val values = mutableMapOf<String, String>()
        if (theme != null) values["hesabno:theme"] = theme
        val stored = ReportsTestData.Stored(values)
        val advanced = ReportsAdvancedUiTestData.Advanced(transactions, values)
        val accounts = LedgerAccountsSource(ReportsTestData.Accounts(AdvancedReportsTestData.accounts))
        val balances = GetBalancesReportUseCase(
            advanced, accounts, Loans(BalancesStatementTestData.loans), Installments(BalancesStatementTestData.installments), ReportsAdvancedUiTestData.logos,
            AccountExtraFields::text,
        )
        val family = FamilyProjectViewModel(GetFamilyProjectReportUseCase(advanced, accounts, names), stored) { ReportsAdvancedUiTestData.today }
        val trial = TrialBalanceViewModel(balances, stored, { ReportsAdvancedUiTestData.today }, { ReportsAdvancedUiTestData.today }, edit, clock)
        family.open()
        trial.open()
        return Setup(stored, advanced, family, trial, names)
    }
}

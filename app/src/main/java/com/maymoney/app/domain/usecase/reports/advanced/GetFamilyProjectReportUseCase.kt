package com.maymoney.app.domain.usecase.reports.advanced

import com.maymoney.app.domain.model.Account
import com.maymoney.app.domain.model.StatementDocument
import com.maymoney.app.domain.repository.ProjectFamilyPageRepository
import com.maymoney.app.domain.repository.ReportsAdvancedRepository
import com.maymoney.app.domain.usecase.ledger.LedgerAccountsSource

/**
 * دادهٔ فقط-خواندنی «اعضای خانواده و پروژه‌ها» (بند 9-6؛ [FamilyProjectRules]): اسناد (همهٔ زمان‌ها، مثل 109) با یک خواندن محدود،
 * سرفصل‌ها (تفکیک تصمیم ۴)، نام‌های ذخیره‌شدهٔ پروژه‌ها و اعضای خانواده (`familyMembers`، خالی ⇒ `family_members`) و دستهٔ سند اصلی
 * رسیدهای برگشت وجه بی‌گروه (تصمیم ۲). هیچ چیز نمی‌نویسد (WebView کلید قدیمی را در `familyMembers` می‌نویسد، B1).
 */
class GetFamilyProjectReportUseCase(
    private val repository: ReportsAdvancedRepository,
    private val accounts: LedgerAccountsSource,
    private val names: ProjectFamilyPageRepository? = null,
) {
    /** داده‌ی گزارش؛ [refunds] دستهٔ سند اصلی هر رسید برگشت وجه بی‌گروه با شمارهٔ متنی آن. */
    class Data(
        val accounts: List<Account>,
        val documents: List<StatementDocument>,
        val projects: List<String?>,
        val familyMembers: List<String?>,
        val refunds: Map<String, String?>,
    )

    suspend operator fun invoke(): Data {
        val docs = repository.statementDocumentsBetween(FIRST_DATE, LAST_DATE)
        val refundNumbers = docs.map { it.report.document }
            .filter { it.isRefundReceipt && it.type == "income" && !it.isCompound && it.refundCategoryGroup.isNullOrEmpty() }
            .mapNotNull { it.reversalOfDocNumber?.text }
            .toSet()
        val projects = names?.getProjects().orEmpty().map { it.name }
        val members = names?.getFamilyMembers().orEmpty().ifEmpty { names?.getLegacyFamilyMembers().orEmpty() }.map { it.name }
        return Data(accounts.accounts(), docs, projects, members, refundNumbers.associateWith { repository.refundSourceCategory(it) })
    }

    private companion object {
        const val FIRST_DATE = "0000/00/00"
        const val LAST_DATE = "9999/99/99"
    }
}

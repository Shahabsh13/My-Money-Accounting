package com.maymoney.app.ui.feature.reports

import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.usecase.ledger.LedgerAccountsSource
import com.maymoney.app.domain.usecase.reports.advanced.GetFinancialSummaryUseCase
import com.maymoney.app.reports.AdvancedReportsTestData

/**
 * «خلاصه گزارش مالی» (بند 9-3) روی دادهٔ ساختگی مرجع بند ۹ با مخزن‌های جعلی فقط-خواندنی ([ReportsAdvancedUiTestData.Advanced]
 * فقط اسناد بازه، سند اصلی رسید برگشت و کلیدهای مجاز را می‌دهد)؛ امروز ۱۴۰۵/۰۹/۱۹ مثل مرجع‌ها.
 */
object FinancialSummaryUiTestData {
    class Setup(val stored: ReportsTestData.Stored, val advanced: ReportsAdvancedUiTestData.Advanced, val viewModel: FinancialSummaryViewModel)

    fun viewModel(theme: String? = null, items: List<Transaction> = AdvancedReportsTestData.transactions): Setup {
        val values = mutableMapOf<String, String>()
        if (theme != null) values["hesabno:theme"] = theme
        val stored = ReportsTestData.Stored(values)
        val advanced = ReportsAdvancedUiTestData.Advanced(items, values)
        val accounts = LedgerAccountsSource(ReportsTestData.Accounts(AdvancedReportsTestData.accounts))
        val vm = FinancialSummaryViewModel(
            GetFinancialSummaryUseCase(advanced, accounts), stored, { ReportsAdvancedUiTestData.today }, { ReportsAdvancedUiTestData.today },
        )
        vm.open()
        return Setup(stored, advanced, vm)
    }

    /** همان لمس‌های مرجع `reports-summary`: «انتخاب حساب» ⇒ «گزارش تجمیعی کل هزینه‌ها» ⇒ «تأیید و اعمال در گزارش». */
    fun selectExpenses(vm: FinancialSummaryViewModel) {
        vm.openPicker()
        vm.pickerTab("expense")
        vm.pickerTop()
        vm.pickerConfirm()
    }
}

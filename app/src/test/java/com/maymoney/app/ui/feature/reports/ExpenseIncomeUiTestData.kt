package com.maymoney.app.ui.feature.reports

import com.maymoney.app.data.mapper.AccountExtraFields
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.usecase.ledger.LedgerAccountsSource
import com.maymoney.app.domain.usecase.reports.advanced.GetExpenseIncomeReportUseCase
import com.maymoney.app.reports.AdvancedReportsTestData

/**
 * «گزارش هزینه و درآمد» (بند 9-4) روی دادهٔ ساختگی مرجع بند ۹ با مخزن‌های جعلی فقط-خواندنی ([ReportsAdvancedUiTestData.Advanced]
 * فقط اسناد بازه و سند اصلی رسید برگشت را می‌دهد) و لوگوهای رسمی بانک از فایل WebView؛ امروز ۱۴۰۵/۰۹/۱۹ مثل مرجع‌ها.
 */
object ExpenseIncomeUiTestData {
    class Setup(val stored: ReportsTestData.Stored, val advanced: ReportsAdvancedUiTestData.Advanced, val viewModel: ExpenseIncomeViewModel)

    fun viewModel(theme: String? = null, items: List<Transaction> = AdvancedReportsTestData.transactions): Setup {
        val values = mutableMapOf<String, String>()
        if (theme != null) values["hesabno:theme"] = theme
        val stored = ReportsTestData.Stored(values)
        val advanced = ReportsAdvancedUiTestData.Advanced(items, values)
        val accounts = LedgerAccountsSource(ReportsTestData.Accounts(AdvancedReportsTestData.accounts))
        val logos = ReportsAdvancedUiTestData.logos
        val vm = ExpenseIncomeViewModel(
            GetExpenseIncomeReportUseCase(advanced, accounts, logos, AccountExtraFields::text), stored,
            { ReportsAdvancedUiTestData.today }, { ReportsAdvancedUiTestData.today }, logos,
        )
        vm.open()
        return Setup(stored, advanced, vm)
    }
}

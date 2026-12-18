package com.maymoney.app.ui.feature.reports

import com.maymoney.app.data.mapper.LedgerDocumentMapper
import com.maymoney.app.data.repository.BankLogoRepositoryImpl
import com.maymoney.app.domain.JalaliDate
import com.maymoney.app.domain.model.ReportDocument
import com.maymoney.app.domain.model.Transaction
import com.maymoney.app.domain.repository.ReportsAdvancedRepository
import com.maymoney.app.domain.usecase.ledger.LedgerAccountsSource
import com.maymoney.app.domain.usecase.reports.GetReportDrillDownUseCase
import com.maymoney.app.domain.usecase.reports.GetSimpleReportUseCase
import com.maymoney.app.domain.usecase.reports.advanced.GetReportsModeUseCase
import com.maymoney.app.reports.AdvancedReportsTestData
import java.io.File
import kotlinx.coroutines.runBlocking

/**
 * دادهٔ ساختگی مرجع بند ۹ (`seeds/reports-advanced.cjs`، همان اسناد و سرفصل‌های `advanced-reports-reference.json`) با مخزن‌های
 * جعلی فقط-خواندنی برای آزمون‌های رابط 9-2؛ امروز ۱۴۰۵/۰۹/۱۹ مثل مرجع‌ها.
 */
object ReportsAdvancedUiTestData {
    val today = JalaliDate(1405, 9, 19)

    /** وضعیت `SIMPLE_M09` مرجع (`hesabno:simpleReports_*`). */
    fun m09(extra: Map<String, String> = emptyMap()): MutableMap<String, String> = (
        mapOf(
            "periodType" to "monthly", "year" to "1405", "month" to "9", "activeTab" to "expense", "chartMode" to "compare", "breakdownView" to "list",
        ) + extra
        ).mapKeys { "hesabno:simpleReports_${it.key}" }.toMutableMap()

    /** `ReportsAdvancedRepository` جعلی: اسناد بازه، سند اصلی رسید برگشت و فقط کلیدهای مجاز (هیچ متد نوشتن ندارد). */
    class Advanced(private val items: List<Transaction>, private val stored: Map<String, String>) : ReportsAdvancedRepository {
        val keysRead = mutableListOf<String>()
        override suspend fun documentsBetween(fromDate: String, toDate: String): List<ReportDocument> =
            AdvancedReportsTestData.documents(items).filter { (it.document.date ?: "") >= fromDate && (it.document.date ?: "") <= toDate }

        /** بند 9-5: همان اسناد بازه با فیلدهای نمایشی ردیف (پروژه، عضو، توضیحات، چک). */
        override suspend fun statementDocumentsBetween(fromDate: String, toDate: String): List<com.maymoney.app.domain.model.StatementDocument> =
            items.filter { (it.date ?: "") >= fromDate && (it.date ?: "") <= toDate }.map(com.maymoney.app.data.mapper.StatementDocumentMapper::fromTransaction)

        override suspend fun refundSourceCategory(documentNumber: String): String? = AdvancedReportsTestData.refundSource(items)(documentNumber)

        override suspend fun storedValue(key: String): String? {
            require(key == "hesabno:reportsMode" || key.startsWith("hesabno:simpleReports_")) { "key not allowed: $key" }
            keysRead += key
            return stored[key]
        }
    }

    val logos: BankLogoRepositoryImpl by lazy {
        val asset = listOf(File("src/main/assets"), File("app/src/main/assets")).map { File(it, BankLogoRepositoryImpl.ASSET_PATH) }.first { it.exists() }
        // پیش‌بارگذاری: خواندن بعدی از حافظه است و ViewModel بی‌تعویض رشته (Dispatchers.IO) وضعیت را می‌دهد.
        BankLogoRepositoryImpl { asset.inputStream() }.also { runBlocking { it.logo("ملت") } }
    }

    class Setup(val stored: ReportsTestData.Stored, val advanced: Advanced, val viewModel: ReportsViewModel)

    fun viewModel(
        stored: MutableMap<String, String> = m09(),
        items: List<Transaction> = AdvancedReportsTestData.transactions,
        theme: String? = null,
    ): Setup {
        if (theme != null) stored["hesabno:theme"] = theme
        val store = ReportsTestData.Stored(stored)
        val advanced = Advanced(items, stored)
        val accounts = LedgerAccountsSource(ReportsTestData.Accounts(AdvancedReportsTestData.accounts))
        val simple = GetSimpleReportUseCase(
            ReportsTestData.Transactions(items), accounts, store, LedgerDocumentMapper::fromTransaction, ReportsTestData.RefundLedger(items),
        )
        val vm = ReportsViewModel(
            simple, store, { today }, { today },
            getDrillDown = GetReportDrillDownUseCase(advanced, accounts),
            getMode = GetReportsModeUseCase(advanced),
            bankLogos = logos,
        )
        return Setup(store, advanced, vm)
    }
}

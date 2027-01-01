package com.maymoney.app.di

import android.content.Context
import androidx.room.Room
import com.maymoney.app.data.local.dao.BudgetDao
import com.maymoney.app.data.local.dao.FiscalYearDao
import com.maymoney.app.data.local.dao.InstallmentDao
import com.maymoney.app.data.local.dao.LinkingBudgetDao
import com.maymoney.app.data.local.dao.LinkingFiscalYearDao
import com.maymoney.app.data.local.dao.LinkingInstallmentDao
import com.maymoney.app.data.local.dao.LinkingLoanDao
import com.maymoney.app.data.local.dao.LinkingRecurringRuleDao
import com.maymoney.app.data.local.dao.LinkingShortcutDao
import com.maymoney.app.data.local.dao.LinkingTransactionDao
import com.maymoney.app.data.local.dao.LinkingTransactionLegDao
import com.maymoney.app.data.local.dao.LoanDao
import com.maymoney.app.data.local.dao.RecurringRuleDao
import com.maymoney.app.data.local.dao.ShortcutDao
import com.maymoney.app.data.local.dao.TransactionDao
import com.maymoney.app.data.local.dao.TransactionLegDao
import com.maymoney.app.data.local.db.AccountLinker
import com.maymoney.app.data.local.db.AppDatabase
import com.maymoney.app.data.local.db.AppDatabaseMigrations
import com.maymoney.app.data.local.db.RoomTransactionRunner
import com.maymoney.app.data.local.db.TransactionRunner
import com.maymoney.app.data.mapper.AccountExtraFields
import com.maymoney.app.data.mapper.HomeExtraFields
import com.maymoney.app.data.mapper.LedgerDocumentMapper
import com.maymoney.app.data.mapper.TransactionExtraFields
import com.maymoney.app.data.mapper.TransactionLegMapper
import com.maymoney.app.data.migration.LegacyDataMigratorFactory
import com.maymoney.app.data.repository.AccountRepositoryImpl
import com.maymoney.app.data.repository.BackupPageRepositoryImpl
import com.maymoney.app.data.repository.BankLogoRepositoryImpl
import com.maymoney.app.data.repository.BankSmsPageRepositoryImpl
import com.maymoney.app.data.repository.BankSmsRepositoryImpl
import com.maymoney.app.data.repository.BudgetPageRepositoryImpl
import com.maymoney.app.data.repository.BudgetRepositoryImpl
import com.maymoney.app.data.repository.CatalogRepositoryImpl
import com.maymoney.app.data.repository.ChequePageRepositoryImpl
import com.maymoney.app.data.repository.ChequeRepositoryImpl
import com.maymoney.app.data.repository.ChequeWriteRepositoryImpl
import com.maymoney.app.data.repository.CloudDriveStatusRepositoryImpl
import com.maymoney.app.data.repository.DevicePermissionRepositoryImpl
import com.maymoney.app.data.repository.FiscalYearPageRepositoryImpl
import com.maymoney.app.data.repository.FiscalYearRepositoryImpl
import com.maymoney.app.data.repository.InstallmentRepositoryImpl
import com.maymoney.app.data.repository.LedgerRepositoryImpl
import com.maymoney.app.data.repository.LoanPageRepositoryImpl
import com.maymoney.app.data.repository.LoanRepositoryImpl
import com.maymoney.app.data.repository.ProfilePageRepositoryImpl
import com.maymoney.app.data.repository.ProjectFamilyPageRepositoryImpl
import com.maymoney.app.data.repository.RecurringPageRepositoryImpl
import com.maymoney.app.data.repository.RecurringRuleRepositoryImpl
import com.maymoney.app.data.repository.ReportsAdvancedRepositoryImpl
import com.maymoney.app.data.repository.SettingsPageRepositoryImpl
import com.maymoney.app.data.repository.ShortcutRepositoryImpl
import com.maymoney.app.data.repository.ShortcutWriteRepositoryImpl
import com.maymoney.app.data.repository.StoredValueRepositoryImpl
import com.maymoney.app.data.repository.TransactionAttachmentRepositoryImpl
import com.maymoney.app.data.repository.TransactionListRepositoryImpl
import com.maymoney.app.data.repository.TransactionRepositoryImpl
import com.maymoney.app.data.repository.TransactionWriteRepositoryImpl
import com.maymoney.app.data.repository.UserProfileRepositoryImpl
import com.maymoney.app.domain.migration.LegacyDataMigrator
import com.maymoney.app.domain.model.TransactionCardLeg
import com.maymoney.app.domain.repository.AccountRepository
import com.maymoney.app.domain.repository.BackupPageRepository
import com.maymoney.app.domain.repository.BankLogoRepository
import com.maymoney.app.domain.repository.BankSmsPageRepository
import com.maymoney.app.domain.repository.BankSmsRepository
import com.maymoney.app.domain.repository.BudgetPageRepository
import com.maymoney.app.domain.repository.BudgetRepository
import com.maymoney.app.domain.repository.CatalogRepository
import com.maymoney.app.domain.repository.ChequePageRepository
import com.maymoney.app.domain.repository.ChequeRepository
import com.maymoney.app.domain.repository.CloudDriveStatusRepository
import com.maymoney.app.domain.repository.DevicePermissionRepository
import com.maymoney.app.domain.repository.FiscalYearPageRepository
import com.maymoney.app.domain.repository.FiscalYearRepository
import com.maymoney.app.domain.repository.InstallmentRepository
import com.maymoney.app.domain.repository.LedgerRepository
import com.maymoney.app.domain.repository.LoanPageRepository
import com.maymoney.app.domain.repository.LoanRepository
import com.maymoney.app.domain.repository.ProfilePageRepository
import com.maymoney.app.domain.repository.ProjectFamilyPageRepository
import com.maymoney.app.domain.repository.RecurringPageRepository
import com.maymoney.app.domain.repository.RecurringRuleRepository
import com.maymoney.app.domain.repository.ReportsAdvancedRepository
import com.maymoney.app.domain.repository.SettingsPageRepository
import com.maymoney.app.domain.repository.ShortcutRepository
import com.maymoney.app.domain.repository.ShortcutWriteRepository
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.repository.TransactionAttachmentRepository
import com.maymoney.app.domain.repository.TransactionListRepository
import com.maymoney.app.domain.repository.TransactionRepository
import com.maymoney.app.domain.repository.TransactionWriteRepository
import com.maymoney.app.domain.repository.UserProfileRepository
import com.maymoney.app.domain.usecase.GetAccountBalanceUseCase
import com.maymoney.app.domain.usecase.GetAccountBalancesUseCase
import com.maymoney.app.domain.usecase.GetAccountStatementUseCase
import com.maymoney.app.domain.usecase.GetHomeSummaryUseCase
import com.maymoney.app.domain.usecase.GetMonthlyTotalsUseCase
import com.maymoney.app.domain.usecase.GetPeriodTotalsUseCase
import com.maymoney.app.domain.usecase.backup.GetBackupPageUseCase
import com.maymoney.app.domain.usecase.budgets.GetBudgetPageUseCase
import com.maymoney.app.domain.usecase.cheques.EditChequesUseCase
import com.maymoney.app.domain.usecase.cheques.GetChequePageUseCase
import com.maymoney.app.domain.usecase.fiscal.GetFiscalYearPageUseCase
import com.maymoney.app.domain.usecase.home.GetCategoryBarsUseCase
import com.maymoney.app.domain.usecase.home.GetCategoryDonutUseCase
import com.maymoney.app.domain.usecase.home.GetHomeBanksUseCase
import com.maymoney.app.domain.usecase.home.GetHomeCardsUseCase
import com.maymoney.app.domain.usecase.home.GetHomeQuickListsUseCase
import com.maymoney.app.domain.usecase.home.GetRecentTransactionsUseCase
import com.maymoney.app.domain.usecase.home.GetTodayTransactionsUseCase
import com.maymoney.app.domain.usecase.home.GetHomeBreakdownUseCase
import com.maymoney.app.domain.usecase.ledger.LedgerAccountsSource
import com.maymoney.app.domain.usecase.loans.GetLoanPageUseCase
import com.maymoney.app.domain.usecase.more.GetMorePageUseCase
import com.maymoney.app.domain.usecase.payambank.GetBankSmsPageUseCase
import com.maymoney.app.domain.usecase.profile.GetProfilePageUseCase
import com.maymoney.app.domain.usecase.projects.GetProjectFamilyPageUseCase
import com.maymoney.app.domain.usecase.recurring.GetRecurringPageUseCase
import com.maymoney.app.domain.usecase.reports.GetReportDrillDownUseCase
import com.maymoney.app.domain.usecase.reports.GetSimpleReportUseCase
import com.maymoney.app.domain.usecase.reports.advanced.GetBalancesReportUseCase
import com.maymoney.app.domain.usecase.reports.advanced.GetExpenseIncomeReportUseCase
import com.maymoney.app.domain.usecase.reports.advanced.GetFamilyProjectReportUseCase
import com.maymoney.app.domain.usecase.reports.advanced.GetFinancialSummaryUseCase
import com.maymoney.app.domain.usecase.reports.advanced.GetReportsModeUseCase
import com.maymoney.app.domain.usecase.settings.GetPermissionsPageUseCase
import com.maymoney.app.domain.usecase.settings.GetSettingsPageUseCase
import com.maymoney.app.domain.usecase.transactions.AddTransactionUseCase
import com.maymoney.app.domain.usecase.transactions.CorrectionDocumentUseCase
import com.maymoney.app.domain.usecase.transactions.EditTransactionUseCase
import com.maymoney.app.domain.usecase.transactions.GetPickerAccountsUseCase
import com.maymoney.app.domain.usecase.transactions.GetTransactionCardUseCase
import com.maymoney.app.domain.usecase.transactions.GetTransactionDateLimitUseCase
import com.maymoney.app.domain.usecase.transactions.GetTransactionListUseCase
import com.maymoney.app.data.repository.DevicePreferenceRepositoryImpl
import com.maymoney.app.domain.model.DevicePreferenceKey
import com.maymoney.app.domain.repository.DevicePreferenceRepository

/**
 * ظرف ساده و دستی وابستگی‌ها (بدون Hilt). یک نمونه برای کل برنامه کافی است و همه‌چیز lazy ساخته می‌شود،
 * پس تا وقتی کسی مخزنی نخواهد، فایل دیتابیس هم ساخته نمی‌شود.
 *
 * launcher تولیدی (MainActivity) از آن استفاده نمی‌کند؛ فعلاً فقط پیش‌نمایش debug آن را می‌سازد (مرحلهٔ ۵الف).
 */
class AppContainer(context: Context, private val databaseName: String = AppDatabase.DATABASE_NAME) {
    private val appContext: Context = context.applicationContext

    private val database: AppDatabase by lazy {
        Room.databaseBuilder(appContext, AppDatabase::class.java, databaseName).addMigrations(*AppDatabaseMigrations.ALL).build()
    }

    private val transactionRunner: TransactionRunner by lazy { RoomTransactionRunner(database) }

    // B155: هر نوشتن سند از این دو DAO می‌گذرد تا نام‌های سرفصل با شناسهٔ پایدار پیوند بخورند؛ تغییر نام سرفصل با همین شناسه هم‌گام می‌شود.
    private val accountLinker: AccountLinker by lazy { AccountLinker(database.accountLinkDao()) }
    private val linkedTransactionDao: TransactionDao by lazy { LinkingTransactionDao(database.transactionDao(), database.accountLinkDao(), accountLinker) }
    private val linkedTransactionLegDao: TransactionLegDao by lazy { LinkingTransactionLegDao(database.transactionLegDao(), accountLinker) }

    // B156: نام‌های سرفصل بیرون از اسناد و اسناد بایگانی سال‌های بسته هم با شناسه پیوند می‌خورند (همهٔ نوشتن‌کننده‌ها از این DAOها).
    private val linkedBudgetDao: BudgetDao by lazy { LinkingBudgetDao(database.budgetDao(), accountLinker) }
    private val linkedRecurringRuleDao: RecurringRuleDao by lazy { LinkingRecurringRuleDao(database.recurringRuleDao(), accountLinker) }
    private val linkedShortcutDao: ShortcutDao by lazy { LinkingShortcutDao(database.shortcutDao(), accountLinker) }
    private val linkedLoanDao: LoanDao by lazy { LinkingLoanDao(database.loanDao(), accountLinker) }
    private val linkedInstallmentDao: InstallmentDao by lazy { LinkingInstallmentDao(database.installmentDao(), accountLinker) }
    private val linkedFiscalYearDao: FiscalYearDao by lazy { LinkingFiscalYearDao(database.fiscalYearDao(), accountLinker) }

    val accountRepository: AccountRepository by lazy { AccountRepositoryImpl(database.accountDao(), transactionRunner) }
    val transactionRepository: TransactionRepository by lazy { TransactionRepositoryImpl(linkedTransactionDao, linkedTransactionLegDao, transactionRunner) }
    val chequeRepository: ChequeRepository by lazy { ChequeRepositoryImpl(database.chequeDao(), transactionRunner) }
    val loanRepository: LoanRepository by lazy { LoanRepositoryImpl(linkedLoanDao, transactionRunner) }
    val installmentRepository: InstallmentRepository by lazy { InstallmentRepositoryImpl(linkedInstallmentDao, transactionRunner) }
    val budgetRepository: BudgetRepository by lazy { BudgetRepositoryImpl(linkedBudgetDao, transactionRunner) }
    val fiscalYearRepository: FiscalYearRepository by lazy { FiscalYearRepositoryImpl(linkedFiscalYearDao, transactionRunner) }
    val shortcutRepository: ShortcutRepository by lazy { ShortcutRepositoryImpl(linkedShortcutDao, transactionRunner) }
    val recurringRuleRepository: RecurringRuleRepository by lazy { RecurringRuleRepositoryImpl(linkedRecurringRuleDao, transactionRunner) }
    val bankSmsRepository: BankSmsRepository by lazy { BankSmsRepositoryImpl(database.bankSmsDao(), transactionRunner) }
    val userProfileRepository: UserProfileRepository by lazy { UserProfileRepositoryImpl(database.userProfileDao()) }
    val storedValueRepository: StoredValueRepository by lazy { StoredValueRepositoryImpl(database.storedValueDao()) }
    /** فاز C (C-8b2): چشم «مخفی کردن مبالغ» خانه، مشترک با فهرست تراکنش‌ها؛ فقط حافظه (مثل `x` ریشهٔ WebView)، هرگز ذخیره نمی‌شود. */
    val amountsVisibility: com.maymoney.app.ui.state.AmountsVisibility by lazy { com.maymoney.app.ui.state.AmountsVisibility() }
    val catalogRepository: CatalogRepository by lazy {
        CatalogRepositoryImpl(database.catalogItemDao(), database.catalogMetaDao(), transactionRunner)
    }

    // دفترکل و مانده‌ها (مرحلهٔ ۴): تجمیع در SQL روی Dispatchers.IO؛ هنوز هیچ ViewModelی از آن‌ها استفاده نمی‌کند.
    val ledgerRepository: LedgerRepository by lazy { LedgerRepositoryImpl(database.ledgerDao()) }
    private val ledgerAccounts: LedgerAccountsSource by lazy { LedgerAccountsSource(accountRepository) }
    val getAccountBalances: GetAccountBalancesUseCase by lazy { GetAccountBalancesUseCase(ledgerAccounts, ledgerRepository) }
    val getAccountBalance: GetAccountBalanceUseCase by lazy { GetAccountBalanceUseCase(getAccountBalances) }
    val getAccountStatement: GetAccountStatementUseCase by lazy { GetAccountStatementUseCase(ledgerAccounts, ledgerRepository) }
    val getMonthlyTotals: GetMonthlyTotalsUseCase by lazy { GetMonthlyTotalsUseCase(ledgerAccounts, ledgerRepository) }
    val getPeriodTotals: GetPeriodTotalsUseCase by lazy { GetPeriodTotalsUseCase(ledgerAccounts, ledgerRepository) }

    // خانه (مرحلهٔ ۵ب): فقط پیش‌نمایش debug از آن استفاده می‌کند.
    val getHomeSummary: GetHomeSummaryUseCase by lazy {
        GetHomeSummaryUseCase(ledgerAccounts, getPeriodTotals, getAccountBalances, AccountExtraFields::isCashType)
    }
    val getHomeCards: GetHomeCardsUseCase by lazy {
        GetHomeCardsUseCase(
            transactionRepository, bankSmsRepository, installmentRepository,
            HomeExtraFields::checkDateFallback, HomeExtraFields::isSmsRegistered,
            smsCounts = { getBankSmsCounts() },
        )
    }

    /** B222: شمار کارت «پیام‌بانک» خانه = همان تعریف صفحهٔ پیامبانک (نادیده‌گرفته‌ها بیرون). */
    val getBankSmsCounts: com.maymoney.app.domain.usecase.payambank.GetBankSmsCountsUseCase by lazy {
        com.maymoney.app.domain.usecase.payambank.GetBankSmsCountsUseCase(getBankSmsPage) { m, a -> smsCapture.matches(m, a) }
    }

    val getTodayTransactions: GetTodayTransactionsUseCase by lazy {
        GetTodayTransactionsUseCase(
            transactionRepository, ledgerAccounts, ledgerRepository,
            LedgerDocumentMapper::fromTransaction, HomeExtraFields::checkReturnedWithCorrection,
        )
    }

    /** 4b (۲۰۲۶-۱۲-۳۰): پنجرهٔ «هزینه‌ها و درآمدها» خانه (`D9` + 152). */
    val getHomeBreakdown: GetHomeBreakdownUseCase by lazy {
        GetHomeBreakdownUseCase(
            transactionRepository, ledgerAccounts, ledgerRepository, LedgerDocumentMapper::fromTransaction,
        ) { shortName -> bankLogos.logo(shortName) }
    }

    val getCategoryBars: GetCategoryBarsUseCase by lazy {
        GetCategoryBarsUseCase(transactionRepository, ledgerAccounts, ledgerRepository, LedgerDocumentMapper::fromTransaction)
    }

    val getHomeQuickLists: GetHomeQuickListsUseCase by lazy {
        GetHomeQuickListsUseCase(shortcutRepository, recurringRuleRepository, loanRepository)
    }

    private val bankLogos: BankLogoRepositoryImpl by lazy {
        BankLogoRepositoryImpl { appContext.assets.open(BankLogoRepositoryImpl.ASSET_PATH) }
    }

    val getHomeBanks: GetHomeBanksUseCase by lazy { GetHomeBanksUseCase(bankLogos) }

    val getRecentTransactions: GetRecentTransactionsUseCase by lazy {
        GetRecentTransactionsUseCase(transactionRepository, ledgerAccounts, loanRepository, bankLogos, TransactionExtraFields::extras)
    }

    val getCategoryDonut: GetCategoryDonutUseCase by lazy {
        GetCategoryDonutUseCase(transactionRepository, ledgerAccounts, ledgerRepository, LedgerDocumentMapper::fromTransaction)
    }

    // فهرست تراکنش‌ها (مرحلهٔ ۵ج، فقط-خواندنی).
    val transactionListRepository: TransactionListRepository by lazy { TransactionListRepositoryImpl(database.transactionDao()) }
    val getTransactionList: GetTransactionListUseCase by lazy {
        GetTransactionListUseCase(transactionListRepository, transactionRepository, ledgerAccounts, bankLogos)
    }

    // ثبت سند ساده (مرحلهٔ ۵د، آزمایشی و فقط پیش‌نمایش debug): فقط پایگاه دادهٔ Native؛ kv_store/WebView دست‌نخورده.
    // فاز C (C-1): سند تازه در ابتدای آرایه (مثل `[L, ...se]`)، ویرایش و حذف سند ساده؛ هر تغییر چندسطری در یک تراکنش Room.
    private val transactionWriter: TransactionWriteRepositoryImpl by lazy {
        TransactionWriteRepositoryImpl(linkedTransactionDao, transactionRunner, linkedTransactionLegDao, database.accountDao())
    }

    // فاز C (C-2): پیوست تصویر سند در پوشهٔ خود Native (پوشهٔ WebView فقط خوانده می‌شود) و میانبر «ذخیره به عنوان میانبر».
    val transactionAttachments: TransactionAttachmentRepository by lazy {
        TransactionAttachmentRepositoryImpl(java.io.File(appContext.filesDir, "native_attachments"), java.io.File(appContext.filesDir, "hesabno_attachments"))
    }
    private val shortcutWriter: ShortcutWriteRepository by lazy { ShortcutWriteRepositoryImpl(linkedShortcutDao) }
    val transactionWriteRepository: TransactionWriteRepository get() = transactionWriter
    private val timeOfDay: () -> String = {
        val now = java.util.Calendar.getInstance()
        String.format(
            java.util.Locale.ROOT, "%02d:%02d:%02d",
            now.get(java.util.Calendar.HOUR_OF_DAY), now.get(java.util.Calendar.MINUTE), now.get(java.util.Calendar.SECOND),
        )
    }
    val addTransaction: AddTransactionUseCase by lazy {
        AddTransactionUseCase(
            transactionListRepository,
            ledgerAccounts,
            transactionWriteRepository,
            clock = System::currentTimeMillis,
            timeOfDay = timeOfDay,
            attachments = transactionAttachments,
            shortcuts = shortcutWriter,
        )
    }
    val editTransaction: EditTransactionUseCase by lazy {
        EditTransactionUseCase(
            transactionWriter, ledgerAccounts, TransactionExtraFields::references, TransactionLegMapper::records, transactionAttachments, timeOfDay,
        )
    }

    // فاز C (C-2): «اصلاحی / برگشت وجه» (قالب سند اصلاحی، رسید برگشت وجه 132/133) فقط در پایگاه دادهٔ Native.
    val correctionDocument: CorrectionDocumentUseCase by lazy {
        CorrectionDocumentUseCase(
            transactionWriter, transactionListRepository, ledgerAccounts, transactionWriter, TransactionExtraFields::references,
            TransactionLegMapper::records, System::currentTimeMillis, timeOfDay, transactionAttachments,
        )
    }
    // فاز C (C-1b): جزئیات کارت بازشدهٔ فهرست تراکنش‌ها.
    val getTransactionCard: GetTransactionCardUseCase by lazy {
        GetTransactionCardUseCase(
            transactionWriter,
            TransactionExtraFields::references,
            { json -> LedgerDocumentMapper.legsFromJson(json).map { TransactionCardLeg(it.account, it.amount) } },
            { shortName -> bankLogos.logo(shortName) },
        )
    }

    // حد بالای تاریخ سند فرم ثبت (۵ه-۳ب، فقط-خواندنی): امروز یا پایان سال مالی فعال.
    val getTransactionDateLimit: GetTransactionDateLimitUseCase by lazy {
        GetTransactionDateLimitUseCase(fiscalYearRepository, storedValueRepository)
    }

    // انتخابگر درختی حساب فرم ثبت (۵ه-۱، فقط-خواندنی).
    val getPickerAccounts: GetPickerAccountsUseCase by lazy {
        GetPickerAccountsUseCase(
            ledgerAccounts, bankLogos, AccountExtraFields::isExplicitRoot, AccountExtraFields::description, AccountExtraFields::bankName,
        )
    }

    // صفحهٔ «بیشتر» (۵g، فقط-خواندنی): پروفایل و `hesabno:last_backup_date`.
    val getSimpleReport: GetSimpleReportUseCase by lazy {
        GetSimpleReportUseCase(transactionRepository, ledgerAccounts, storedValueRepository, LedgerDocumentMapper::fromTransaction, ledgerRepository)
    }

    // بند ۹ (فقط-خواندنی): «ریز سرفصل»، حالت «ساده/پیشرفته» و گزارش‌های پیشرفته؛ خواندن محدود اسناد، بدون هیچ نوشتن.
    val reportsAdvancedRepository: ReportsAdvancedRepository by lazy {
        ReportsAdvancedRepositoryImpl(transactionRepository, ledgerRepository, storedValueRepository)
    }
    val getReportDrillDown: GetReportDrillDownUseCase by lazy { GetReportDrillDownUseCase(reportsAdvancedRepository, ledgerAccounts) }
    val getReportsMode: GetReportsModeUseCase by lazy { GetReportsModeUseCase(reportsAdvancedRepository) }

    /** بند 9-3: «خلاصه گزارش مالی» فقط-خواندنی (هزینه با کارمزد، تصمیم ۶). */
    val getFinancialSummary: GetFinancialSummaryUseCase by lazy { GetFinancialSummaryUseCase(reportsAdvancedRepository, ledgerAccounts) }

    /** بند 9-4: «گزارش هزینه و درآمد» فقط-خواندنی (هزینه با کارمزد، تصمیم ۶؛ فیلدهای بانک از `extraJson`). */
    val getExpenseIncomeReport: GetExpenseIncomeReportUseCase by lazy {
        GetExpenseIncomeReportUseCase(reportsAdvancedRepository, ledgerAccounts, bankLogos, AccountExtraFields::text)
    }

    /** بند 9-5: «گزارش مانده و دارایی‌ها» و «صورتحساب و گردش» فقط-خواندنی (دفترکل قفل‌شده؛ وام‌ها و اقساط برای بدهی‌ها/سرمایه). */
    val getBalancesReport: GetBalancesReportUseCase by lazy {
        GetBalancesReportUseCase(reportsAdvancedRepository, ledgerAccounts, loanRepository, installmentRepository, bankLogos, AccountExtraFields::text)
    }

    /** بند 9-6: «اعضای خانواده و پروژه‌ها» فقط-خواندنی (لایهٔ 109؛ مبالغ با قاعدهٔ همهٔ گزارش‌ها، تصمیم ۴). «ترازنامه آزمایشی» همان [getBalancesReport]. */
    val getFamilyProjectReport: GetFamilyProjectReportUseCase by lazy {
        GetFamilyProjectReportUseCase(reportsAdvancedRepository, ledgerAccounts, projectFamilyPageRepository)
    }

    /** لوگوهای رسمی بانک (نشان حساب ردیف‌های «ریز سرفصل»، 139؛ بند ۹-۲). */
    val bankLogoRepository: BankLogoRepository get() = bankLogos

    val getMorePage: GetMorePageUseCase by lazy { GetMorePageUseCase(userProfileRepository, storedValueRepository) }

    // صفحهٔ «مدیریت چک‌ها» (۵i، فقط-خواندنی): اسناد دارای چک، پرداخت‌های جایگزین، ارز و لوگوی بانک.
    val chequePageRepository: ChequePageRepository by lazy { ChequePageRepositoryImpl(database.transactionDao()) }
    val getChequePage: GetChequePageUseCase by lazy { GetChequePageUseCase(chequePageRepository, bankLogos) }

    // فاز C (C-4): کنش‌های نوشتن «مدیریت چک‌ها» و دکمه‌های چک کارت تراکنش؛ فقط پایگاه پیش‌نمایش Native.
    val editCheques: EditChequesUseCase by lazy {
        EditChequesUseCase(
            ChequeWriteRepositoryImpl(linkedTransactionDao, transactionRunner),
            ledgerAccounts,
            clock = System::currentTimeMillis,
            timeOfDay = timeOfDay,
            attachments = transactionAttachments,
        )
    }
    // فاز C (C-5): دکمه‌های نوشتن صفحهٔ وام‌ها (پرداخت/لغو پرداخت قسط، دریافت وجه قرعه، حذف با قفل 194)؛ فقط پایگاه پیش‌نمایش Native.
    val editLoans: com.maymoney.app.domain.usecase.loans.EditLoansUseCase by lazy {
        com.maymoney.app.domain.usecase.loans.EditLoansUseCase(
            com.maymoney.app.data.repository.LoanWriteRepositoryImpl(linkedLoanDao, linkedInstallmentDao, linkedTransactionDao, transactionRunner),
            fiscalEnd = { getTransactionDateLimit.fiscalEnd(com.maymoney.app.ui.datepicker.PersianToday.current()) },
            clock = System::currentTimeMillis,
        )
    }
    val loanPageRepository: LoanPageRepository by lazy { LoanPageRepositoryImpl(linkedLoanDao, linkedInstallmentDao) }
    val getLoanPage: GetLoanPageUseCase by lazy { GetLoanPageUseCase(loanPageRepository) }
    val budgetPageRepository: BudgetPageRepository by lazy { BudgetPageRepositoryImpl(linkedBudgetDao, transactionRepository) }
    val getBudgetPage: GetBudgetPageUseCase by lazy { GetBudgetPageUseCase(budgetPageRepository, ledgerAccounts, ledgerRepository) }

    // فاز C (C-6): دکمه‌های نوشتن «بودجه‌بندی هوشمند» (افزودن/ویرایش/حذف، مدل ۵۰-۳۰-۲۰)؛ فقط پایگاه پیش‌نمایش Native.
    val budgetWriteRepository: com.maymoney.app.domain.repository.BudgetWriteRepository by lazy {
        com.maymoney.app.data.repository.BudgetWriteRepositoryImpl(linkedBudgetDao, transactionRunner)
    }
    val editBudget: com.maymoney.app.domain.usecase.budgets.EditBudgetUseCase by lazy {
        com.maymoney.app.domain.usecase.budgets.EditBudgetUseCase(budgetWriteRepository, System::currentTimeMillis)
    }

    /** فاز C (C-3): نوشتن سرفصل‌ها (صفحهٔ «سرفصل حساب‌ها» و انتخابگر)؛ فقط پایگاه پیش‌نمایش Native. */
    val accountWriteRepository: com.maymoney.app.domain.repository.AccountWriteRepository by lazy {
        com.maymoney.app.data.repository.AccountWriteRepositoryImpl(database.accountWriteDao(), transactionRunner, linker = accountLinker)
    }
    val editAccounts: com.maymoney.app.domain.usecase.accounts.EditAccountsUseCase by lazy {
        com.maymoney.app.domain.usecase.accounts.EditAccountsUseCase(accountWriteRepository, System::currentTimeMillis)
    }

    /** ۵l: صفحهٔ فقط-خواندنی «پیامبانک هوشمند» (فقط دادهٔ `bank_sms`؛ بدون خواندن پیامک گوشی). */
    val bankSmsPageRepository: BankSmsPageRepository by lazy { BankSmsPageRepositoryImpl(database.bankSmsDao(), accountRepository) }
    val getBankSmsPage: GetBankSmsPageUseCase by lazy { GetBankSmsPageUseCase(bankSmsPageRepository) }

    /** فاز C (C-4b): نوشتن‌های «پیامبانک هوشمند» (صندوق `bank_sms` و الگوهای سفارشی در `stored_values`؛ فقط پایگاه پیش‌نمایش). */
    val smsPatternRepository: com.maymoney.app.domain.repository.SmsPatternRepository by lazy {
        com.maymoney.app.data.repository.SmsPatternRepositoryImpl(storedValueRepository)
    }
    val editBankSms: com.maymoney.app.domain.usecase.payambank.EditBankSmsUseCase by lazy {
        com.maymoney.app.domain.usecase.payambank.EditBankSmsUseCase(bankSmsRepository, smsPatternRepository)
    }

    /** بند ۳: صفحهٔ فقط-خواندنی «دوره‌ای و میانبرهای سریع» (قواعد دوره‌ای و میانبرها؛ لوگوی بانک). */
    val recurringPageRepository: RecurringPageRepository by lazy {
        RecurringPageRepositoryImpl(linkedRecurringRuleDao, linkedShortcutDao)
    }
    val getRecurringPage: GetRecurringPageUseCase by lazy { GetRecurringPageUseCase(recurringPageRepository, bankLogos) }
    // فاز C (C-7): فرم «تعریف/ویرایش تراکنش دوره‌ای»، توقف/فعال‌سازی، حذف و «ثبت نوبت جاری» (سند در `transactions`)؛ فقط پایگاه
    // پیش‌نمایش Native.
    val editRecurring: com.maymoney.app.domain.usecase.recurring.EditRecurringUseCase by lazy {
        com.maymoney.app.domain.usecase.recurring.EditRecurringUseCase(
            com.maymoney.app.data.repository.RecurringWriteRepositoryImpl(linkedRecurringRuleDao, linkedTransactionDao, transactionRunner),
            transactionListRepository,
            accounts = { getPickerAccounts().map { it.account } },
            clock = System::currentTimeMillis,
            timeOfDay = timeOfDay,
            fiscalEnd = { getTransactionDateLimit.fiscalEnd(com.maymoney.app.ui.datepicker.PersianToday.current()) },
        )
    }
    // فاز C (C-7): نوشتن‌های «مدیریت میانبرها» (فرم، کلید، جابه‌جایی، حذف)؛ فقط جدول `shortcuts` پایگاه پیش‌نمایش Native.
    val editShortcuts: com.maymoney.app.domain.usecase.recurring.EditShortcutsUseCase by lazy {
        com.maymoney.app.domain.usecase.recurring.EditShortcutsUseCase(
            ShortcutWriteRepositoryImpl(linkedShortcutDao, transactionRunner),
            clock = System::currentTimeMillis,
        )
    }

    /** بند ۴: صفحهٔ فقط-خواندنی «مدیریت پروژه و خانواده» (فهرست‌ها، فراداده و نام‌های به‌کاررفته در اسناد). */
    val projectFamilyPageRepository: ProjectFamilyPageRepository by lazy {
        ProjectFamilyPageRepositoryImpl(database.catalogItemDao(), database.catalogMetaDao(), database.projectFamilyDao())
    }
    val getProjectFamilyPage: GetProjectFamilyPageUseCase by lazy { GetProjectFamilyPageUseCase(projectFamilyPageRepository) }

    /** فاز C، C-7b: نوشتن پروژه‌ها/اعضای خانواده فقط در `catalog_items`/`catalog_meta` پایگاه پیش‌نمایش (هر جایگزینی در یک تراکنش). */
    val projectFamilyWriteRepository: com.maymoney.app.domain.repository.ProjectFamilyWriteRepository by lazy {
        com.maymoney.app.data.repository.ProjectFamilyWriteRepositoryImpl(
            database.catalogItemDao(), database.catalogMetaDao(), database.projectFamilyDao(), transactionRunner,
        )
    }
    val editProjectFamily: com.maymoney.app.domain.usecase.projects.EditProjectFamilyUseCase by lazy {
        com.maymoney.app.domain.usecase.projects.EditProjectFamilyUseCase(projectFamilyWriteRepository)
    }

    // بند ۵: «تنظیمات پایه» و «مدیریت دسترسی‌ها» (فقط-خواندنی؛ وضعیت مجوزها فقط با checkSelfPermission، بی‌درخواست).
    val settingsPageRepository: SettingsPageRepository by lazy { SettingsPageRepositoryImpl(database.storedValueDao()) }
    val devicePermissionRepository: DevicePermissionRepository by lazy { DevicePermissionRepositoryImpl(appContext) }
    val getSettingsPage: GetSettingsPageUseCase by lazy { GetSettingsPageUseCase(settingsPageRepository) }

    /**
     * گام ۷ (۲۰۲۶-۱۲-۳۰): «پیامک گوشی» در «پیامبانک» (صندوق گوشی، دریافت زنده، اعلان پیامک تازه)؛ همان صندوق `bank_sms` و
     * «مرکز اعلان‌ها». شناسهٔ تازهٔ پیامک مثل `result` در 005c، شناسهٔ اعلان سیستمی تصادفی.
     */
    val deviceSmsRepository: com.maymoney.app.domain.repository.DeviceSmsRepository by lazy {
        com.maymoney.app.data.repository.DeviceSmsRepositoryImpl(appContext)
    }
    val deviceSms: com.maymoney.app.domain.usecase.payambank.DeviceSmsUseCase by lazy {
        com.maymoney.app.domain.usecase.payambank.DeviceSmsUseCase(
            inbox = bankSmsRepository,
            patterns = smsPatternRepository,
            device = deviceSmsRepository,
            settings = settingsPageRepository,
            permissionsWrite = permissionsWriteRepository,
            center = notificationCenter,
            newSmsId = { editBankSms.newId() },
            newNoticeId = { java.util.UUID.randomUUID().toString() },
        )
    }

    /**
     * دریافت پیامک بانکی با برنامهٔ بسته (B175–B180، ۲۰۲۶-۱۲-۳۰؛ رفتار تازهٔ تأییدشدهٔ مالک): همان صندوق `bank_sms`، الگوهای سفارشی و
     * «مرکز اعلان‌ها»؛ حساب به خاطر سپرده، شماره‌فرستنده‌ها و پیامک‌های نامفهوم در `device_preferences` (بیرون از پشتیبان).
     */
    val smsCaptureRepository: com.maymoney.app.domain.repository.SmsCaptureRepository by lazy {
        com.maymoney.app.data.repository.SmsCaptureRepositoryImpl(devicePreferences)
    }
    /**
     * B233: «گزارش دریافت پیامک» و خلاصهٔ «اعلان اول» گیرنده — فایل‌های کوچک `noBackupFilesDir` (بیرون از Room، Auto Backup، پشتیبان JSON
     * و گوگل درایو). گیرندهٔ پیامک همین‌ها را بی ساختن این ظرف هم می‌سازد (`SmsCaptureGate`).
     */
    val smsReceiveLog: com.maymoney.app.domain.repository.SmsReceiveLogRepository by lazy {
        com.maymoney.app.data.repository.SmsReceiveLogRepositoryImpl(
            java.io.File(appContext.noBackupFilesDir, com.maymoney.app.data.repository.SmsReceiveLogRepositoryImpl.FILE_NAME),
        )
    }
    val smsQuickProfile: com.maymoney.app.domain.repository.SmsQuickProfileRepository by lazy {
        com.maymoney.app.data.repository.SmsQuickProfileRepositoryImpl(appContext.noBackupFilesDir)
    }
    val smsCapture: com.maymoney.app.domain.usecase.payambank.SmsCaptureUseCase by lazy {
        com.maymoney.app.domain.usecase.payambank.SmsCaptureUseCase(
            inbox = bankSmsRepository,
            patterns = smsPatternRepository,
            page = bankSmsPageRepository,
            settings = settingsPageRepository,
            center = notificationCenter,
            store = smsCaptureRepository,
            newSmsId = { editBankSms.newId() },
            newNoticeId = { java.util.UUID.randomUUID().toString() },
            // N31: «آخرین پیامک پیدا‌شده» هر بانک و فرستندهٔ متن چسبانده (بی READ_SMS خالی).
            deviceInbox = { deviceSmsRepository.inbox(com.maymoney.app.domain.usecase.payambank.BankSmsIngestRules.DEVICE_LIMIT) { true } },
        )
    }

    /** فاز C (C-8): نوشتن پنجره‌های «تنظیمات پایه» فقط در `stored_values` پایگاه پیش‌نمایش. */
    val settingsWriteRepository: com.maymoney.app.domain.repository.SettingsWriteRepository by lazy {
        com.maymoney.app.data.repository.SettingsWriteRepositoryImpl(database.storedValueDao())
    }

    val editSettings: com.maymoney.app.domain.usecase.settings.EditSettingsUseCase by lazy {
        com.maymoney.app.domain.usecase.settings.EditSettingsUseCase(settingsPageRepository, settingsWriteRepository)
    }
    /** فاز C (C-8b): «تنظیمات صفحه اول»، منوی «…» ویجت‌ها و دکمهٔ تم خانه؛ فقط `stored_values` پایگاه پیش‌نمایش. */
    val homeDisplayWriteRepository: com.maymoney.app.domain.repository.HomeDisplayWriteRepository by lazy {
        com.maymoney.app.data.repository.HomeDisplayWriteRepositoryImpl(database.storedValueDao())
    }

    val editHomeDisplay: com.maymoney.app.domain.usecase.home.EditHomeDisplayUseCase by lazy {
        com.maymoney.app.domain.usecase.home.EditHomeDisplayUseCase(homeDisplayWriteRepository)
    }
    /** فاز C (C-8b3): ترجیح‌های به‌یادماندهٔ «گزارش‌ها» (حالت، بازهٔ تاریخ، وضعیت گزارش ساده)؛ فقط `stored_values` پایگاه پیش‌نمایش. */
    val reportsPreferencesWriteRepository: com.maymoney.app.domain.repository.ReportsPreferencesWriteRepository by lazy {
        com.maymoney.app.data.repository.ReportsPreferencesWriteRepositoryImpl(database.storedValueDao())
    }

    val editReportsPreferences: com.maymoney.app.domain.usecase.reports.EditReportsPreferencesUseCase by lazy {
        com.maymoney.app.domain.usecase.reports.EditReportsPreferencesUseCase(reportsPreferencesWriteRepository)
    }
    val getPermissionsPage: GetPermissionsPageUseCase by lazy { GetPermissionsPageUseCase(settingsPageRepository, devicePermissionRepository) }

    /** فاز C (C-8c): «مدیریت دسترسی‌ها» و مجوز «ذخیره اعلان‌ها»؛ فقط `stored_values` پایگاه پیش‌نمایش. */
    val permissionsWriteRepository: com.maymoney.app.domain.repository.PermissionsWriteRepository by lazy {
        com.maymoney.app.data.repository.PermissionsWriteRepositoryImpl(database.storedValueDao())
    }

    val editPermissions: com.maymoney.app.domain.usecase.settings.EditPermissionsUseCase by lazy {
        com.maymoney.app.domain.usecase.settings.EditPermissionsUseCase(settingsPageRepository, devicePermissionRepository, permissionsWriteRepository)
    }

    // بند ۶: «سال مالی و دوره‌ها» (فقط-خواندنی؛ پیش‌نمایش بستن سال با مانده‌های SQL؛ دورهٔ پیش‌فرض هرگز ذخیره نمی‌شود).
    val fiscalYearPageRepository: FiscalYearPageRepository by lazy {
        FiscalYearPageRepositoryImpl(linkedFiscalYearDao, database.storedValueDao(), database.transactionDao())
    }
    val getFiscalYearPage: GetFiscalYearPageUseCase by lazy {
        GetFiscalYearPageUseCase(
            fiscalYearPageRepository, ledgerAccounts, ledgerRepository, AccountExtraFields::isExplicitRoot, logos = bankLogos,
        )
    }

    // فاز C (C-9 بخش ۱): «ثبت دوره مالی» فقط در fiscal_years و hesabno:active_fiscal_year_id (stored_values) پایگاه پیش‌نمایش؛ بخش ۲:
    // بستن/بازگشایی سال مالی (سرفصل‌های hesabno:accounts_v5 و transactions/transaction_legs همان پایگاه، یک تراکنش).
    val fiscalYearWriteRepository: com.maymoney.app.domain.repository.FiscalYearWriteRepository by lazy {
        com.maymoney.app.data.repository.FiscalYearWriteRepositoryImpl(
            linkedFiscalYearDao, database.storedValueDao(), transactionRunner, closeDao = database.fiscalCloseDao(), linker = accountLinker,
        )
    }
    val editFiscalYears: com.maymoney.app.domain.usecase.fiscal.EditFiscalYearsUseCase by lazy {
        com.maymoney.app.domain.usecase.fiscal.EditFiscalYearsUseCase(fiscalYearWriteRepository)
    }

    // بند ۷: «پشتیبان‌گیری و بازیابی» و «فایل‌های خروجی» (فقط-خواندنی؛ وضعیت درایو فقط getString روی hesabno_cloud_prefs؛
    // هیچ نوشتن در kv_store/Room/فایل، هیچ hesabno:currency).
    val backupPageRepository: BackupPageRepository by lazy { BackupPageRepositoryImpl(database.storedValueDao(), database.dataHealthDao()) }
    val cloudDriveStatusRepository: CloudDriveStatusRepository by lazy {
        CloudDriveStatusRepositoryImpl { key -> devicePreferences.get(key) }
    }

    /**
     * فاز D (D-1): تنظیم‌های همین دستگاه در Room (`device_preferences`، شِمای ۴) به‌جای SharedPreferences. نخستین دسترسی، مقدارهای
     * فایل‌های SharedPreferences پیشین ([DevicePreferenceKey.LEGACY_FILES]) را یک‌بار منتقل می‌کند (فقط کلیدهای ناموجود در Room) و
     * سپس آن فایل‌ها را پاک می‌کند؛ شکست نوشتن Room ⇒ فایل دست‌نخورده می‌ماند و اجرای بعد دوباره تلاش می‌کند.
     */
    val devicePreferences: DevicePreferenceRepository by lazy {
        DevicePreferenceRepositoryImpl(database.devicePreferenceDao()).also(::importLegacyDevicePreferences)
    }

    private fun importLegacyDevicePreferences(target: DevicePreferenceRepositoryImpl) {
        for (name in DevicePreferenceKey.LEGACY_FILES) {
            runCatching {
                val prefs = appContext.getSharedPreferences(name, Context.MODE_PRIVATE)
                val values = prefs.all
                if (values.isEmpty()) return@runCatching
                target.importMissing(values)
                prefs.edit().clear().commit()
            }.onFailure { android.util.Log.e("MayMoneyDevicePrefs", "device preference import from $name failed; retried next launch", it) }
        }
    }
    val getBackupPage: GetBackupPageUseCase by lazy { GetBackupPageUseCase(backupPageRepository, cloudDriveStatusRepository, bankLogos) }

    // ۲۰۲۶-۱۲-۳۰: «مرکز اعلان‌ها و یادآوری‌ها» (`hesabno:notification-center:v1` در stored_values، 000b) و یادآورهای زمان‌بندی‌شده
    // (روزانه، سررسید چک/قسط، چهار روز بی ورود؛ برگردان `MainActivity` + 218). فقط خواندن داده؛ صندوق اعلان‌ها تنها نوشتن است.
    val notificationCenterRepository: com.maymoney.app.domain.repository.NotificationCenterRepository by lazy {
        com.maymoney.app.data.repository.NotificationCenterRepositoryImpl(database.storedValueDao())
    }
    val notificationCenter: com.maymoney.app.domain.usecase.notifications.NotificationCenterUseCase by lazy {
        com.maymoney.app.domain.usecase.notifications.NotificationCenterUseCase(notificationCenterRepository)
    }
    val reminders: com.maymoney.app.domain.usecase.reminders.RemindersUseCase by lazy {
        com.maymoney.app.domain.usecase.reminders.RemindersUseCase(
            com.maymoney.app.data.repository.ReminderSourceRepositoryImpl(transactionRepository, installmentRepository, loanRepository, storedValueRepository),
            notificationCenter,
        )
    }

    // فاز C (C-9b): خروجی‌های اکسل/PDF گزارش‌ها و «ذخیره»/حذف/«حذف همه»ی بایگانی، فقط hesabno:exported_files در stored_values
    // پایگاه پیش‌نمایش (هرگز kv_store، هرگز hesabno:currency).
    val exportedFilesWriteRepository: com.maymoney.app.domain.repository.ExportedFilesWriteRepository by lazy {
        com.maymoney.app.data.repository.ExportedFilesWriteRepositoryImpl(database.storedValueDao())
    }
    val editExportedFiles: com.maymoney.app.domain.usecase.exports.EditExportedFilesUseCase by lazy {
        com.maymoney.app.domain.usecase.exports.EditExportedFilesUseCase(exportedFilesWriteRepository)
    }

    /**
     * برش پشتیبان‌گیری (نسخهٔ نصبی، تصمیم مالک ۲۰۲۶-۱۲-۲۹ ساعت ۱۵:۴۸): JSON/اکسل، بازیابی جایگزینی/ادغام، ریست، نقطهٔ بازگشت 205 و
     * «تعمیر ایمن» روی همین پایگاه (پیش‌نمایش debug: `maymoney_native.db`؛ نسخهٔ نصبی: `maymoney.db`). هر بازنویسی کامل در یک تراکنش با
     * بازخوانی و تطبیق؛ هرگز `kv_store`، هرگز `hesabno:currency`؛ بی تغییر شِما.
     */
    val backupWriteRepository: com.maymoney.app.domain.repository.BackupWriteRepository by lazy {
        com.maymoney.app.data.backup.BackupWriteRepositoryFactory.create(database, transactionRunner, exportedFilesWriteRepository) { resetDefaults }
    }

    /**
     * پشتیبان خودکار روزانه (قابلیت تازهٔ مالک ۲۰۲۶-۱۲-۳۱، B199): همان JSON دستی در حافظهٔ خصوصی برنامه (`filesDir/auto-backups` برنامهٔ
     * نصبی، `filesDir/auto-backups-preview` پیش‌نمایش debug تا دو پایگاه هرگز پشتیبان هم را نبینند)؛ حالت در `device_preferences`.
     */
    val autoBackup: com.maymoney.app.domain.usecase.backup.AutoBackupUseCase by lazy {
        val dir = if (databaseName == AppDatabase.APP_DATABASE_NAME) {
            com.maymoney.app.domain.usecase.backup.AutoBackupRules.DIRECTORY
        } else {
            com.maymoney.app.domain.usecase.backup.AutoBackupRules.DIRECTORY + "-preview"
        }
        com.maymoney.app.domain.usecase.backup.AutoBackupUseCase(
            backupWriteRepository,
            com.maymoney.app.data.repository.AutoBackupFileRepositoryImpl(java.io.File(appContext.filesDir, dir)),
            devicePreferences,
            com.maymoney.app.data.repository.OnboardingRepositoryImpl(database.storedValueDao(), database.userProfileDao()),
        )
    }

    /**
     * N20 (تأیید مالک ۲۰۲۶-۱۲-۳۱): «ورود با گوگل» نسخهٔ نصبی (`src/nativeApp`)؛ میزبان آن را **پیش از** نخستین دسترسی به [cloudSync] می‌گذارد.
     * پیش‌نمایش debug و آزمون‌ها: null (بخش همگام‌سازی «فقط در نسخهٔ نصبی» را می‌گوید).
     */
    @Volatile
    var cloudGateway: com.maymoney.app.domain.repository.GoogleAccountGateway? = null

    /**
     * N20: همگام‌سازی پشتیبان با پوشهٔ پنهان برنامه در گوگل درایو (Drive REST v3 مستقیم با `HttpURLConnection`)؛ همان JSON دستی، ۱۰ نسخهٔ
     * آخر، رمزگذاری اختیاری با قالب 203؛ حالت فقط در `device_preferences`.
     */
    val cloudSync: com.maymoney.app.domain.usecase.cloud.CloudSyncUseCase by lazy {
        com.maymoney.app.domain.usecase.cloud.CloudSyncUseCase(
            backupWriteRepository,
            com.maymoney.app.data.cloud.DriveAppDataClient(com.maymoney.app.data.cloud.UrlConnectionTransport()),
            cloudGateway,
            devicePreferences,
            com.maymoney.app.data.backup.CloudBackupCipherImpl(),
            com.maymoney.app.data.repository.OnboardingRepositoryImpl(database.storedValueDao(), database.userProfileDao()),
        )
    }

    /**
     * N20: هر تغییر دادهٔ کاربر در Room (همهٔ جدول‌ها جز `device_preferences` که حالت همگام‌سازی خودش آن‌جاست — وگرنه هر همگام‌سازی تغییر
     * تازه می‌ساخت) ⇒ [onChange] روی رشتهٔ پس‌زمینهٔ Room. فقط نسخهٔ نصبی آن را ثبت می‌کند.
     */
    fun observeUserData(onChange: () -> Unit) {
        database.invalidationTracker.addObserver(
            object : androidx.room.InvalidationTracker.Observer(USER_DATA_TABLES) {
                override fun onInvalidated(tables: Set<String>) = onChange()
            },
        )
    }

    /** مقدارهای ریست (`native/reset-defaults.json`، ساختهٔ `tools/js/native-backup-write-fixtures.cjs` از کد واقعی 108 و پیش‌فرض‌های React). */
    private val resetDefaults: Map<String, String> by lazy {
        val text = AppContainer::class.java.getResourceAsStream("/native/reset-defaults.json")!!.bufferedReader(Charsets.UTF_8).use { it.readText() }
        com.maymoney.app.data.mapper.json.LegacyJson.parseToJsonElement(text).let { it as kotlinx.serialization.json.JsonObject }
            .mapValues { (it.value as kotlinx.serialization.json.JsonPrimitive).content }
    }

    // بند ۸: «ویرایش پروفایل» (فقط-خواندنی؛ فقط user_profile و hesabno:theme؛ ذخیره در فاز A وصل نیست، هیچ hesabno:currency).
    val profilePageRepository: ProfilePageRepository by lazy {
        ProfilePageRepositoryImpl(database.userProfileDao(), database.storedValueDao())
    }
    val getProfilePage: GetProfilePageUseCase by lazy { GetProfilePageUseCase(profilePageRepository) }

    /** فاز C (C-8c): «ذخیره و تأیید» پروفایل و تاریخ عضویت یک‌باره؛ فقط جدول `user_profile` پایگاه پیش‌نمایش. */
    val profileWriteRepository: com.maymoney.app.domain.repository.ProfileWriteRepository by lazy {
        com.maymoney.app.data.repository.ProfileWriteRepositoryImpl(database.userProfileDao())
    }

    val editProfile: com.maymoney.app.domain.usecase.profile.EditProfileUseCase by lazy {
        com.maymoney.app.domain.usecase.profile.EditProfileUseCase(profileWriteRepository)
    }

    /** اجرای اول (تصمیم مالک ۲۰۲۶-۱۲-۲۹ ساعت ۱۵:۴۸؛ 217 WebView): تور معرفی و فرم شروع کار روی همین پایگاه. */
    val editOnboarding: com.maymoney.app.domain.usecase.onboarding.EditOnboardingUseCase by lazy {
        com.maymoney.app.domain.usecase.onboarding.EditOnboardingUseCase(
            com.maymoney.app.data.repository.OnboardingRepositoryImpl(database.storedValueDao(), database.userProfileDao()),
        )
    }

    /** B212: «قفل خودکار» (فقط `device_preferences` همین دستگاه). */
    val autoLock: com.maymoney.app.domain.usecase.lock.AutoLockUseCase by lazy {
        com.maymoney.app.domain.usecase.lock.AutoLockUseCase(devicePreferences)
    }

    /** قفل شروع (تصمیم مالک ۲۰۲۶-۱۲-۲۹ ساعت ۱۵:۴۸؛ `hnLockOpen` در 067 WebView) روی همین پایگاه. */
    val launchLock: com.maymoney.app.domain.usecase.lock.LaunchLockUseCase by lazy {
        com.maymoney.app.domain.usecase.lock.LaunchLockUseCase(com.maymoney.app.data.repository.LaunchLockRepositoryImpl(database.storedValueDao()))
    }

    // مهاجرت یک‌باره (مرحلهٔ ۳، وصل‌شده در ۵الف): منبع WebView فقط-خواندنی؛ فقط با دکمهٔ پیش‌نمایش debug اجرا می‌شود.
    val legacyDataMigrator: LegacyDataMigrator by lazy {
        LegacyDataMigratorFactory.create(appContext, database, transactionRunner)
    }

    /**
     * نسخهٔ نصبی مالک (variant `nativeApp`، تصمیم مالک ۲۰۲۶-۱۲-۲۹ ساعت ۱۳:۵۵): دادهٔ اجرای اول WebView (۱۹۸ سرفصل پیش‌فرض،
     * پیش‌فرض ویجت‌ها؛ بی دورهٔ مالی و بی ارز) فقط یک بار و فقط روی پایگاه خالی. فقط برای پایگاه دائمی
     * [AppDatabase.APP_DATABASE_NAME]؛ پیش‌نمایش debug هرگز آن را اجرا نمی‌کند.
     */
    suspend fun seedInstalledAppFirstRun(seedJson: String): Boolean {
        check(databaseName == AppDatabase.APP_DATABASE_NAME) { "the first-run seed is only for the installed app database" }
        return com.maymoney.app.data.migration.NativeFirstRunSeeder.forRoom(database, transactionRunner).seedIfEmpty(seedJson)
    }

    companion object {
        /** N20: جدول‌های دادهٔ کاربر (همه جز `device_preferences`). */
        val USER_DATA_TABLES: Array<String> = arrayOf(
            "accounts", "transactions", "transaction_legs", "cheques", "loans", "installments", "budgets", "fiscal_years", "shortcuts",
            "catalog_items", "catalog_meta", "recurring_rules", "bank_sms", "user_profile", "stored_values",
        )

        /**
         * نسخهٔ نصبی مالک (variant `nativeApp`، تصمیم مالک ۲۰۲۶-۱۲-۲۹ ساعت ۱۳:۴۰): همان ظرف با پایگاه دادهٔ دائمی
         * [AppDatabase.APP_DATABASE_NAME] به‌جای پایگاه پیش‌نمایش [AppDatabase.DATABASE_NAME].
         */
        fun forInstalledApp(context: Context): AppContainer = AppContainer(context, AppDatabase.APP_DATABASE_NAME)
    }
}

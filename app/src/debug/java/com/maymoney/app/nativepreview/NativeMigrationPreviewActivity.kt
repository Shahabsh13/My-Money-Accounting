package com.maymoney.app.nativepreview

import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import com.maymoney.app.ui.navigation.RouteNav
import com.maymoney.app.ui.navigation.RouteNavigator
import com.maymoney.app.ui.navigation.rememberRouteMemory
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.maymoney.app.di.AppContainer
import com.maymoney.app.domain.JalaliCalendar
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import com.maymoney.app.ui.feature.splash.StartupSplash
import com.maymoney.app.ui.motion.Motion
import com.maymoney.app.ui.motion.rememberHaptics
import com.maymoney.app.ui.feature.accounts.AccountActions
import com.maymoney.app.ui.feature.accounts.AccountFormOverlay
import com.maymoney.app.ui.feature.accounts.AccountsScreen
import com.maymoney.app.ui.feature.accounts.AccountsViewModel
import com.maymoney.app.ui.feature.more.MoreScreen
import com.maymoney.app.ui.feature.more.MoreViewModel
import com.maymoney.app.ui.feature.cheques.ChequeDialogActions
import com.maymoney.app.ui.feature.cheques.ChequeOverlays
import com.maymoney.app.ui.feature.cheques.ChequesScreen
import com.maymoney.app.ui.feature.cheques.ChequesViewModel
import com.maymoney.app.ui.feature.budgets.BudgetActions
import com.maymoney.app.ui.feature.budgets.BudgetsScreen
import com.maymoney.app.ui.feature.budgets.BudgetsViewModel
import com.maymoney.app.ui.feature.payambank.PayambankScreen
import com.maymoney.app.ui.feature.payambank.PayambankViewModel
import com.maymoney.app.ui.feature.projects.ProjectFamilyScreen
import com.maymoney.app.ui.feature.projects.ProjectFamilyUiState
import com.maymoney.app.ui.feature.projects.ProjectFamilyViewModel
import com.maymoney.app.ui.feature.backup.BackupViewModel
import com.maymoney.app.ui.feature.exported.ExportedFilesScreen
import com.maymoney.app.ui.feature.exported.ExportedFilesViewModel
import com.maymoney.app.ui.feature.fiscal.FiscalOverlay
import com.maymoney.app.ui.feature.fiscal.FiscalDialogActions
import com.maymoney.app.ui.feature.fiscal.FiscalYearsScreen
import com.maymoney.app.ui.feature.fiscal.FiscalYearsViewModel
import com.maymoney.app.ui.feature.profile.ProfileClipboard
import com.maymoney.app.ui.feature.profile.ProfileViewModel
import com.maymoney.app.ui.feature.permissions.PermissionsViewModel
import com.maymoney.app.ui.feature.settings.NotificationsDialogActions
import com.maymoney.app.ui.feature.settings.NumberFormatDialogActions
import com.maymoney.app.ui.feature.settings.SecurityDialogActions
import com.maymoney.app.ui.feature.settings.SettingsAction
import com.maymoney.app.ui.feature.settings.SettingsScreen
import com.maymoney.app.ui.feature.settings.SettingsUiState
import com.maymoney.app.ui.feature.settings.SettingsViewModel
import com.maymoney.app.ui.feature.recurring.RecurringAction
import com.maymoney.app.ui.feature.recurring.RecurringDialogActions
import com.maymoney.app.ui.feature.recurring.RecurringScreen
import com.maymoney.app.ui.feature.recurring.RecurringUiState
import com.maymoney.app.ui.feature.recurring.RecurringTab
import com.maymoney.app.ui.feature.recurring.RecurringViewModel
import com.maymoney.app.ui.feature.loans.LoanDialogActions
import com.maymoney.app.ui.feature.loans.LoanUnwiredAction
import com.maymoney.app.ui.feature.loans.LoansScreen
import com.maymoney.app.ui.feature.loans.LoansViewModel
import com.maymoney.app.domain.model.ReportsMode
import com.maymoney.app.ui.feature.reports.BalancesScreen
import com.maymoney.app.ui.feature.reports.BalancesViewModel
import com.maymoney.app.ui.feature.reports.ExpenseIncomeScreen
import com.maymoney.app.ui.feature.reports.FamilyProjectScreen
import com.maymoney.app.ui.feature.reports.FamilyProjectViewModel
import com.maymoney.app.ui.feature.reports.StatementScreen
import com.maymoney.app.ui.feature.reports.TrialBalanceActions
import com.maymoney.app.ui.feature.reports.TrialBalanceScreen
import com.maymoney.app.ui.feature.reports.TrialBalanceViewModel
import com.maymoney.app.ui.feature.reports.StatementViewModel
import com.maymoney.app.ui.feature.reports.ExpenseIncomeViewModel
import com.maymoney.app.ui.feature.reports.FinancialSummaryScreen
import com.maymoney.app.ui.feature.reports.FinancialSummaryViewModel
import com.maymoney.app.ui.feature.reports.ReportsScreen
import com.maymoney.app.ui.feature.reports.ReportsViewModel
import com.maymoney.app.ui.feature.addtransaction.AddTransactionScreen
import com.maymoney.app.ui.feature.addtransaction.AddTransactionViewModel
import com.maymoney.app.ui.feature.addtransaction.AttachmentImageReader
import com.maymoney.app.ui.feature.addtransaction.DocumentFormActions
import com.maymoney.app.ui.feature.addtransaction.LinkedDocumentNoticeDialog
import com.maymoney.app.domain.model.LinkedDocumentNotice
import com.maymoney.app.ui.feature.home.HomeAction
import com.maymoney.app.ui.feature.home.HomeScreen
import com.maymoney.app.ui.feature.home.HomeViewModel
import com.maymoney.app.ui.feature.home.HomeToast
import com.maymoney.app.ui.feature.home.HomeToastUi
import com.maymoney.app.ui.feature.homewidgets.HomeWidgetsActions
import com.maymoney.app.ui.feature.homewidgets.HomeWidgetsDialog
import com.maymoney.app.ui.feature.homewidgets.HomeWidgetsOrigin
import com.maymoney.app.ui.feature.homewidgets.HomeWidgetsViewModel
import com.maymoney.app.ui.feature.nativemigration.NativeMigrationScreen
import com.maymoney.app.ui.feature.nativemigration.NativeMigrationViewModel
import com.maymoney.app.ui.feature.transactions.TransactionCardActions
import com.maymoney.app.ui.feature.transactions.TransactionFilterActions
import com.maymoney.app.ui.feature.transactions.TransactionToast
import com.maymoney.app.ui.feature.transactions.TransactionToastUi
import com.maymoney.app.ui.feature.transactions.TransactionsScreen
import com.maymoney.app.ui.feature.transactions.TransactionsViewModel
import com.maymoney.app.ui.datepicker.JalaliDatePickerSheet
import com.maymoney.app.ui.datepicker.PersianToday
import com.maymoney.app.ui.theme.MayMoneyTheme
import com.maymoney.app.ui.feature.onboarding.OnboardingViewModel
import com.maymoney.app.ui.feature.lock.LaunchLockViewModel

/**
 * Debug-only Compose host for validating the Native UI foundation.
 * The production launcher remains MainActivity (WebView) until feature parity is proven.
 *
 * Owner build (decision 2026-12-29 13:40): the separate `nativeApp` build type reuses this host through its subclass
 * `NativeAppActivity` ([installedAppEntry] = true): it opens straight on the Native home, writes to the permanent database
 * of `AppContainer.forInstalledApp`, and never reaches the debug menu (WebView data migration / clear Native data).
 */
open class NativeMigrationPreviewActivity : ComponentActivity() {
    /**
     * نسخهٔ نصبی مالک (variant `nativeApp`): فقط `NativeAppActivity` آن را true می‌کند. در debug همیشه false است و پیش‌نمایش
     * دقیقاً مثل قبل رفتار می‌کند (منوی آزمایشی، پایگاه پیش‌نمایش `maymoney_native.db`).
     */
    protected open val installedAppEntry: Boolean get() = false

    /**
     * نسخهٔ نصبی مالک: دادهٔ اجرای اول WebView (شیء JSON «کلید ← رشتهٔ خام») که یک بار روی پایگاه دائمی خالی نوشته می‌شود
     * (تصمیم مالک ۲۰۲۶-۱۲-۲۹ ساعت ۱۳:۵۵). پیش‌نمایش debug: null (هیچ نوشتن).
     */
    protected open fun firstRunSeedJson(): String? = null

    /** فاز C (C-8c): بازگشت به برنامه (مثلاً از پنجره/تنظیمات مجوز) وضعیت «مدیریت دسترسی‌ها» را دوباره می‌خواند (`onResume` ⇒ `__hesabnoRefreshPermissionsState`). */
    private var onResumeRefresh: (() -> Unit)? = null

    override fun onResume() {
        super.onResume()
        // B216: باز کردنی که به onStop نرسید (پنجرهٔ شفاف/شکست) فراموش می‌شود.
        ExternalFlow.clear()
        onResumeRefresh?.invoke()
    }

    /**
     * B212: برگشت از پس‌زمینه با زمان سپری‌شده (میلی‌ثانیه) ⇒ «قفل خودکار» قفل ViewModel. فقط نسخهٔ نصبی. B216: دومی true یعنی
     * رفتن به پس‌زمینه از صفحهٔ سیستمی‌ای بود که خود برنامه باز کرد ([ExternalFlow]).
     */
    private var onForegroundAfter: ((Long, Boolean) -> Unit)? = null
    private var backgroundSince: Long? = null
    private var backgroundByApp: Boolean = false

    override fun onStop() {
        super.onStop()
        backgroundByApp = ExternalFlow.take()
        backgroundSince = if (isChangingConfigurations) null else android.os.SystemClock.elapsedRealtime()
    }

    override fun onStart() {
        super.onStart()
        val since = backgroundSince ?: return
        backgroundSince = null
        onForegroundAfter?.invoke(android.os.SystemClock.elapsedRealtime() - since, backgroundByApp)
        backgroundByApp = false
    }

    // B216: هر صفحه‌ای که برنامه باز می‌کند (startActivity، لانچرهای Activity Result، IntentSender ورود گوگل/نصب‌کننده) از این‌جا می‌گذرد.
    @Suppress("DEPRECATION")
    @Deprecated("Activity Result API")
    override fun startActivityForResult(intent: android.content.Intent, requestCode: Int, options: Bundle?) {
        ExternalFlow.mark()
        super.startActivityForResult(intent, requestCode, options)
    }

    @Suppress("DEPRECATION")
    @Deprecated("Activity Result API")
    override fun startIntentSenderForResult(
        intent: android.content.IntentSender, requestCode: Int, fillInIntent: android.content.Intent?, flagsMask: Int, flagsValues: Int,
        extraFlags: Int, options: Bundle?,
    ) {
        ExternalFlow.mark()
        super.startIntentSenderForResult(intent, requestCode, fillInIntent, flagsMask, flagsValues, extraFlags, options)
    }

    /** لمس اعلان سیستمی یادآور (نسخهٔ نصبی) وقتی برنامه باز است (`SINGLE_TOP`) یا از نو باز می‌شود (`onCreate`). */
    private var onNotificationIntent: ((android.content.Intent?) -> Unit)? = null

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        onNotificationIntent?.invoke(intent)
    }

    /** شناسهٔ سیستمی و مقصد اعلان از extras ([NotificationExtras])؛ Intent عادی launcher ⇒ null. */
    private fun readNotificationIntent(intent: android.content.Intent?): Pair<String?, String?>? {
        val target = intent?.getStringExtra(NotificationExtras.TARGET) ?: return null
        val id = intent.getStringExtra(NotificationExtras.ID)
        // یک بار مصرف: بازسازی Activity یا بازگشت دوباره همان Intent را دوباره نمی‌خواند.
        intent.removeExtra(NotificationExtras.TARGET)
        intent.removeExtra(NotificationExtras.ID)
        // B178: کنش «ثبت» اعلان پیامک (برخلاف لمس خود اعلان) اعلان را خودکار نمی‌بندد؛ شناسهٔ سیستمی = hash شناسهٔ ردیف صندوق.
        if (!id.isNullOrEmpty()) {
            runCatching { (getSystemService(NOTIFICATION_SERVICE) as? android.app.NotificationManager)?.cancel(id.hashCode() and 0x7FFFFFFF) }
        }
        return id to target
    }

    /** نسخهٔ نصبی: ظرف ساخته شد (یادآورهای زمان‌بندی‌شده همان نمونه را به کار می‌برند). پیش‌نمایش debug: هیچ. */
    protected open fun onContainerReady(container: AppContainer) {}

    /**
     * N20 (تأیید مالک ۲۰۲۶-۱۲-۳۱): «ورود با گوگل» (Credential Manager + `drive.appdata`) فقط در نسخهٔ نصبی (`src/nativeApp`)؛ پیش‌نمایش debug:
     * null (پنل همگام‌سازی «فقط در نسخهٔ نصبی» را می‌گوید و گام بازیابی اجرای اول همان دکمهٔ درایو پیشین را دارد).
     */
    protected open fun googleAccountGateway(): com.maymoney.app.domain.repository.GoogleAccountGateway? = null

    /** N24: حرکت تغییر تم (تصویر پنجره + دایرهٔ باز شونده). */
    private val themeReveal by lazy { ThemeReveal(this) }

    /** N30: به‌روزرسان درون برنامه (فقط نسخهٔ نصبی؛ پیش‌نمایش debug ⇒ null و هیچ کارتی). */
    protected open fun updateGateway(): com.maymoney.app.domain.repository.UpdateGateway? = null

    /**
     * گام ۷ (پیامک گوشی): نتیجه‌های بیرون از صفحهٔ «پیامبانک» (پس از دادن مجوز پیامک، پیامک رسیدهٔ زنده در نسخهٔ نصبی) که
     * [DeviceSmsEffects] به صفحه و خانه می‌دهد.
     */
    protected val deviceSmsResults = kotlinx.coroutines.flow.MutableSharedFlow<com.maymoney.app.domain.model.SmsFetch>(extraBufferCapacity = 16)

    /**
     * اعلان سیستمی پیامک‌های بانکی تازه (ردیف «مرکز اعلان‌ها» با همان [com.maymoney.app.domain.model.SmsNotice.nativeId] ثبت شده).
     * پیش‌نمایش debug هیچ اعلان سیستمی نمی‌فرستد (مثل یادآورها)؛ نسخهٔ نصبی می‌فرستد.
     */
    protected open fun postSmsNotices(notices: List<com.maymoney.app.domain.model.SmsNotice>) {}

    /** «پیامک‌ها» در «مدیریت دسترسی‌ها» یا گام دسترسی‌های اجرای اول تازه مجاز شد ⇒ صندوق گوشی بی‌صدا (کد ۱۰۰۳ ⇒ `deliverSmsBatchToWeb`). */
    private fun importDeviceSmsAfterGrant(container: AppContainer) {
        lifecycleScope.launch {
            runCatching { container.deviceSms.importAfterGrant() }.getOrNull()?.let { deviceSmsResults.emit(it) }
        }
    }

    /**
     * نسخهٔ نصبی: دادهٔ اجرای اول را هم‌زمان (main منتظر می‌ماند؛ نوشتن روی IO) پیش از هر ViewModel می‌نویسد. شکست ثبت و
     * بلعیده نمی‌شود بی‌صدا: در Logcat ثبت می‌شود و چون نشانگری نوشته نشده، اجرای بعد دوباره تلاش می‌کند (تراکنش یک‌جا برمی‌گردد).
     */
    private fun seedFirstRunBeforeUi(container: AppContainer) {
        val seed = firstRunSeedJson() ?: return
        runCatching { kotlinx.coroutines.runBlocking(kotlinx.coroutines.Dispatchers.IO) { container.seedInstalledAppFirstRun(seed) } }
            .onFailure { android.util.Log.e(FIRST_RUN_LOG_TAG, "first-run seed failed; it is retried on the next launch", it) }
    }

    /**
     * B160 (گزارش گوشی مالک ۲۰۲۶-۱۲-۳۰؛ targetSdk 35 روی اندروید ۱۵ لبه‌به‌لبه را اجباری می‌کند): مثل ریشهٔ `MainActivity` WebView
     * (`setOnApplyWindowInsetsListener` با `systemBars | displayCutout | ime` و زمینهٔ #0C1F1D) محتوای Compose درون ناحیهٔ امن
     * می‌نشیند: سربرگ‌ها زیر نوار وضعیت نمی‌روند و دکمه‌ها/جمع‌های پایین و برگه‌ها زیر نوار ناوبری/اشاره‌ای نمی‌روند. پیش‌تر فقط
     * بعضی صفحه‌ها `WindowInsets.statusBars` را جدا می‌گرفتند و پایین هیچ‌جا. insetها این‌جا مصرف می‌شوند (CONSUMED)، پس آن
     * paddingهای درون‌صفحه صفر می‌شوند و دوبار حساب نمی‌شوند؛ همهٔ صفحه‌ها، برگه‌ها، پنجره‌ها و لایه‌های تمام‌صفحه (همه درون همین
     * ComposeView؛ هیچ Dialog/Popup جدایی نیست) یک‌جا درست می‌شوند. صفحه‌کلید (ime) هم مثل `adjustResize` WebView.
     */
    private fun applySystemBarInsetsLikeWebView() {
        SystemBarInsets.install(findViewById(android.R.id.content))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // N25 (B204): کار سنگین ViewModelها (خواندن همهٔ اسناد، گزارش‌ها، نمایهٔ فهرست) روی یک خط پس‌زمینه، نه رشتهٔ اصلی؛ پیش از ساختن
        // هر ViewModel. آزمون‌های JVM آن را نصب نمی‌کنند و همان رفتار هم‌زمان پیشین را دارند.
        com.maymoney.app.ui.state.BackgroundWork.install()
        // مرحلهٔ ۵الف/۵ب: فقط این پیش‌نمایش debug ظرف وابستگی را می‌سازد (یک نمونه)؛ MainActivity (WebView) دست‌نخورده است.
        // نسخهٔ نصبی مالک: پایگاه دادهٔ دائمی جدا (`AppContainer.forInstalledApp`)؛ پیش‌نمایش debug همان پایگاه پیش‌نمایش.
        val container = if (installedAppEntry) AppContainer.forInstalledApp(applicationContext) else AppContainer(applicationContext)
        // نسخهٔ نصبی: دادهٔ اجرای اول **پیش از** ساختن هر ViewModel (هم‌زمان، روی IO). ساخته شدن ViewModelها خودش می‌نویسد
        // (مثلاً `ReportsViewModel.open()` ⇒ `hesabno:reports_dateFilter`) و seed قبلی در LaunchedEffect پس از آن‌ها اجرا می‌شد و
        // پایگاه را «دارای داده» می‌دید (اشکال نصب ۲۰۲۶-۱۲-۲۹ ساعت ۱۵:۴۳). همهٔ صفحه‌ها پس از این از پایگاه seedشده می‌خوانند.
        if (installedAppEntry) seedFirstRunBeforeUi(container)
        // N20: پیش از هر ViewModel (همگام‌سازی گوگل در نخستین دسترسی ساخته می‌شود).
        container.cloudGateway = googleAccountGateway()
        val factory = viewModelFactory {
            initializer { NativeMigrationViewModel(container.legacyDataMigrator) }
            initializer {
                HomeViewModel(
                    getHomeSummary = container.getHomeSummary,
                    storedValues = container.storedValueRepository,
                    userProfiles = container.userProfileRepository,
                    today = PersianToday::current,
                    getHomeCards = container.getHomeCards,
                    getTodayTransactions = container.getTodayTransactions,
                    getCategoryBars = container.getCategoryBars,
                    getCategoryDonut = container.getCategoryDonut,
                    getQuickLists = container.getHomeQuickLists,
                    getHomeBanks = container.getHomeBanks,
                    getRecentTransactions = container.getRecentTransactions,
                    localToday = PersianToday::currentLocal,
                    // فاز C (C-8b): منوی «…» ویجت‌ها (حذف) و دکمهٔ تم؛ فقط `stored_values` پایگاه پیش‌نمایش.
                    editDisplay = container.editHomeDisplay,
                    // فاز C (C-8b2): چشم مشترک با فهرست تراکنش‌ها (فقط حافظه).
                    visibility = container.amountsVisibility,
                    // ۲۰۲۶-۱۲-۳۰: پنجرهٔ «موجودی نقد و بانک» و صورتحساب تمام‌صفحه با قاعدهٔ «گزارش صورتحساب».
                    report = container.getBalancesReport,
                    // 4b: پنجرهٔ «هزینه‌ها و درآمدها» (`D9`).
                    breakdown = container.getHomeBreakdown,
                    // «PDF / اشتراک» صورتحساب تمام‌صفحه: رکورد در hesabno:exported_files (همان C-9b).
                    exports = container.editExportedFiles,
                    // گام ۷: مقصد `sms:<id>` فقط با پیامک موجود (000b `navigate && read`).
                    smsTargetOpenable = container.deviceSms::notificationOpenable,
                    // سربرگ: صندوق «مرکز اعلان‌ها و یادآوری‌ها» (`hesabno:notification-center:v1`، 000b).
                    notifications = container.notificationCenter,
                )
            }
            // فاز C (C-8b): پنجرهٔ «تنظیمات صفحه اول» (`jk`) از «تنظیمات پایه» و منوی «…» خانه.
            initializer { HomeWidgetsViewModel(edit = container.editHomeDisplay, storedValues = container.storedValueRepository) }
            // مرحلهٔ ۵د: ثبت سند ساده (آزمایشی؛ فقط پایگاه دادهٔ Native، هرگز kv_store/WebView).
            initializer {
                AddTransactionViewModel(
                    addTransaction = container.addTransaction,
                    storedValues = container.storedValueRepository,
                    localToday = PersianToday::currentLocal,
                    pickerAccounts = container.getPickerAccounts,
                    dateLimit = container.getTransactionDateLimit,
                    // فاز C (C-1): ویرایش و حذف سند ساده؛ فقط پایگاه دادهٔ Native.
                    editTransaction = container.editTransaction,
                    // فاز C (C-2): سند اصلاحی/برگشت وجه و فهرست پروژه/عضو «گزینه‌ها و امکانات بیشتر».
                    correctionDocument = container.correctionDocument,
                    projectFamily = container.projectFamilyPageRepository,
                    // فاز C (C-3): سنجاق و «افزودن …» انتخابگر حساب؛ فقط پایگاه پیش‌نمایش Native.
                    editAccounts = container.editAccounts,
                )
            }
            // مرحلهٔ ۵f: «سرفصل حساب‌ها» (فقط-خواندنی؛ فقط پایگاه دادهٔ Native).
            initializer {
                AccountsViewModel(
                    pickerAccounts = container.getPickerAccounts,
                    storedValues = container.storedValueRepository,
                    // فاز C (C-3): سنجاق، ویرایش، فعال/غیرفعال، حذف و «افزودن …»؛ فقط پایگاه پیش‌نمایش Native.
                    editAccounts = container.editAccounts,
                    bankLogos = container.bankLogoRepository,
                )
            }
            // مرحلهٔ ۵g: «بیشتر و امکانات» (فقط-خواندنی؛ فقط پایگاه دادهٔ Native). نسخه مثل `getAppVersionName()`.
            initializer {
                MoreViewModel(
                    getMorePage = container.getMorePage,
                    storedValues = container.storedValueRepository,
                    appVersion = { runCatching { packageManager.getPackageInfo(packageName, 0).versionName }.getOrNull() },
                )
            }
            // مرحلهٔ ۵h: «گزارش‌ها»؛ فاز C (C-8b3): حالت، بازهٔ تاریخ و وضعیت گزارش ساده مثل WebView در `stored_values` پیش‌نمایش.
            initializer {
                ReportsViewModel(
                    getSimpleReport = container.getSimpleReport,
                    storedValues = container.storedValueRepository,
                    today = PersianToday::current,
                    localToday = PersianToday::currentLocal,
                    // بند ۹-۲: «ریز سرفصل»، حالت از `hesabno:reportsMode` و لوگوی بانک.
                    getDrillDown = container.getReportDrillDown,
                    getMode = container.getReportsMode,
                    bankLogos = container.bankLogoRepository,
                    editPreferences = container.editReportsPreferences,
                )
            }
            // بند ۹-۳: «خلاصه گزارش مالی» (فقط-خواندنی؛ انتخاب حساب، بازه و نما فقط در حافظه).
            initializer {
                FinancialSummaryViewModel(
                    getSummary = container.getFinancialSummary,
                    storedValues = container.storedValueRepository,
                    today = PersianToday::current,
                    localToday = PersianToday::currentLocal,
                )
            }
            // بند ۹-۴: «گزارش هزینه و درآمد» (فقط-خواندنی؛ زبانه، ماه، طرف، تفکیک و بانک/صندوق فقط در حافظه).
            initializer {
                ExpenseIncomeViewModel(
                    getReport = container.getExpenseIncomeReport,
                    storedValues = container.storedValueRepository,
                    today = PersianToday::current,
                    localToday = PersianToday::currentLocal,
                    bankLogos = container.bankLogoRepository,
                )
            }
            // بند ۹-۵: «گزارش مانده و دارایی‌ها» و «گزارش صورتحساب» (فقط-خواندنی؛ بازه، انتخاب، جست‌وجو و فیلترها فقط در حافظه).
            initializer {
                BalancesViewModel(
                    getReport = container.getBalancesReport,
                    storedValues = container.storedValueRepository,
                    today = PersianToday::current,
                    localToday = PersianToday::currentLocal,
                    // فاز C (C-9b): خروجی اکسل/PDF فقط در hesabno:exported_files پایگاه پیش‌نمایش (+ فایل در Downloads).
                    edit = container.editExportedFiles,
                )
            }
            initializer {
                StatementViewModel(
                    getReport = container.getBalancesReport,
                    storedValues = container.storedValueRepository,
                    today = PersianToday::current,
                    // فاز C (C-9b بخش ۲): خروجی اکسل/PDF صورتحساب فقط در hesabno:exported_files پایگاه پیش‌نمایش (+ فایل و کلیپ‌بورد).
                    edit = container.editExportedFiles,
                    // B158: برگهٔ انتخاب = انتخابگر مشترک `Mr` (لوگوی بانک‌ها، ریشهٔ صریح).
                    pickerAccounts = { container.getPickerAccounts() },
                )
            }
            // بند ۹-۶: «اعضای خانواده و پروژه‌ها» و «ترازنامه آزمایشی» (فقط-خواندنی؛ زبانه، بازه، ستون‌ها و فیلترها فقط در حافظه).
            initializer {
                FamilyProjectViewModel(
                    getReport = container.getFamilyProjectReport,
                    storedValues = container.storedValueRepository,
                    localToday = PersianToday::currentLocal,
                )
            }
            initializer {
                TrialBalanceViewModel(
                    getReport = container.getBalancesReport,
                    storedValues = container.storedValueRepository,
                    today = PersianToday::current,
                    localToday = PersianToday::currentLocal,                    // فاز C (C-9b): خروجی اکسل/PDF فقط در hesabno:exported_files پایگاه پیش‌نمایش (+ فایل در Downloads).
                    edit = container.editExportedFiles,
                )
            }
            // مرحلهٔ ۵i: «مدیریت چک‌ها»؛ فاز C (C-4): کنش‌های وضعیت چک (وصول/پاس با تاریخ 142، برگشت 144، قفل 143؛ فقط پایگاه Native).
            initializer {
                ChequesViewModel(
                    getChequePage = container.getChequePage,
                    storedValues = container.storedValueRepository,
                    editCheques = container.editCheques,
                    pickerAccounts = { container.getPickerAccounts() },
                    today = { PersianToday.current().toStorageString() },
                )
            }
            // مرحلهٔ ۵j: «وام‌ها و تسهیلات»؛ فاز C (C-5): پرداخت/لغو پرداخت قسط، دریافت وجه قرعه، حذف و قفل 194 (فقط پایگاه Native).
            initializer {
                LoansViewModel(
                    getLoanPage = container.getLoanPage,
                    storedValues = container.storedValueRepository,
                    editLoans = container.editLoans,
                    pickerAccounts = { container.getPickerAccounts() },
                    today = { PersianToday.current().toStorageString() },
                )
            }
            // مرحلهٔ ۵k: «بودجه‌بندی هوشمند»؛ فاز C (C-6): افزودن/ویرایش/حذف، مدل ۵۰-۳۰-۲۰ (فقط پایگاه دادهٔ Native).
            initializer {
                BudgetsViewModel(
                    getBudgetPage = container.getBudgetPage,
                    storedValues = container.storedValueRepository,
                    today = { PersianToday.current().toStorageString() },
                    editBudget = container.editBudget,
                    pickerAccounts = { container.getPickerAccounts() },
                )
            }
            // مرحلهٔ ۵l: «پیامبانک هوشمند» (فقط-خواندنی؛ فیلتر/جست‌وجو فقط در حافظه؛ بدون خواندن پیامک گوشی).
            initializer {
                PayambankViewModel(
                    getBankSmsPage = container.getBankSmsPage,
                    storedValues = container.storedValueRepository,
                    today = { PersianToday.current().toStorageString() },
                    // فاز C (C-4b): نوشتن‌های صندوق و الگوها فقط در پایگاه پیش‌نمایش Native.
                    editBankSms = container.editBankSms,
                    logos = container.bankLogoRepository,
                    // گام ۷: «دریافت از گوشی»، پنجرهٔ مجوز و اعلان پیامک تازه.
                    deviceSms = container.deviceSms,
                    // B177/B178: فرم پیش‌پر اعلان پیامک و به خاطر سپردن حساب بانک.
                    capture = container.smsCapture,
                    // N29: ماندهٔ کوچک حساب‌ها در برگهٔ «کدوم حساب؟».
                    balances = { container.getAccountBalances().associate { (it.accountId?.text ?: "") to it.balance } },
                )
            }
            // N30: کارت «نسخهٔ X آماده است» (فقط نسخهٔ نصبی).
            initializer { com.maymoney.app.ui.feature.update.UpdateViewModel(updateGateway(), container.notificationCenter, container.storedValueRepository) }
            // B179: «آموزش پیامک بانک» (نمونهٔ پیامک نامفهوم / شمارهٔ فرستنده).
            initializer { com.maymoney.app.ui.feature.permissions.SmsSampleViewModel(container.smsCapture, container.storedValueRepository) }
            // بند ۳: «دوره‌ای و میانبرهای سریع»؛ فاز C (C-7): قاعده‌ها (فرم، توقف، حذف، «ثبت نوبت جاری») و میانبرها (فرم، کلید،
            // جابه‌جایی، حذف) فقط در پایگاه پیش‌نمایش Native.
            initializer {
                RecurringViewModel(
                    getRecurringPage = container.getRecurringPage,
                    storedValues = container.storedValueRepository,
                    editRecurring = container.editRecurring,
                    editShortcuts = container.editShortcuts,
                    pickerAccounts = { container.getPickerAccounts() },
                    today = { PersianToday.current().toStorageString() },
                )
            }
            // بند ۴: «مدیریت پروژه و خانواده» (زبانه فقط در حافظه)؛ C-7b: افزودن/ویرایش/حذف فقط در catalog_items/catalog_meta.
            initializer {
                ProjectFamilyViewModel(
                    getPage = container.getProjectFamilyPage,
                    storedValues = container.storedValueRepository,
                    edit = container.editProjectFamily,
                )
            }
            // بند ۵: «تنظیمات پایه» و «مدیریت دسترسی‌ها»؛ C-8: پنجره‌های قفل، اعلان‌ها و جداسازی ارقام فقط در stored_values.
            initializer {
                SettingsViewModel(
                    getSettingsPage = container.getSettingsPage,
                    storedValues = container.storedValueRepository,
                    edit = container.editSettings,
                    // فاز C (C-8c): مجوز اعلان «ذخیره اعلان‌ها».
                    permissions = container.editPermissions,
                    // B212: «قفل خودکار» در پنجرهٔ قفل.
                    autoLock = container.autoLock,
                )
            }
            // قفل شروع (تصمیم مالک ۲۰۲۶-۱۲-۲۹ ساعت ۱۵:۴۸؛ `hnLockOpen` در 067): PIN و اثر انگشت هنگام باز شدن برنامه.
            initializer { LaunchLockViewModel(container.launchLock, container.storedValueRepository, container.autoLock) }
            // اجرای اول (تصمیم مالک ۲۰۲۶-۱۲-۲۹ ساعت ۱۵:۴۸؛ 217): تور معرفی و فرم شروع کار؛ گام دسترسی‌ها با همان کنش‌های C-8c.
            initializer {
                OnboardingViewModel(
                    edit = container.editOnboarding,
                    storedValues = container.storedValueRepository,
                    today = { PersianToday.current().toStorageString() },
                    permissions = container.editPermissions,
                    // گام ۷: «پیامک بانکی» تازه مجاز ⇒ صندوق پیامک گوشی به پیامبانک.
                    onSmsGranted = { importDeviceSmsAfterGrant(container) },
                    // برش پشتیبان‌گیری: بازیابی JSON اجرای اول (B147 جایگزین شد).
                    restoreBackup = { text -> container.backupWriteRepository.onboardingRestore(text) },
                    // N20: «ورود با گوگل» و بازیابی پشتیبان ابری (جایگزینی = همان بازیابی اجرای اول؛ ادغام = بازیابی ادغام صفحهٔ پشتیبان‌گیری).
                    cloud = container.cloudSync,
                    mergeBackup = { text ->
                        container.backupWriteRepository.restore(
                            text,
                            com.maymoney.app.domain.model.BackupRestoreChoice(com.maymoney.app.domain.model.BackupRestoreMode.MERGE),
                            BackupViewModel.stampAt(System.currentTimeMillis()),
                        )
                    },
                    restoredProfile = {
                        container.profilePageRepository.profile()?.let { pr ->
                            val parts = pr.fullName.orEmpty().trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
                            Triple(
                                pr.firstName?.trim()?.takeIf { it.isNotEmpty() } ?: parts.firstOrNull().orEmpty(),
                                pr.lastName?.trim()?.takeIf { it.isNotEmpty() } ?: parts.drop(1).joinToString(" "),
                                pr.mobile?.trim().orEmpty(),
                            )
                        }
                    },
                )
            }
            initializer {
                PermissionsViewModel(
                    getPermissionsPage = container.getPermissionsPage,
                    storedValues = container.storedValueRepository,
                    // فاز C (C-8c): کلیدها، «بازنشانی پیش‌فرض» و «اعطای همه» فقط در stored_values.
                    edit = container.editPermissions,
                    // گام ۷: «پیامک‌ها» تازه مجاز ⇒ صندوق پیامک گوشی به پیامبانک (بی پیام، مثل `deliverSmsBatchToWeb`).
                    onSmsGranted = { importDeviceSmsAfterGrant(container) },
                    // B233: «گزارش دریافت پیامک» همین گوشی (فایل no_backup؛ پیش‌نمایش debug گیرنده ندارد ⇒ خالی).
                    smsLog = { container.smsReceiveLog.entries() },
                )
            }
            // بند ۶-۲: «سال مالی و دوره‌ها» (فقط-خواندنی؛ جزئیات/تراز/آرشیو و جست‌وجو فقط در حافظه؛ هیچ نوشتن).
            initializer {
                FiscalYearsViewModel(
                    getFiscalYearPage = { today -> container.getFiscalYearPage(today) },
                    storedValues = container.storedValueRepository,
                    today = { PersianToday.current().toStorageString() },
                    // فاز C (C-9 بخش ۱): «ثبت دوره مالی» فقط در fiscal_years و hesabno:active_fiscal_year_id پایگاه پیش‌نمایش.
                    edit = container.editFiscalYears,
                )
            }
            // بند ۷-۲: «پشتیبان‌گیری و بازیابی» و «فایل‌های خروجی» (فقط-خواندنی؛ «بررسی سلامت داده‌ها» فقط شمارش؛ هیچ نوشتن).
            initializer {
                BackupViewModel(
                    getPage = { container.getBackupPage() },
                    checkHealth = { container.getBackupPage.checkHealth() },
                    storedValues = container.storedValueRepository,
                    today = PersianToday::current,
                    // برش پشتیبان‌گیری (نسخهٔ نصبی): همهٔ نوشتن‌ها روی همین پایگاه (هرگز kv_store، هرگز hesabno:currency).
                    writes = container.backupWriteRepository,
                    // B199: پشتیبان خودکار روزانه (بخش پایان صفحه؛ اجرای زمان‌بندی‌شده فقط در نسخهٔ نصبی).
                    autoBackup = container.autoBackup,
                    // N20: پنل همگام‌سازی گوگل (بارگذاری خودکار پس‌زمینه فقط در نسخهٔ نصبی).
                    cloud = container.cloudSync,
                )
            }
            initializer {
                ExportedFilesViewModel(
                    getFiles = { container.getBackupPage.exportedFiles() },
                    getLogos = { files -> container.getBackupPage.summaryLogos(files) },
                    storedValues = container.storedValueRepository,
                    today = PersianToday::current,                    // فاز C (C-9b): «ذخیره» (SAF)، حذف یک قلم و «حذف همه» فقط در hesabno:exported_files پایگاه پیش‌نمایش.
                    edit = container.editExportedFiles,
                )
            }
            // بند ۸-۲: «ویرایش پروفایل» (ویرایش در حافظه؛ کپی کد در کلیپ‌بورد). فاز C (C-8c): «ذخیره و تأیید» فقط در user_profile.
            initializer {
                ProfileViewModel(
                    getProfilePage = { today -> container.getProfilePage(today) },
                    today = { PersianToday.current().toStorageString() },
                    copyToClipboard = { text -> ProfileClipboard.copy(applicationContext, text) },
                    edit = container.editProfile,
                )
            }
            // مرحلهٔ ۵ج: فهرست تراکنش‌ها؛ فاز C (C-1b): کارت بازشده، حذف با «برگرداندن» و لغو سند وابسته (فقط پایگاه دادهٔ Native).
            initializer {
                TransactionsViewModel(
                    getTransactionList = container.getTransactionList,
                    storedValues = container.storedValueRepository,
                    localToday = PersianToday::currentLocal,
                    getCard = container.getTransactionCard,
                    editTransaction = container.editTransaction,
                    // فاز C (C-2): پنجرهٔ «ویرایش مبلغ برگشت وجه» (132).
                    correctionDocument = container.correctionDocument,
                    // فاز C (C-8b2): همان چشم خانه (`hidden:x`).
                    visibility = container.amountsVisibility,
                )
            }
        }
        val provider = ViewModelProvider(this, factory)
        // فقط منوی پیش‌نمایش debug آن را می‌خواهد؛ نسخهٔ نصبی هرگز آن را نمی‌سازد (هیچ خواندن دادهٔ WebView).
        val migrationViewModel by lazy { provider[NativeMigrationViewModel::class.java] }
        val homeViewModel = provider[HomeViewModel::class.java]
        val transactionsViewModel = provider[TransactionsViewModel::class.java]
        val addViewModel = provider[AddTransactionViewModel::class.java]
        val accountsViewModel = provider[AccountsViewModel::class.java]
        val moreViewModel = provider[MoreViewModel::class.java]
        val reportsViewModel = provider[ReportsViewModel::class.java]
        val financialSummaryViewModel = provider[FinancialSummaryViewModel::class.java]
        val expenseIncomeViewModel = provider[ExpenseIncomeViewModel::class.java]
        val balancesViewModel = provider[BalancesViewModel::class.java]
        val statementViewModel = provider[StatementViewModel::class.java]
        val familyProjectViewModel = provider[FamilyProjectViewModel::class.java]
        val trialBalanceViewModel = provider[TrialBalanceViewModel::class.java]
        val chequesViewModel = provider[ChequesViewModel::class.java]
        val loansViewModel = provider[LoansViewModel::class.java]
        val budgetsViewModel = provider[BudgetsViewModel::class.java]
        val payambankViewModel = provider[PayambankViewModel::class.java]
        val recurringViewModel = provider[RecurringViewModel::class.java]
        val projectFamilyViewModel = provider[ProjectFamilyViewModel::class.java]
        val settingsViewModel = provider[SettingsViewModel::class.java]
        val homeWidgetsViewModel = provider[HomeWidgetsViewModel::class.java]
        val permissionsViewModel = provider[PermissionsViewModel::class.java]
        val smsSampleViewModel = provider[com.maymoney.app.ui.feature.permissions.SmsSampleViewModel::class.java]
        val updateViewModel = provider[com.maymoney.app.ui.feature.update.UpdateViewModel::class.java]
        val onboardingViewModel = provider[OnboardingViewModel::class.java]
        onResumeRefresh = {
            permissionsViewModel.refresh()
            onboardingViewModel.refreshPermissions()
            // اعلان تازهٔ یادآور (نسخهٔ نصبی) ⇒ نقطهٔ زنگ و فهرست پنجره.
            homeViewModel.reloadNotifications()
        }
        onNotificationIntent = { intent -> readNotificationIntent(intent)?.let { (id, target) -> homeViewModel.openSystemNotification(id, target) } }
        if (savedInstanceState == null) onNotificationIntent?.invoke(intent)
        onContainerReady(container)
        // نسخهٔ نصبی: پس از دادهٔ اجرای اول، تور معرفی/فرم شروع کار اگر `hesabno:first_run_profile_done` نباشد (همان کلید و قاعدهٔ
        // `startFirstRun` WebView). فقط در ساخت تازهٔ Activity (ViewModel پس از بازسازی وضعیت گام را نگه می‌دارد).
        if (installedAppEntry && savedInstanceState == null) onboardingViewModel.launch()
        // نسخهٔ نصبی: قفل شروع یک بار در عمر ViewModel (چرخش قفل نمی‌کند؛ شروع تازهٔ فرایند دوباره قفل می‌کند، مثل بارگذاری WebView).
        val launchLockViewModel = provider[LaunchLockViewModel::class.java]
        if (installedAppEntry) launchLockViewModel.launchOnce()
        // B212: «قفل خودکار» — زمان پس‌زمینه (ساعت یکنواخت) از onStop تا onStart؛ چرخش گوشی شمرده نمی‌شود.
        if (installedAppEntry) onForegroundAfter = launchLockViewModel::onForeground
        val fiscalYearsViewModel = provider[FiscalYearsViewModel::class.java]
        val backupViewModel = provider[BackupViewModel::class.java]
        val exportedFilesViewModel = provider[ExportedFilesViewModel::class.java]
        val profileViewModel = provider[ProfileViewModel::class.java]
        // D1 (UI-M2): لبه‌به‌لبه روی همهٔ نسخه‌ها و نوارهای سیستم شفاف؛ رنگشان را `SystemBarsRoute` از صفحهٔ فعال و تم می‌گذارد.
        SystemBarInsets.edgeToEdge(window)
        applySystemBarInsetsLikeWebView()
        setContent {
            // صفحهٔ فعال پیش‌نمایش: SCREEN_MENU، SCREEN_HOME یا SCREEN_TRANSACTIONS.
            // نسخهٔ نصبی مالک مستقیم با خانهٔ Native باز می‌شود (منوی آزمایشی ندارد).
            // B232: حافظهٔ هر صفحه (جای پیمایش) با کلید صفحه؛ B231/B232: نوع هر جابه‌جایی (جلو/برگشت/زبانه) در RouteNavigator.
            val routes = rememberRouteMemory()
            val navigator = remember {
                RouteNavigator(
                    if (installedAppEntry) SCREEN_HOME else SCREEN_MENU, TAB_BAR_SCREENS,
                    forget = { s -> routes.forget(routeKey(s, null)) },
                    // B231: ترک/ورود زبانهٔ «تراکنش‌ها» با زبانه‌های پایین ⇒ کارت باز بسته.
                    onResetTab = { s -> if (s == SCREEN_TRANSACTIONS) transactionsViewModel.collapse() },
                )
            }
            var screen by navigator
            // بند ۹-۳: گزارش پیشرفتهٔ باز در «گزارش‌ها» (`ReportsUiState.advancedReport`).
            val openAdvanced by reportsViewModel.state.collectAsState()
            val openTransactions = {
                transactionsViewModel.refresh()
                screen = SCREEN_TRANSACTIONS
            }
            val openHome = {
                homeViewModel.refresh()
                screen = SCREEN_HOME
            }
            // صفحه‌ای که Back از «سرفصل حساب‌ها» به آن برمی‌گردد («بیشتر» یا خانه).
            var accountsReturn by remember { mutableStateOf(SCREEN_HOME) }
            val openMore = {
                moreViewModel.refresh()
                screen = SCREEN_MORE
            }
            val openReports = {
                reportsViewModel.open()
                screen = SCREEN_REPORTS
            }
            // B231/B232: زبانه‌های پایین (و Back زبانه‌ها به خانه) مثل پیش زبانهٔ مقصد را تازه باز می‌کنند و ردیف باز را می‌بندند.
            val tabHome = { navigator.mark(RouteNav.TAB); openHome() }
            val tabTransactions = { navigator.mark(RouteNav.TAB); openTransactions() }
            val tabReports = { navigator.mark(RouteNav.TAB); openReports() }
            val tabMore = { navigator.mark(RouteNav.TAB); openMore() }
            // چک‌ها، وام‌ها و پیامبانک از خانه (کارت‌های ثابت/ویجت وام‌ها، ۲۰۲۶-۱۲-۳۰) Back را به خانه می‌برند، از «بیشتر» به «بیشتر».
            var pageReturn by remember { mutableStateOf(SCREEN_MORE) }
            val backFromPage = { if (pageReturn == SCREEN_HOME) openHome() else openMore() }
            val openCheques = {
                pageReturn = SCREEN_MORE
                chequesViewModel.refresh()
                screen = SCREEN_CHEQUES
            }
            val openLoans = {
                pageReturn = SCREEN_MORE
                loansViewModel.open()
                screen = SCREEN_LOANS
            }
            val openBudgets = {
                budgetsViewModel.refresh()
                screen = SCREEN_BUDGETS
            }
            val openPayambank = {
                pageReturn = SCREEN_MORE
                payambankViewModel.refresh()
                screen = SCREEN_PAYAMBANK
            }
            // صفحه‌ای که Back سیستم از «دوره‌ای و میانبرهای سریع» به آن برمی‌گردد («بیشتر» یا خانه).
            var recurringReturn by remember { mutableStateOf(SCREEN_MORE) }
            val openRecurring = { tab: RecurringTab, from: Int ->
                recurringViewModel.open(tab)
                recurringReturn = from
                screen = SCREEN_RECURRING
            }
            val openProjectFamily = {
                projectFamilyViewModel.open()
                screen = SCREEN_PROJECT_FAMILY
            }
            val openSettings = {
                settingsViewModel.refresh()
                screen = SCREEN_SETTINGS
            }
            val openPermissions = {
                permissionsViewModel.open()
                screen = SCREEN_PERMISSIONS
            }
            val openFiscalYears = {
                fiscalYearsViewModel.open()
                screen = SCREEN_FISCAL_YEARS
            }
            // بند ۷-۲: صفحه‌ای که Back از پنجرهٔ پشتیبان‌گیری / «فایل‌های خروجی» به آن برمی‌گردد (دو صفحه به هم پیوند دارند).
            var backupReturn by remember { mutableStateOf(SCREEN_MORE) }
            var exportedReturn by remember { mutableStateOf(SCREEN_MORE) }
            val openBackup = { from: Int ->
                backupViewModel.open()
                backupReturn = from
                screen = SCREEN_BACKUP
            }
            val openExported = { from: Int ->
                exportedFilesViewModel.open()
                exportedReturn = from
                screen = SCREEN_EXPORTED
            }
            // بند ۸-۲: صفحه‌ای که «‹» و Back از «ویرایش پروفایل» به آن برمی‌گردند (کارت پروفایل «بیشتر» یا آواتار سربرگ خانه).
            var profileReturn by remember { mutableStateOf(SCREEN_MORE) }
            val openProfile = { from: Int ->
                profileViewModel.open()
                profileReturn = from
                screen = SCREEN_PROFILE
            }
            val openAccounts = { from: Int ->
                accountsViewModel.open()
                accountsReturn = from
                screen = SCREEN_ACCOUNTS
            }
            // فاز C (C-1): صفحه‌ای که فرم ثبت/ویرایش پس از ذخیره، حذف، × یا Back به آن برمی‌گردد (فرم WebView لایه‌ای روی همان صفحه
            // است و پس از بستن، همان صفحه با دادهٔ تازه دیده می‌شود)، و پنجرهٔ قفل اسناد مرتبط 201 روی صفحهٔ فعلی.
            var addReturn by remember { mutableStateOf(SCREEN_HOME) }
            var notice by remember { mutableStateOf<LinkedDocumentNotice?>(null) }
            var noticeTheme by remember { mutableStateOf<String?>(null) }
            // فاز C (C-1b): پیام کوتاه سراسری (`.hn-toast`) پس از ثبت/ویرایش/حذف، روی هر صفحه‌ای که پس از آن دیده می‌شود.
            var toast by remember { mutableStateOf<TransactionToastUi?>(null) }
            LaunchedEffect(Unit) {
                addViewModel.state.collect { s -> s.toast?.let { toast = it; addViewModel.consumeToast() } }
            }
            LaunchedEffect(Unit) {
                transactionsViewModel.state.collect { s -> s.toast?.let { toast = it; transactionsViewModel.consumeToast() } }
            }
            // فاز C (C-4b): پیام‌های کوتاه «پیامبانک هوشمند».
            LaunchedEffect(Unit) {
                payambankViewModel.state.collect { s -> s.toast?.let { toast = it; payambankViewModel.consumeToast() } }
            }
            // فاز C (C-8): پیام‌های کوتاه پنجره‌های «تنظیمات پایه».
            LaunchedEffect(Unit) {
                settingsViewModel.state.collect { s -> s.toast?.let { toast = it; settingsViewModel.consumeToast() } }
            }
            // فاز C (C-6): پیام‌های کوتاه «بودجه‌بندی هوشمند».
            LaunchedEffect(Unit) {
                budgetsViewModel.state.collect { s -> s.toast?.let { toast = it; budgetsViewModel.consumeToast() } }
            }
            val reloadReports = {
                reportsViewModel.reloadData()
                when (reportsViewModel.state.value.advancedReport) {
                    "summary" -> financialSummaryViewModel.reloadData()
                    "pnl" -> expenseIncomeViewModel.reloadData()
                    "balances" -> balancesViewModel.reloadData()
                    "statement" -> statementViewModel.reloadData()
                    "trialBalance" -> trialBalanceViewModel.reloadData()
                }
                Unit
            }
            val closeAdd = {
                when (addReturn) {
                    SCREEN_TRANSACTIONS -> openTransactions()
                    SCREEN_REPORTS -> {
                        reloadReports()
                        screen = SCREEN_REPORTS
                    }
                    // فاز C (C-6): «ثبت هزینه در این سرفصل» به صفحهٔ بودجه برمی‌گردد (فرم WebView لایه‌ای روی همان صفحه است).
                    SCREEN_BUDGETS -> { navigator.mark(RouteNav.BACK); openBudgets() }
                    // فاز C (C-4b): فرم ثبت سند از پیامک به «پیامبانک هوشمند» برمی‌گردد؛ پیامک فقط با ثبت موفق «ثبت شده» می‌شود (B86).
                    SCREEN_PAYAMBANK -> {
                        payambankViewModel.formClosed(addViewModel.state.value.saved, addViewModel.walletAccount())
                        navigator.mark(RouteNav.BACK)
                        screen = SCREEN_PAYAMBANK
                    }
                    // گام ۷: فرم باز شده از اعلان پیامک (`__hesabnoOpenAddFromSms`) روی خانه؛ پیامک فقط با ثبت موفق «ثبت شده» (B86).
                    else -> {
                        payambankViewModel.formClosed(addViewModel.state.value.saved, addViewModel.walletAccount())
                        openHome()
                    }
                }
                Unit
            }
            // «برگرداندن» (`__hesabnoUndoTransaction`): سند در همان ترتیب پیشین برمی‌گردد و صفحهٔ فعلی تازه می‌شود (فهرست را خود ViewModel تازه می‌کند).
            val undoDelete = { t: TransactionToastUi ->
                t.undo?.let { u ->
                    transactionsViewModel.undo(u) {
                        when (screen) {
                            SCREEN_HOME -> homeViewModel.refresh()
                            SCREEN_REPORTS -> reloadReports()
                            else -> Unit
                        }
                    }
                }
                Unit
            }
            val openAdd = { type: String ->
                addViewModel.open(type)
                addReturn = SCREEN_HOME
                screen = SCREEN_ADD
            }
            // لمس ردیف سند (خانه، گزارش‌ها): قفل 201 ⇒ پنجره؛ سند ساده ⇒ فرم ویرایش Native؛ بقیه تا برش خودشان کاری نمی‌کنند.
            val openEdit = { position: Int, from: Int ->
                addViewModel.requestEdit(
                    position,
                    onOpened = {
                        addReturn = from
                        screen = SCREEN_ADD
                    },
                    onLocked = { n, theme ->
                        noticeTheme = theme
                        notice = n
                    },
                    // C-2: «ویرایش» رسید برگشت وجه در فهرست تراکنش‌ها پنجرهٔ 132 را باز می‌کند (جاهای دیگر مثل پیش کاری نمی‌کند).
                    onUnsupported = { kind -> if (kind == "refundReceipt" && from == SCREEN_TRANSACTIONS) transactionsViewModel.openReceipt(position) },
                )
            }
            // C-2: «اصلاحی» / «اصلاحی / برگشت وجه» کارت ⇒ فرم «ثبت سند اصلاحی» (`Te`)؛ پس از ثبت به فهرست برمی‌گردد.
            val openCorrection = { position: Int ->
                addViewModel.requestCorrection(position) {
                    addReturn = SCREEN_TRANSACTIONS
                    screen = SCREEN_ADD
                }
            }
            // B182 (N3): ریشهٔ Activity (B160) insetهای نوارها را padding کرده است؛ Compose هم همان insetها را می‌دید و سربرگ‌ها
            // (`statusBars`) و نوار پایین (`navigationBars`) نوار خالی دوم می‌گرفتند. این‌جا مصرف می‌شوند تا درون صفحه‌ها صفر باشند.
            Box(Modifier.fillMaxSize().consumeWindowInsets(WindowInsets.systemBars.union(WindowInsets.displayCutout).union(WindowInsets.ime))) {
            // نمونهٔ حرکت (مالک ۲۰۲۶-۱۲-۳۰، بند ۱ و ۷): صفحهٔ تازه با فنر از جلو (در RTL از چپ) می‌آید و قبلی کمی عقب می‌رود و کم‌رنگ
            // می‌شود؛ میان چهار زبانهٔ پایین فقط محوشدن متقاطع. گزارش پیشرفتهٔ باز هم یک صفحه است (ScreenKey).
            val navKey = ScreenKey(screen, if (screen == SCREEN_REPORTS) openAdvanced.advancedReport else null)
            AnimatedContent(
                targetState = navKey,
                modifier = Modifier.fillMaxSize(),
                transitionSpec = { Motion.screenTransform(screenDepth(initialState), screenDepth(targetState)) },
                label = "screens",
            ) { shownKey ->
            val shown = shownKey.screen
            // B232: وضعیت ذخیره‌پذیر هر صفحه (پیمایش فهرست‌ها) با کلید خودش؛ برگشت از صفحهٔ زیرین همان‌جا را نشان می‌دهد.
            routes.Remember(routeKey(shownKey.screen, shownKey.advanced)) {
            if (shown == SCREEN_ADD) {
                val addState by addViewModel.state.collectAsState()
                BackHandler { closeAdd() }
                // ۵ه-۱: Back اول انتخابگر حساب را می‌بندد (مثل اولویت Back در WebView).
                if (addState.picker != 0) BackHandler { addViewModel.openPicker(0) }
                // ۵ه-۳: Back اگر صفحه‌کلید مبلغ باز است فقط آن را می‌بندد (`__hesabnoCloseAmountKeyboard`).
                if (addState.keypad != null) BackHandler { addViewModel.keypadClose() }
                // نمونهٔ حرکت (بند ۵): لرزش سبک ذخیره/حذف موفق، سپس بستن فرم مثل قبل.
                val haptics = rememberHaptics()
                LaunchedEffect(addState.saved, addState.deleted) {
                    if (addState.saved || addState.deleted) {
                        if (addState.deleted) haptics.delete() else haptics.confirm()
                        closeAdd()
                    }
                }
                // C-1: Back اول پنجرهٔ قفل یا تأیید حذف را می‌بندد.
                if (addState.deleteConfirm != null) BackHandler { addViewModel.closeDeleteConfirm() }
                if (addState.notice != null) BackHandler { addViewModel.closeNotice() }
                // C-2: Back برگهٔ پروژه/عضو و نمای تصویر پیوست را می‌بندد.
                if (addState.more.sheet != null) BackHandler { addViewModel.openOptionSheet(null) }
                if (addState.attachment.viewerOpen) BackHandler { addViewModel.setViewer(false) }
                val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
                    uri?.let { AttachmentImageReader.read(applicationContext, it, addViewModel.attachmentPolicy) }?.let { (name, data) -> addViewModel.setAttachment(name, data) }
                }
                AddTransactionScreen(
                    state = addState,
                    onClose = closeAdd,
                    onPreviousDay = addViewModel::previousDay,
                    onNextDay = addViewModel::nextDay,
                    onAmount = addViewModel::setAmount,
                    onOpenPicker = addViewModel::openPicker,
                    onChoose = addViewModel::choose,
                    onPickerTab = addViewModel::pickerTab,
                    onPickerSearch = addViewModel::pickerSearch,
                    onPickerToggle = addViewModel::pickerToggle,
                    onDescription = addViewModel::setDescription,
                    onToggleFee = addViewModel::toggleFee,
                    onFee = addViewModel::setFee,
                    onSubmit = addViewModel::submit,
                    onOpenKeypad = addViewModel::openKeypad,
                    onKeypadDigits = addViewModel::keypadDigits,
                    onKeypadBackspace = addViewModel::keypadBackspace,
                    onKeypadClear = addViewModel::keypadClear,
                    onKeypadConfirm = addViewModel::keypadConfirm,
                    onKeypadClose = addViewModel::keypadClose,
                    onOpenDatePicker = addViewModel::openDatePicker,
                    onDateSelected = addViewModel::setDate,
                    onCloseDatePicker = addViewModel::closeDatePicker,
                    onOpenDelete = addViewModel::openDeleteConfirm,
                    onConfirmDelete = addViewModel::confirmDelete,
                    onDismissDelete = addViewModel::closeDeleteConfirm,
                    onDismissNotice = addViewModel::closeNotice,
                    actions = DocumentFormActions(
                        onCompound = addViewModel::setCompound,
                        onAddLeg = addViewModel::addLeg,
                        onRemoveLeg = addViewModel::removeLeg,
                        onLegPicker = addViewModel::openLegPicker,
                        onLegAmount = addViewModel::openLegKeypad,
                        onToggleMore = addViewModel::toggleMore,
                        onToggleAlwaysOpen = addViewModel::toggleAlwaysOpen,
                        onOptionSheet = addViewModel::openOptionSheet,
                        onChooseOption = addViewModel::chooseOption,
                        onToggleShortcut = addViewModel::toggleShortcut,
                        onShortcutName = addViewModel::setShortcutName,
                        onPickAttachment = { pickImage.launch("image/*") },
                        onRemoveAttachment = addViewModel::removeAttachment,
                        onViewer = addViewModel::setViewer,
                        onCorrectionMode = addViewModel::setCorrectionMode,
                        onRefundAmount = { addViewModel.openKeypad(4) },
                        onRefundDescription = addViewModel::setRefundDescription,
                        onSaveRefund = addViewModel::saveRefund,
                    ).withCheck(addViewModel),
                    // C-3: سنجاق و «افزودن …» انتخابگر حساب؛ فرم `wk` روی انتخابگر با AccountsViewModel.
                    onPickerPin = addViewModel::pickerPin,
                    onPickerAdd = { key -> addViewModel.pickerAdd(key) { group, parent -> accountsViewModel.openPickerForm(group, parent, addViewModel::pickerAccountSaved) } },
                )
                PickerAccountFormHost(accountsViewModel)
            } else if (shown == SCREEN_ACCOUNTS) {
                // C-3: میزبان صفحه در تابع جدا (بدنهٔ لامبدای setContent از سقف ۶۴KB متد JVM نگذرد — «Method too large»).
                AccountsHost(accountsViewModel) { if (accountsReturn == SCREEN_MORE) openMore() else openHome() }
            } else if (shown == SCREEN_CHEQUES) {
                val chequesState by chequesViewModel.state.collectAsState()
                // مثل WebView نوار پایین ندارد؛ Back و دکمهٔ برگشت به «بیشتر» برمی‌گردند. فاز C (C-4): دکمه‌های کارت به
                // ChequesViewModel.onCardAction و پنجره‌ها با ChequeOverlays (Back هر پنجره را پیش از صفحه می‌بندد).
                BackHandler { backFromPage() }
                ChequesScreen(
                    state = chequesState,
                    onBack = openMore,
                    onType = chequesViewModel::selectType,
                    onStatus = chequesViewModel::selectStatus,
                    onQuery = chequesViewModel::setQuery,
                    onUnwired = chequesViewModel::onCardAction,
                    dialogs = ChequeDialogActions.of(chequesViewModel),
                )
            } else if (shown == SCREEN_LOANS) {
                val loansState by loansViewModel.state.collectAsState()
                // مثل WebView نوار پایین ندارد؛ Back و دکمهٔ برگشت به «بیشتر» برمی‌گردند. فاز C (C-5): «پرداخت»، لغو پرداخت، «ثبت
                // دریافت وجه قرعه»، حذف و قفل 194 ویرایش وصل‌اند (پنجره‌ها در LoanOverlays؛ Back هر لایه را پیش از صفحه می‌بندد)؛
                // C-5b: «ثبت وام/قسط جدید»، «ثبت اولین …» و ویرایش وام آزاد ⇒ فرم تمام‌صفحه (اسناد هنگام ذخیره).
                BackHandler { backFromPage() }
                LoansScreen(
                    state = loansState,
                    onBack = openMore,
                    onTab = loansViewModel::selectTab,
                    onFilter = loansViewModel::selectFilter,
                    onOpenSchedule = loansViewModel::openSchedule,
                    onCloseSchedule = loansViewModel::closeSchedule,
                    onScheduleStatus = loansViewModel::selectScheduleStatus,
                    onScheduleLoan = loansViewModel::selectScheduleLoan,
                    onAction = loanActionOf(loansViewModel),
                    dialogs = LoanDialogActions.of(loansViewModel),
                )
            } else if (shown == SCREEN_BUDGETS) {
                val budgetsState by budgetsViewModel.state.collectAsState()
                // مثل WebView نوار پایین ندارد؛ Back و دکمهٔ برگشت به «بیشتر» برمی‌گردند. فاز C (C-6): دکمه‌های نوشتن وصل‌اند؛ Back
                // اول صفحه‌کلید مبلغ، بعد انتخابگر سرفصل، پنجرهٔ مدل و فرم را می‌بندد.
                BackHandler { openMore() }
                if (budgetsState.form != null) BackHandler { budgetsViewModel.closeForm() }
                if (budgetsState.modelOpen) BackHandler { budgetsViewModel.closeModel() }
                if (budgetsState.picker != null) BackHandler { budgetsViewModel.closePicker() }
                if (budgetsState.keypad != null) BackHandler { budgetsViewModel.keypadClose() }
                BudgetsScreen(
                    state = budgetsState,
                    onBack = openMore,
                    actions = BudgetActions(
                        onAdd = budgetsViewModel::openAdd,
                        onEdit = budgetsViewModel::openEdit,
                        onDelete = budgetsViewModel::delete,
                        onAddExpense = { position ->
                            budgetsViewModel.requestAddExpense(position) { template ->
                                addViewModel.open("expense", template)
                                addReturn = SCREEN_BUDGETS
                                screen = SCREEN_ADD
                            }
                        },
                        onOpenModel = budgetsViewModel::openModel,
                        onCloseModel = budgetsViewModel::closeModel,
                        onApplyModel = budgetsViewModel::applyModel,
                        onCloseForm = budgetsViewModel::closeForm,
                        onSuggestion = budgetsViewModel::suggestion,
                        onTitle = budgetsViewModel::setTitle,
                        onOpenPicker = budgetsViewModel::openPicker,
                        onOpenKeypad = budgetsViewModel::openKeypad,
                        onPeriod = budgetsViewModel::setPeriod,
                        onMonth = budgetsViewModel::setMonth,
                        onYear = budgetsViewModel::setYear,
                        onThreshold = budgetsViewModel::setThreshold,
                        onRollover = budgetsViewModel::setRollover,
                        onNotes = budgetsViewModel::setNotes,
                        onSubmit = budgetsViewModel::submit,
                        onPickerSearch = budgetsViewModel::pickerSearch,
                        onPickerToggle = budgetsViewModel::pickerToggle,
                        onPickerChoose = budgetsViewModel::pickerChoose,
                        onPickerSpecial = budgetsViewModel::pickerSpecial,
                        onClosePicker = budgetsViewModel::closePicker,
                        onKeypadDigits = budgetsViewModel::keypadDigits,
                        onKeypadBackspace = budgetsViewModel::keypadBackspace,
                        onKeypadClear = budgetsViewModel::keypadClear,
                        onKeypadConfirm = budgetsViewModel::keypadConfirm,
                        onKeypadClose = budgetsViewModel::keypadClose,
                    ),
                )
            } else if (shown == SCREEN_PAYAMBANK) {
                val payambankState by payambankViewModel.state.collectAsState()
                // مثل WebView نوار پایین ندارد؛ Back و دکمهٔ برگشت به «بیشتر» برمی‌گردند. فاز C (C-4b): نوشتن‌ها وصل‌اند و گام ۷
                // «دریافت از گوشی»؛ Back اول پنجرهٔ تأیید، برگهٔ بانک و فرم الگو را می‌بندد.
                BackHandler { backFromPage() }
                PayambankHost(payambankViewModel, payambankState, openMore, onSenderSetup = { smsSampleViewModel.open(null) }) { open ->
                    addViewModel.open(open.type, open.template)
                    addReturn = SCREEN_PAYAMBANK
                    screen = SCREEN_ADD
                }
            } else if (shown == SCREEN_RECURRING) {
                val recurringState by recurringViewModel.state.collectAsState()
                // مثل WebView نوار پایین ندارد؛ دکمهٔ برگشت مثل `onBack: () => s("more")` به «بیشتر» می‌رود و Back سیستم به صفحهٔ
                // مبدأ («بیشتر» یا خانه). فاز C (C-7): همهٔ دکمه‌های نوشتن وصل‌اند (لایه‌ها در RecurringOverlays؛ Back هر لایه را
                // پیش از صفحه می‌بندد). میزبان در تابع جدا (سقف ۶۴KB متد setContent).
                BackHandler { if (recurringReturn == SCREEN_HOME) openHome() else openMore() }
                RecurringHost(recurringViewModel, recurringState, openMore)
            } else if (shown == SCREEN_PROJECT_FAMILY) {
                val projectFamilyState by projectFamilyViewModel.state.collectAsState()
                // بند ۴: مثل WebView (صفحهٔ تمام‌صفحهٔ 077 روی «بیشتر») نوار پایین ندارد؛ «‹» و Back سیستم (073) به «بیشتر»
                // برمی‌گردند. C-7b: «افزودن …»، «ویرایش» و «حذف» وصل‌اند؛ Back با پنجرهٔ باز فقط پنجره را می‌بندد. میزبان در تابع جدا (سقف ۶۴KB متد setContent).
                BackHandler { if (projectFamilyState.form != null) projectFamilyViewModel.closeForm() else openMore() }
                ProjectFamilyHost(projectFamilyViewModel, projectFamilyState, openMore)
            } else if (shown == SCREEN_SETTINGS) {
                val settingsState by settingsViewModel.state.collectAsState()
                // بند ۵: مثل WebView (`base-settings` در فهرست صفحه‌های بی‌نوار) نوار پایین ندارد؛ دکمهٔ برگشت (`onBack: () =>
                // s("more")`) و Back سیستم به «بیشتر». C-8: «قفل امنیتی»، «اعلان‌ها» و «جداسازی ارقام» وصل‌اند؛ Back با پنجرهٔ
                // باز فقط پنجره را می‌بندد (بی ذخیره). میزبان در تابع جدا (سقف ۶۴KB متد setContent).
                BackHandler { if (settingsViewModel.dialogOpen) settingsViewModel.closeDialog() else openMore() }
                SettingsHost(settingsViewModel, settingsState, openMore, homeWidgetsViewModel)
            } else if (shown == SCREEN_PERMISSIONS) {
                // بند ۵: پنجرهٔ تمام‌صفحهٔ `oq` روی «بیشتر»؛ فاز C (C-8c): کنش‌های نوشتنی (میزبان بیرون از setContent، سقف اندازهٔ متد).
                PermissionsHost(permissionsViewModel, openMore, smsSampleViewModel)
            } else if (shown == SCREEN_FISCAL_YEARS) {
                // بند ۶-۲: مثل WebView نوار پایین ندارد؛ فاز C (C-9 بخش ۱): پنجره‌های نوشتنی (میزبان بیرون از setContent، سقف اندازهٔ متد).
                FiscalYearsHost(fiscalYearsViewModel, openMore)
            } else if (shown == SCREEN_BACKUP) {
                // بند ۷-۲ + برش پشتیبان‌گیری: پنجرهٔ تمام‌صفحهٔ `vq` با همهٔ دکمه‌ها وصل (میزبان در BackupEffects.kt، سقف اندازهٔ متد)؛
                // Back اول پنجرهٔ PIN، سپس لایهٔ ریست را می‌بندد.
                BackupHost(
                    backupViewModel,
                    prefs = container.devicePreferences,
                    onClose = { if (backupReturn == SCREEN_EXPORTED) { navigator.mark(RouteNav.BACK); openExported(SCREEN_MORE) } else openMore() },
                    onOpenExported = { openExported(SCREEN_BACKUP) },
                    onToast = { toast = it },
                )
            } else if (shown == SCREEN_EXPORTED) {
                val exportedState by exportedFilesViewModel.state.collectAsState()
                // بند ۷-۲: `yq`؛ Back اول لایهٔ پاک‌سازی و نمایشگر را می‌بندد. «ذخیره»، حذف و «حذف همه» وصل نیستند (ممیزی بند ۷).
                val closeExported = {
                    if (exportedReturn == SCREEN_BACKUP) { navigator.mark(RouteNav.BACK); openBackup(SCREEN_MORE) } else openMore()
                }
                BackHandler {
                    when {
                        exportedState.clearOpen -> exportedFilesViewModel.closeClear()
                        exportedState.viewer != null -> exportedFilesViewModel.closeViewer()
                        else -> closeExported()
                    }
                }
                ExportedFilesScreen(
                    state = exportedState,
                    onBack = closeExported,
                    onOpenBackup = { openBackup(SCREEN_EXPORTED) },
                    onTab = exportedFilesViewModel::selectTab,
                    onQuery = exportedFilesViewModel::setQuery,
                    onOpenViewer = exportedFilesViewModel::openViewer,
                    onCloseViewer = exportedFilesViewModel::closeViewer,
                    onOpenClear = exportedFilesViewModel::openClear,
                    onCloseClear = exportedFilesViewModel::closeClear,
                    onSave = exportedFilesViewModel::save,
                    onDelete = exportedFilesViewModel::delete,
                    onClearAll = exportedFilesViewModel::clearAll,
                )
            } else if (shown == SCREEN_PROFILE) {
                // بند ۸-۲: بی نوار پایین؛ «‹» و Back به صفحهٔ مبدأ. فاز C (C-8c): «ذخیره و تأیید» (میزبان بیرون از setContent).
                ProfileHost(profileViewModel) { if (profileReturn == SCREEN_HOME) openHome() else openMore() }
            } else if (shown == SCREEN_REPORTS && shownKey.advanced == "pnl") {
                // بند ۹-۴: «گزارش هزینه و درآمد» از منوی پیشرفته؛ «‹» و Back به منو، Back اول برگهٔ ماه یا حباب ستون را می‌بندد.
                val pnlState by expenseIncomeViewModel.state.collectAsState()
                BackHandler { reportsViewModel.closeAdvancedReport() }
                if (pnlState.bubble != null) BackHandler { expenseIncomeViewModel.dismissBubble() }
                if (pnlState.monthSheet != null) BackHandler { expenseIncomeViewModel.closeMonthSheet() }
                ExpenseIncomeScreen(
                    state = pnlState,
                    onBack = reportsViewModel::closeAdvancedReport,
                    onTab = expenseIncomeViewModel::selectTab,
                    onPreviousMonth = expenseIncomeViewModel::previousMonth,
                    onNextMonth = expenseIncomeViewModel::nextMonth,
                    onCurrentMonth = expenseIncomeViewModel::currentMonth,
                    onOpenMonthSheet = expenseIncomeViewModel::openMonthSheet,
                    onCloseMonthSheet = expenseIncomeViewModel::closeMonthSheet,
                    onSheetYear = expenseIncomeViewModel::sheetYear,
                    onSelectMonth = expenseIncomeViewModel::selectMonth,
                    onBar = expenseIncomeViewModel::toggleBar,
                    onDismissBubble = expenseIncomeViewModel::dismissBubble,
                    onDay = expenseIncomeViewModel::toggleDay,
                    onDocument = { openEdit(it, SCREEN_REPORTS) },
                    onSide = expenseIncomeViewModel::selectSide,
                    onDrill = expenseIncomeViewModel::drill,
                    onBackToAll = expenseIncomeViewModel::backToAll,
                    onSources = expenseIncomeViewModel::selectSources,
                    onAction = { action ->
                        when (action) {
                            HomeAction.TabTransactions -> tabTransactions()
                            HomeAction.TabMore -> tabMore()
                            else -> Unit
                        }
                    },
                    onHome = tabHome,
                )
            } else if (shown == SCREEN_REPORTS && shownKey.advanced == "balances") {
                // بند ۹-۵: «گزارش مانده ها»؛ Back اول ریز اسناد، برگهٔ بازه یا صفحهٔ سرفصل را می‌بندد، بعد به منو.
                val balState by balancesViewModel.state.collectAsState()
                BackHandler { reportsViewModel.closeAdvancedReport() }
                if (balState.drill != null) BackHandler { balancesViewModel.backToGroups() }
                if (balState.periodSheet) BackHandler { balancesViewModel.closePeriodSheet() }
                if (balState.overlay != null) BackHandler { balancesViewModel.closeOverlay() }
                BalancesScreen(
                    state = balState,
                    onBack = reportsViewModel::closeAdvancedReport,
                    onExport = balancesViewModel::exportExcel,
                    onExportPdf = balancesViewModel::exportPdf,
                    onOpenPeriodSheet = balancesViewModel::openPeriodSheet,
                    onClosePeriodSheet = balancesViewModel::closePeriodSheet,
                    onPeriod = balancesViewModel::selectPeriod,
                    onGroup = balancesViewModel::openGroup,
                    onBackToGroups = balancesViewModel::backToGroups,
                    onSearch = balancesViewModel::setSearch,
                    onNoZero = balancesViewModel::toggleNoZero,
                    onRow = balancesViewModel::tapRow,
                    onAccount = balancesViewModel::openAccount,
                    onCloseOverlay = balancesViewModel::closeOverlay,
                    onDocument = { openEdit(it, SCREEN_REPORTS) },
                )
            } else if (shown == SCREEN_REPORTS && shownKey.advanced == "statement") {
                // بند ۹-۵: «گزارش صورتحساب»؛ Back اول برگهٔ انتخاب یا تنظیمات را می‌بندد، بعد به منو.
                val stState by statementViewModel.state.collectAsState()
                BackHandler { reportsViewModel.closeAdvancedReport() }
                if (stState.picker != null) BackHandler { statementViewModel.closePicker() }
                if (stState.settings != null) BackHandler { statementViewModel.closeSettings() }
                StatementScreen(
                    state = stState,
                    onBack = reportsViewModel::closeAdvancedReport,
                    onExport = statementViewModel::exportExcel,
                    onExportPdf = statementViewModel::exportPdf,
                    onOpenSettings = statementViewModel::openSettings,
                    onCloseSettings = statementViewModel::closeSettings,
                    onFamily = statementViewModel::setFamily,
                    onProject = statementViewModel::setProject,
                    onToggleNotes = statementViewModel::toggleNotes,
                    onToggleMeta = statementViewModel::toggleMeta,
                    onToggleOpening = statementViewModel::toggleOpening,
                    onOpenPicker = statementViewModel::openPicker,
                    onClosePicker = statementViewModel::closePicker,
                    onPickerGroup = statementViewModel::pickerGroup,
                    onPickerSearch = statementViewModel::pickerSearch,
                    onPickerToggle = statementViewModel::pickerToggle,
                    onPickerChoose = statementViewModel::pickerChoose,
                    onPickerSelectGroup = statementViewModel::pickerSelectGroup,
                    onGroup = statementViewModel::selectGroup,
                    onPeriod = statementViewModel::selectPeriod,
                    onSearch = statementViewModel::setSearch,
                    onSort = statementViewModel::toggleSort,
                    onDocument = { openEdit(it, SCREEN_REPORTS) },
                    onAction = { action ->
                        when (action) {
                            HomeAction.TabTransactions -> tabTransactions()
                            HomeAction.TabMore -> tabMore()
                            else -> Unit
                        }
                    },
                    onHome = tabHome,
                )
            } else if (shown == SCREEN_REPORTS && shownKey.advanced == "family") {
                // بند ۹-۶: پنجرهٔ تمام‌صفحهٔ 109 (بی نوار پایین)؛ Back یا «×» به منو.
                val famState by familyProjectViewModel.state.collectAsState()
                BackHandler { reportsViewModel.closeAdvancedReport() }
                FamilyProjectScreen(
                    state = famState,
                    onClose = reportsViewModel::closeAdvancedReport,
                    onTab = familyProjectViewModel::selectTab,
                    onSelect = familyProjectViewModel::select,
                )
            } else if (shown == SCREEN_REPORTS && shownKey.advanced == "trialBalance") {
                // بند ۹-۶: «ترازنامه آزمایشی»؛ Back اول ریز صورتحساب، پنجرهٔ سرفصل یا برگهٔ بازه را می‌بندد، بعد به منو.
                val trialState by trialBalanceViewModel.state.collectAsState()
                BackHandler { reportsViewModel.closeAdvancedReport() }
                if (trialState.periodSheet) BackHandler { trialBalanceViewModel.closePeriodSheet() }
                if (trialState.group != null) BackHandler { trialBalanceViewModel.closeGroup() }
                if (trialState.statement != null) BackHandler { trialBalanceViewModel.closeStatement() }
                TrialBalanceScreen(
                    state = trialState,
                    actions = TrialBalanceActions(
                        onBack = reportsViewModel::closeAdvancedReport,
                        onColumns = trialBalanceViewModel::setFourColumns,
                        onExport = trialBalanceViewModel::exportExcel,
                        onExportPdf = trialBalanceViewModel::exportPdf,
                        onSearch = trialBalanceViewModel::setSearch,
                        onNoZero = trialBalanceViewModel::toggleNoZero,
                        onOpenPeriodSheet = trialBalanceViewModel::openPeriodSheet,
                        onClosePeriodSheet = trialBalanceViewModel::closePeriodSheet,
                        onPeriod = trialBalanceViewModel::selectPeriod,
                        onGroup = trialBalanceViewModel::openGroup,
                        onCloseGroup = trialBalanceViewModel::closeGroup,
                        onGroupSearch = trialBalanceViewModel::setGroupSearch,
                        onGroupNoZero = trialBalanceViewModel::toggleGroupNoZero,
                        onToggleRow = trialBalanceViewModel::toggleRow,
                        onStatement = trialBalanceViewModel::openStatement,
                        onCloseStatement = trialBalanceViewModel::closeStatement,
                        onDocument = { openEdit(it, SCREEN_REPORTS) },
                        onAction = { action ->
                            when (action) {
                                HomeAction.TabTransactions -> tabTransactions()
                                HomeAction.TabMore -> tabMore()
                                else -> Unit
                            }
                        },
                        onHome = tabHome,
                    ),
                )
            } else if (shown == SCREEN_REPORTS && shownKey.advanced == "summary") {
                // بند ۹-۳: «خلاصه گزارش مالی» از منوی پیشرفته؛ «‹» و Back به منو، Back اول برگه/انتخابگر باز را می‌بندد.
                val summaryState by financialSummaryViewModel.state.collectAsState()
                BackHandler { reportsViewModel.closeAdvancedReport() }
                if (summaryState.periodSheetOpen) BackHandler { financialSummaryViewModel.closePeriodSheet() }
                if (summaryState.picker != null) BackHandler { financialSummaryViewModel.closePicker() }
                if (summaryState.rangePicker != null) BackHandler { financialSummaryViewModel.rangeCancel() }
                FinancialSummaryScreen(
                    state = summaryState,
                    onBack = reportsViewModel::closeAdvancedReport,
                    onReset = financialSummaryViewModel::resetSelection,
                    onOpenPicker = financialSummaryViewModel::openPicker,
                    onOpenPeriod = financialSummaryViewModel::openPeriodSheet,
                    onClosePeriod = financialSummaryViewModel::closePeriodSheet,
                    onPeriod = financialSummaryViewModel::selectPeriod,
                    onOpenRange = financialSummaryViewModel::openRange,
                    onToggleStatement = financialSummaryViewModel::toggleStatement,
                    onDocument = { openEdit(it, SCREEN_REPORTS) },
                    onBackToTop = financialSummaryViewModel::backToTop,
                    onDrill = financialSummaryViewModel::drill,
                    onHorizontal = financialSummaryViewModel::selectHorizontal,
                    onPickerClose = financialSummaryViewModel::closePicker,
                    onPickerTab = financialSummaryViewModel::pickerTab,
                    onPickerSearch = financialSummaryViewModel::pickerSearch,
                    onPickerTop = financialSummaryViewModel::pickerTop,
                    onPickerToggle = financialSummaryViewModel::pickerToggle,
                    onPickerSelect = financialSummaryViewModel::pickerSelect,
                    onPickerConfirm = financialSummaryViewModel::pickerConfirm,
                    onRangeStep = financialSummaryViewModel::rangeStep,
                    onRangePreviousMonth = financialSummaryViewModel::rangePreviousMonth,
                    onRangeNextMonth = financialSummaryViewModel::rangeNextMonth,
                    onRangeDay = financialSummaryViewModel::rangeDay,
                    onRangeToday = financialSummaryViewModel::rangeToday,
                    onRangeMonthStart = financialSummaryViewModel::rangeMonthStart,
                    onRangeYearStart = financialSummaryViewModel::rangeYearStart,
                    onRangeConfirm = financialSummaryViewModel::rangeConfirm,
                    onRangeCancel = financialSummaryViewModel::rangeCancel,
                    onAction = { action ->
                        when (action) {
                            HomeAction.TabTransactions -> tabTransactions()
                            HomeAction.TabMore -> tabMore()
                            else -> Unit
                        }
                    },
                    onHome = tabHome,
                )
            } else if (shown == SCREEN_REPORTS) {
                val reportsState by reportsViewModel.state.collectAsState()
                BackHandler { tabHome() }
                if (reportsState.sheetOpen) BackHandler { reportsViewModel.closeSheet() }
                if (reportsState.drill != null) BackHandler { reportsViewModel.closeDrill() }
                if (reportsState.drillSheetOpen) BackHandler { reportsViewModel.closeDrillSheet() }
                if (reportsState.picker != null) BackHandler { reportsViewModel.pickerCancel() }
                ReportsScreen(
                    state = reportsState,
                    onPrevious = reportsViewModel::previous,
                    onNext = reportsViewModel::next,
                    onOpenSheet = reportsViewModel::openSheet,
                    onCloseSheet = reportsViewModel::closeSheet,
                    onPeriodType = reportsViewModel::selectPeriodType,
                    onSide = reportsViewModel::selectSide,
                    onChartMode = reportsViewModel::selectChartMode,
                    onBreakdown = reportsViewModel::selectBreakdown,
                    // بند ۹-۲…۹-۶: حالت فقط در حافظه؛ هر شش ردیف منوی پیشرفته صفحهٔ خودشان را باز می‌کنند؛ لمس سند تا فاز C وصل نیست.
                    onAdvanced = { reportsViewModel.selectMode(ReportsMode.ADVANCED) },
                    onSimple = { reportsViewModel.selectMode(ReportsMode.SIMPLE) },
                    onAdvancedEntry = { id ->
                        reportsViewModel.openAdvancedReport(id)
                        // B232: گزارش پیشرفته از منو ⇒ تازه و از بالا؛ برگشت از فرم سند همان‌جا.
                        routes.forget(routeKey(SCREEN_REPORTS, reportsViewModel.state.value.advancedReport))
                        when (reportsViewModel.state.value.advancedReport) {
                            "summary" -> financialSummaryViewModel.open()
                            "pnl" -> expenseIncomeViewModel.open()
                            "balances" -> balancesViewModel.open()
                            "statement" -> statementViewModel.open()
                            "family" -> familyProjectViewModel.open()
                            "trialBalance" -> trialBalanceViewModel.open()
                        }
                    },
                    onCategory = reportsViewModel::openDrill,
                    onDay = reportsViewModel::selectDay,
                    onDrillBack = reportsViewModel::closeDrill,
                    onDrillPrevious = reportsViewModel::drillPrevious,
                    onDrillNext = reportsViewModel::drillNext,
                    onDrillOpenSheet = reportsViewModel::openDrillSheet,
                    onDrillCloseSheet = reportsViewModel::closeDrillSheet,
                    onDrillPeriodType = reportsViewModel::drillPeriodType,
                    onDrillChartMode = reportsViewModel::drillChartMode,
                    onDocument = { openEdit(it, SCREEN_REPORTS) },
                    onPickerStep = reportsViewModel::pickerStep,
                    onPickerPreviousMonth = reportsViewModel::pickerPreviousMonth,
                    onPickerNextMonth = reportsViewModel::pickerNextMonth,
                    onPickerDay = reportsViewModel::pickerDay,
                    onPickerToday = reportsViewModel::pickerToday,
                    onPickerMonthStart = reportsViewModel::pickerMonthStart,
                    onPickerYearStart = reportsViewModel::pickerYearStart,
                    onPickerConfirm = reportsViewModel::pickerConfirm,
                    onPickerCancel = reportsViewModel::pickerCancel,
                    onAction = { action ->
                        when (action) {
                            HomeAction.TabTransactions -> tabTransactions()
                            HomeAction.TabMore -> tabMore()
                            else -> Unit
                        }
                    },
                    onHome = tabHome,
                )
            } else if (shown == SCREEN_MORE) {
                val moreState by moreViewModel.state.collectAsState()
                BackHandler { tabHome() }
                MoreScreen(
                    state = moreState,
                    // ۵g: فقط «سرفصل حساب‌ها» مقصد Native دارد؛ بقیهٔ گزینه‌ها، کارت پروفایل و «گزارش‌ها» هنوز فقط ظاهرند
                    // (فهرست در ممیزی ۵g-2).
                    onItem = { id ->
                        when (id) {
                            "accounts" -> openAccounts(SCREEN_MORE)
                            // ۵i: «چک‌ها و اسناد صیادی» صفحهٔ بومی فقط-خواندنی «مدیریت چک‌ها» را باز می‌کند.
                            "checks" -> openCheques()
                            // ۵j: «وام و خریدهای اقساطی» صفحهٔ بومی فقط-خواندنی «وام‌ها و تسهیلات» را باز می‌کند.
                            "loans" -> openLoans()
                            // ۵k: «بودجه‌بندی هوشمند» صفحهٔ بومی فقط-خواندنی بودجه را باز می‌کند.
                            "budgeting" -> openBudgets()
                            // ۵l: «پیامبانک» صفحهٔ بومی فقط-خواندنی «پیامبانک هوشمند» را باز می‌کند.
                            "payambank" -> openPayambank()
                            // بند ۳: «دوره‌ای و میانبرهای سریع» صفحهٔ بومی فقط-خواندنی را روی زبانهٔ «دوره‌ای» باز می‌کند.
                            "recurring" -> openRecurring(RecurringTab.RECURRING, SCREEN_MORE)
                            // بند ۴: «پروژه‌ها و اعضای خانواده» (کارت 077) صفحهٔ بومی فقط-خواندنی را روی «پروژه‌ها» باز می‌کند.
                            "projects" -> openProjectFamily()
                            // بند ۵: «تنظیمات پایه» (`onOpenBaseSettings` ← `base-settings`) و «مدیریت دسترسی‌ها» (پنجرهٔ `oq`).
                            "baseSettings" -> openSettings()
                            "permissions" -> openPermissions()
                            // بند ۶-۲: «سال مالی و دوره‌های مالی» (`onOpenFiscalYear` ← `fiscal-years`).
                            "fiscalYear" -> openFiscalYears()
                            // بند ۷-۲: «فایل‌های خروجی و گزارش‌ها» (`yq`) و «پشتیبان‌گیری و بازیابی داده‌ها» (پنجرهٔ `vq`).
                            "exportedFiles" -> openExported(SCREEN_MORE)
                            "backup" -> openBackup(SCREEN_MORE)
                            else -> Unit
                        }
                    },
                    // بند ۸-۲: کارت پروفایل (`jq`، «ویرایش …») صفحهٔ بومی «ویرایش پروفایل» را باز می‌کند.
                    onProfile = { openProfile(SCREEN_MORE) },
                    onAction = { action ->
                        when (action) {
                            HomeAction.TabTransactions -> tabTransactions()
                            HomeAction.TabReports -> tabReports()
                            else -> Unit
                        }
                    },
                    onHome = tabHome,
                )
            } else if (shown == SCREEN_TRANSACTIONS) {
                val transactionsState by transactionsViewModel.state.collectAsState()
                val rows = transactionsViewModel.rows.collectAsLazyPagingItems()
                BackHandler { tabHome() }
                // C-1b: Back اول پنجره‌های حذف، لغو و قفل را می‌بندد.
                if (transactionsState.deleteDialog != null) BackHandler { transactionsViewModel.closeDelete() }
                if (transactionsState.cancelDialog != null) BackHandler { transactionsViewModel.closeCancel() }
                if (transactionsState.notice != null) BackHandler { transactionsViewModel.closeNotice() }
                if (transactionsState.receiptDialog != null) BackHandler { transactionsViewModel.closeReceipt() }
                // C-1c: Back انتخابگر بازه، نمای پیشرفته (← برگه) و برگهٔ «فیلتر تراکنش» را می‌بندد.
                if (transactionsState.filterPanel != null) BackHandler { transactionsViewModel.filterBack() }
                TransactionsScreen(
                    state = transactionsState,
                    rows = rows,
                    onFilter = transactionsViewModel::selectFilter,
                    onQuery = transactionsViewModel::search,
                    onHome = tabHome,
                    // فاز C (C-1b): لمس سرِ کارت آن را باز/بسته می‌کند؛ «ویرایش» فرم Native را با قفل 201 باز می‌کند و پس از بستن به فهرست برمی‌گردد.
                    onOpenTransaction = transactionsViewModel::toggle,
                    actions = TransactionCardActions(
                        onToggle = transactionsViewModel::toggle,
                        onFocus = transactionsViewModel::focus,
                        onEdit = { openEdit(it, SCREEN_TRANSACTIONS) },
                        onDelete = transactionsViewModel::requestDelete,
                        onUnwired = transactionsViewModel::unwired,
                        onCorrection = openCorrection,
                        // C-1c: چیپ‌های «عطف به #N»/«اصلاح در # N ↗» کارت بسته کارت هدف را باز و نمایان می‌کنند.
                        onChip = transactionsViewModel::focusLinked,
                        // C-4: دکمه‌های چک کارت بازشده ⇒ پنجره‌های چک (ChequesTransactionOverlays)؛ «مشاهده در بخش چک‌ها» ⇒ صفحهٔ چک‌ها.
                        onCheckPass = chequesViewModel::cardPass,
                        onCheckReturn = chequesViewModel::cardReturn,
                        onCheckResume = chequesViewModel::cardResume,
                        onOpenCheques = openCheques,
                    ),
                    // C-1c: «فیلتر تراکنش» (فقط حافظه، هیچ نوشتن).
                    filterActions = TransactionFilterActions(
                        onOpen = transactionsViewModel::openFilter,
                        onClose = transactionsViewModel::closeFilter,
                        onMode = transactionsViewModel::filterMode,
                        onToggle = transactionsViewModel::toggleFilter,
                        onText = transactionsViewModel::filterText,
                        onProject = transactionsViewModel::filterProject,
                        onMember = transactionsViewModel::filterMember,
                        onDates = transactionsViewModel::openRange,
                        onReset = transactionsViewModel::resetFilter,
                        onApply = transactionsViewModel::applyFilter,
                        onClear = transactionsViewModel::clearFilters,
                        onRangeStep = transactionsViewModel::rangeStep,
                        onRangePrevious = transactionsViewModel::rangePrevious,
                        onRangeNext = transactionsViewModel::rangeNext,
                        onRangeDay = transactionsViewModel::rangeDay,
                        onRangeToday = transactionsViewModel::rangeToday,
                        onRangeMonthStart = transactionsViewModel::rangeMonthStart,
                        onRangeYearStart = transactionsViewModel::rangeYearStart,
                        onRangeConfirm = transactionsViewModel::rangeConfirm,
                        onRangeCancel = transactionsViewModel::rangeCancel,
                    ),
                    onConfirmDelete = transactionsViewModel::confirmDelete,
                    onDismissDelete = transactionsViewModel::closeDelete,
                    onConfirmCancel = transactionsViewModel::confirmCancel,
                    onDismissCancel = transactionsViewModel::closeCancel,
                    onDismissNotice = transactionsViewModel::closeNotice,
                    onReceiptAmount = transactionsViewModel::setReceiptAmount,
                    onSaveReceipt = transactionsViewModel::saveReceipt,
                    onDismissReceipt = transactionsViewModel::closeReceipt,
                    // B232: ژرفای پیمایش هنگام ترک (برگشت از فرم ویرایش همان‌جا).
                    onLeave = transactionsViewModel::keepDepth,
                    onAction = { action ->
                        when (action) {
                            HomeAction.TabMore -> tabMore()
                            HomeAction.TabReports -> tabReports()
                            else -> Unit
                        }
                    },
                )
                ChequeTransactionOverlayHost(chequesViewModel, transactionsViewModel::refresh)
            } else if (shown == SCREEN_HOME) {
                val homeState by homeViewModel.state.collectAsState()
                // N24: تم تازهٔ خانه رسید ⇒ دایرهٔ آشکارسازی (اگر در جریان است).
                LaunchedEffect(homeState.themeRaw) { themeReveal.onThemeApplied() }
                // نسخهٔ نصبی: Back از خانه برنامه را می‌بندد (مثل خروج از صفحهٔ اصلی)؛ پیش‌نمایش: برگشت به منوی آزمایشی.
                BackHandler { if (installedAppEntry) finish() else { screen = SCREEN_MENU } }
                // فاز C (C-8b): Back اول منوی «…» باز را می‌بندد.
                if (homeState.widgetMenu != null) BackHandler { homeViewModel.widgetMenu(null) }
                HomeScreen(
                    state = homeState,
                    onToggleHidden = homeViewModel::toggleHidden,
                    onBarsPeriod = homeViewModel::selectBarsPeriod,
                    onBarsMode = homeViewModel::selectBarsMode,
                    onDonutPeriod = homeViewModel::selectDonutPeriod,
                    onDonutMode = homeViewModel::selectDonutMode,
                    onDonutSlice = homeViewModel::toggleDonutSlice,
                    // ۵ه-۲: کاشی میانبر نوع‌دار فرم بومی را با قالب میانبر باز می‌کند (مثل `J(type, shortcut)`).
                    onShortcut = { template ->
                        addViewModel.open(template.type, template)
                        addReturn = SCREEN_HOME
                        screen = SCREEN_ADD
                    },
                    // فاز C (C-1): ردیف‌های «تراکنش‌های امروز» و «آخرین تراکنش‌ها» (`onEditTransaction`) فرم ویرایش Native را باز می‌کنند.
                    onOpenTransaction = { openEdit(it, SCREEN_HOME) },
                    // فاز C (C-8b): منوی «…» ویجت‌ها: «مدیریت» ⇒ «تنظیمات صفحه اول»، «حذف» ⇒ `ce`.
                    onWidgetMenu = homeViewModel::widgetMenu,
                    onManageWidgets = { homeWidgetsViewModel.open(HomeWidgetsOrigin.HOME) },
                    onRemoveWidget = homeViewModel::removeWidget,
                    taps = remember(homeViewModel) { homeTaps(homeViewModel) { openEdit(it, SCREEN_HOME) } },
                    onAction = { action ->
                        // «مشاهده همه» و زبانهٔ «تراکنش‌ها» به فهرست بومی می‌روند؛ بقیه هنوز بومی نشده‌اند (فهرست در ممیزی ۵ه-۲:
                        // بانک ← صورتحساب بانک، وام‌ها، دوره‌ای، چک‌ها، پیام‌بانک، اشخاص، جزئیات hero، تقویم، اعلان، تم،
                        // گزارش‌ها، بیشتر، تنظیم میانبرها، ردیف‌های امروز/آخرین تراکنش‌ها ← ویرایش سند، منوهای «…» ویجت‌ها).
                        when (action) {
                            HomeAction.AllTransactions, HomeAction.TabTransactions -> tabTransactions()
                            // ۵د (آزمایشی): سه دکمهٔ ثبت خانه فرم بومی را باز می‌کنند؛ ذخیره فقط در پایگاه دادهٔ Native.
                            HomeAction.Income -> openAdd("income")
                            HomeAction.Expense -> openAdd("expense")
                            HomeAction.Transfer -> openAdd("transfer")
                            // ۵g: زبانهٔ «بیشتر» صفحهٔ بومی «بیشتر» را باز می‌کند (جایگزین میان‌بر موقت ۵f به «سرفصل حساب‌ها»)؛
                            // نوار «طلب و بدهی اشخاص» مثل WebView مستقیم «سرفصل حساب‌ها» را باز می‌کند.
                            HomeAction.TabMore -> tabMore()
                            // ۵h: زبانهٔ «گزارش‌ها» صفحهٔ بومی گزارش ساده را باز می‌کند.
                            HomeAction.TabReports -> tabReports()
                            HomeAction.Accounts -> openAccounts(SCREEN_HOME)
                            // بند ۳: کارت‌ها/«مشاهده سررسیدها» و «تنظیم میانبرها» مثل `onOpenRecurring`/`onManageShortcuts`.
                            HomeAction.Recurring -> openRecurring(RecurringTab.RECURRING, SCREEN_HOME)
                            HomeAction.ShortcutSettings -> openRecurring(RecurringTab.SHORTCUTS, SCREEN_HOME)
                            // بند ۸-۲: آواتار سربرگ (`i9`، «مشاهده و ویرایش پروفایل کاربری») ← «ویرایش پروفایل».
                            HomeAction.Profile -> openProfile(SCREEN_HOME)
                            // فاز C (C-8b): دکمهٔ تم سربرگ (`N`) ⇒ `hesabno:theme` و پیام سراسری.
                            // N24: دایرهٔ آشکارسازی تم تازه از دکمهٔ تم (۴۰۰ms، هر دو جهت، بی چشمک).
                            HomeAction.Theme -> themeReveal.start { homeViewModel.toggleTheme() }
                            // B213: دکمهٔ قفل سربرگ (فقط با قفل روشن) ⇒ صفحهٔ قفل با ورود نرم.
                            HomeAction.LockNow -> launchLockViewModel.lockNow()
                            // ۲۰۲۶-۱۲-۳۰ (4e): کارت‌های ثابت «چک‌ها»/«پیامبانک» و ویجت «کارت اقساط و وام‌های بانکی» صفحه‌های بومی را باز می‌کنند.
                            HomeAction.Checks -> { openCheques(); pageReturn = SCREEN_HOME }
                            HomeAction.PayamBank -> { openPayambank(); pageReturn = SCREEN_HOME }
                            HomeAction.Loans -> { openLoans(); pageReturn = SCREEN_HOME }
                            else -> Unit
                        }
                    },
                )
            } else if (installedAppEntry) {
                // نسخهٔ نصبی هرگز به منوی آزمایشی نمی‌رسد؛ اگر صفحه‌ای ناشناخته باشد به خانه برمی‌گردد.
                LaunchedEffect(Unit) { openHome() }
            } else {
                NativeMigrationPreviewScreen(
                    migrationViewModel = migrationViewModel,
                    onOpenHome = openHome,
                    onOpenOnboarding = onboardingViewModel::previewStart,
                    onOpenLaunchLock = launchLockViewModel::previewLaunch,
                    onClose = ::finish,
                )
            }
            }
            }
            // فاز C (C-8b): پنجرهٔ «تنظیمات صفحه اول» و پیام کوتاه محلی خانه روی هر صفحه (میزبان در تابع جدا، سقف ۶۴KB متد).
            HomeWidgetsHost(homeWidgetsViewModel, homeViewModel, showHomeToast = screen == SCREEN_HOME) { toast = it }
            // فاز C (C-8c): پیام‌ها و پنجرهٔ مجوز «مدیریت دسترسی‌ها»/«ذخیره اعلان‌ها» و بستن پروفایل پس از ذخیره.
            PermissionsProfileEffects(permissionsViewModel, settingsViewModel, profileViewModel, onToast = { toast = it }) {
                if (profileReturn == SCREEN_HOME) openHome() else openMore()
            }
            // فاز C (C-9b): فایل خروجی گزارش‌ها در Downloads، «ذخیره»ی بایگانی با SAF و پیام‌های بایگانی.
            ExportEffects(balancesViewModel, trialBalanceViewModel, exportedFilesViewModel, statementViewModel) { toast = it }
            HomeExportEffects(homeViewModel)
            NotificationTargetEffect(
                homeViewModel,
                openHome = { openHome() },
                openChecks = { openCheques(); pageReturn = SCREEN_HOME },
                openLoans = { openLoans(); pageReturn = SCREEN_HOME },
                openSmsSample = smsSampleViewModel::open,
                openUpdate = updateViewModel::openFromTarget,
                openPayambank = { payambankViewModel.selectTab(com.maymoney.app.ui.feature.payambank.PayambankTab.INBOX); openPayambank(); pageReturn = SCREEN_HOME },
                openSms = { target ->
                    // `__hesabnoOpenSmsFromNotification`: فرم سند تازهٔ همان پیامک (WebView صفحهٔ پیامبانک را باز نمی‌کند).
                    payambankViewModel.openFromNotification(target) { open ->
                        addViewModel.open(open.type, open.template)
                        addReturn = SCREEN_HOME
                        screen = SCREEN_ADD
                    }
                },
            )
            DeviceSmsEffects(payambankViewModel, homeViewModel, deviceSmsResults, ::postSmsNotices)
            // B179: «آموزش پیامک بانک» تمام‌صفحه روی صفحهٔ فعلی (از اعلان کم‌صدا یا «مدیریت دسترسی‌ها»؛ بیرون از زنجیرهٔ صفحه‌ها، سقف متد).
            SmsSampleRoute(smsSampleViewModel, payambankViewModel, homeViewModel) { toast = it }
            // N29/B215: برگهٔ «کدوم حساب؟» روی هر صفحه (کارت پیامبانک یا لمس اعلان پیامک از خانه).
            SmsAccountSheetRoute(payambankViewModel)
            // N30: کارت به‌روزرسانی (بررسی هنگام باز شدن با فاصلهٔ کمینه؛ لمس اعلان/زنگولهٔ «update:…»).
            UpdateHost(updateViewModel)
            // اجرای اول روی همهٔ صفحه‌ها (پس از بقیه تا Back آن مقدم باشد). پایان ⇒ خانه دوباره خوانده می‌شود.
            OnboardingRestoreEffects(onboardingViewModel, container.devicePreferences)
            OnboardingCloudEffects(onboardingViewModel)
            OnboardingHost(onboardingViewModel, onExit = { if (installedAppEntry) finish() else onboardingViewModel.closePreview() }) {
                if (installedAppEntry) openHome() else homeViewModel.refresh()
            }
            // قفل شروع بالای همه‌چیز (حتی اجرای اول)؛ Back با قفل باز برنامه را می‌بندد.
            LaunchLockHost(launchLockViewModel, onExit = ::finish)
            // B183/B184 (N4/N5): نسخهٔ نصبی با پردهٔ آغاز متحرک WebView باز می‌شود که تا معلوم شدن تصمیم اجرای اول (تور یا خانه) کنار
            // نمی‌رود؛ پس خانه پیش از تور معرفی دیده نمی‌شود. پیش‌نمایش debug پرده ندارد.
            var splashUp by remember { mutableStateOf(installedAppEntry) }
            // B230: کدری پرده در هر قاب محو، برای نوارهای سیستم (SystemBarsRoute).
            val splashAlpha = remember { androidx.compose.runtime.mutableFloatStateOf(1f) }
            androidx.compose.runtime.CompositionLocalProvider(
                com.maymoney.app.ui.feature.splash.LocalSplashGone provides { splashUp = false },
                com.maymoney.app.ui.feature.splash.LocalSplashAlpha provides splashAlpha,
            ) {
            if (installedAppEntry) {
                val onboardingStart by onboardingViewModel.state.collectAsState()
                StartupSplash(ready = onboardingStart.startResolved)
            }
            }
            // D1 (UI-M2): رنگ نوارهای سیستم هم‌رنگ سربرگ و نوار زبانه‌ها/صفحه (بی نوار سیاه).
            // B193 (N16، UI-M4): گزارش‌های تمام‌صفحهٔ بی نوار زبانه (ترازنامهٔ آزمایشی، مانده‌ها، اعضا و پروژه‌ها) نوار پایین را
            // هم‌رنگ پایین خودشان می‌گیرند (D1)، نه رنگ نوار زبانه‌ها.
            val fullReport = if (screen == SCREEN_REPORTS) openAdvanced.advancedReport?.takeIf { it in FullPageReports.ids } else null
            SystemBarsRoute(
                this@NativeMigrationPreviewActivity, homeViewModel, onboardingViewModel, launchLockViewModel,
                tabBar = screen in TAB_BAR_SCREENS && fullReport == null, splash = splashUp,
                bottom = { theme -> fullReport?.let { FullPageReports.bottom(it, theme) } },
                splashAlpha = { splashAlpha.floatValue },
            )
            notice?.let { LinkedDocumentNoticeDialog(it, noticeTheme) { notice = null } }
            toast?.let { t ->
                TransactionToast(t, onUndo = undoDelete, onDone = { if (toast?.id == t.id) toast = null }, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 88.dp))
            }
            }
            // N12/B189: پنجرهٔ قفل اسناد مرتبط روی هر صفحه‌ای باز می‌شود؛ handler آن فقط هنگام باز بودن ساخته می‌شود تا پس از handler صفحهٔ
            // فعال ثبت شود و Back فقط پنجره را ببندد (پیش‌تر `enabled = …` از آغاز ثبت شده بود و handler صفحه‌ای که بعداً باز شده بود
            // اولویت داشت ⇒ Back از صفحه بیرون می‌رفت).
            if (notice != null) BackHandler { notice = null }
        }
    }

    /** نمونهٔ حرکت: عمق صفحه برای جهت جابه‌جایی (۰ زبانه‌های پایین، ۱ صفحه‌های تمام‌صفحه و گزارش پیشرفته، ۲ فرم ثبت). */
    private fun screenDepth(key: ScreenKey): Int = when {
        key.screen == SCREEN_ADD -> 2
        key.screen == SCREEN_REPORTS && key.advanced != null -> 1
        key.screen == SCREEN_MENU || key.screen == SCREEN_HOME || key.screen == SCREEN_TRANSACTIONS ||
            key.screen == SCREEN_REPORTS || key.screen == SCREEN_MORE -> 0
        else -> 1
    }

    private companion object {
        const val FIRST_RUN_LOG_TAG = "MyMoneyFirstRun"
        /** D1: صفحه‌هایی که نوار زبانه‌های پایین دارند (رنگ نوار زیر ناوبری سیستم ادامه دارد). */
        val TAB_BAR_SCREENS = setOf(SCREEN_HOME, SCREEN_TRANSACTIONS, SCREEN_REPORTS, SCREEN_MORE)

        const val SCREEN_MENU = 0
        const val SCREEN_HOME = 1
        const val SCREEN_TRANSACTIONS = 2
        const val SCREEN_ADD = 3
        const val SCREEN_ACCOUNTS = 4
        const val SCREEN_MORE = 5
        const val SCREEN_REPORTS = 6
        const val SCREEN_CHEQUES = 7
        const val SCREEN_LOANS = 8
        const val SCREEN_BUDGETS = 9
        const val SCREEN_PAYAMBANK = 10
        const val SCREEN_RECURRING = 11
        const val SCREEN_PROJECT_FAMILY = 12
        const val SCREEN_SETTINGS = 13
        const val SCREEN_PERMISSIONS = 14
        const val SCREEN_FISCAL_YEARS = 15
        const val SCREEN_BACKUP = 16
        const val SCREEN_EXPORTED = 17
        const val SCREEN_PROFILE = 18
    }
}

/** «سرفصل حساب‌ها» با فرم و پنجره‌های نوشتن (C-3)؛ [onClose] به «بیشتر» یا خانه برمی‌گردد. */
/** فاز C (C-4b): «پیامبانک هوشمند» با دکمه‌های نوشتن، بیرون از `setContent` (پرهیز از «Method too large»). */
@Composable
private fun PayambankHost(
    viewModel: PayambankViewModel,
    state: com.maymoney.app.ui.feature.payambank.PayambankUiState,
    onBack: () -> Unit,
    /** A6 (UI-M8): «شمارهٔ فرستندهٔ بانک» از همین صفحه (همان صفحهٔ آموزش نمونه/فرستنده که پیش‌تر از کارت دسترسی باز می‌شد). */
    onSenderSetup: () -> Unit = {},
    onOpenForm: (com.maymoney.app.domain.model.BankSmsRegistration.Open) -> Unit,
) {
    val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
    if (state.tab == com.maymoney.app.ui.feature.payambank.PayambankTab.PATTERNS && state.patternForm.open) BackHandler { viewModel.setPatternFormOpen(false) }
    if (state.patternForm.pickerOpen) BackHandler { viewModel.setBankPicker(false) }
    if (state.clearConfirm) BackHandler { viewModel.dismissClear() }
    // N31: برگهٔ «افزودن پیامک دستی».
    if (state.manualOpen) BackHandler { viewModel.setManualOpen(false) }
    PayambankScreen(
        state = state,
        onBack = onBack,
        onFilter = viewModel::selectFilter,
        onQuery = viewModel::setQuery,
        onSenderSetup = onSenderSetup,
        // گام ۷: «دریافت از گوشی» (`__hesabnoSyncDeviceBankSms`)؛ پنجرهٔ مجوز در [DeviceSmsEffects].
        onUnwired = { if (it == com.maymoney.app.ui.feature.payambank.PayambankUnwiredAction.FETCH_FROM_PHONE) viewModel.fetchFromPhone() },
        actions = com.maymoney.app.ui.feature.payambank.PayambankActions(
            onTab = viewModel::selectTab,
            onType = viewModel::setType,
            onStatus = viewModel::toggleStatus,
            onDelete = viewModel::delete,
            onRegister = { position -> viewModel.register(position, onOpenForm) },
            onClear = viewModel::requestClear,
            onConfirmClear = viewModel::confirmClear,
            onDismissClear = viewModel::dismissClear,
            onLoadSamples = viewModel::loadSamples,
            onAnalyzerText = viewModel::setAnalyzerText,
            onPaste = { viewModel.paste(runCatching { clipboard.getText()?.text }.getOrNull()) },
            onClearAnalyzer = viewModel::clearAnalyzer,
            onAnalysisType = viewModel::setAnalysisType,
            onAddAnalysis = viewModel::addAnalysis,
            onRegisterAnalysis = { viewModel.registerAnalysis(onOpenForm) },
            onPatternFromAnalyzer = viewModel::patternFromAnalyzer,
            onPatternForm = viewModel::setPatternFormOpen,
            onDraft = viewModel::updateDraft,
            onBankPicker = viewModel::setBankPicker,
            onBankSearch = viewModel::setBankSearch,
            onChooseBank = viewModel::chooseBank,
            onSubmitPattern = viewModel::submitPattern,
            onDeletePattern = viewModel::deletePattern,
            onPickAccount = viewModel::pickAccount,
            onForgetLearned = viewModel::forgetLearned,
            onUnignoreSuffix = viewModel::unignoreSuffix,
            onBankIgnored = viewModel::setBankIgnored,
            // N31: «افزودن پیامک دستی»، فرم تازهٔ الگو و کارت بانک («افزودن شماره»، «ساخت الگو از این نمونه»).
            onManual = viewModel::setManualOpen,
            onPatternText = viewModel::setPatternText,
            onPatternPaste = { viewModel.pastePattern(runCatching { clipboard.getText()?.text }.getOrNull()) },
            onPatternField = viewModel::setPatternField,
            onPatternType = viewModel::setPatternType,
            onPatternDescription = viewModel::setPatternDescription,
            onAddSender = viewModel::addSender,
            onPatternFromLatest = viewModel::patternFromLatest,
        ),
    )
}

@Composable
private fun AccountsHost(viewModel: AccountsViewModel, onClose: () -> Unit) {
    val accountsState by viewModel.state.collectAsState()
    // مثل WebView نوار پایین در این صفحه نیست؛ Back (و دکمهٔ برگشت) به «بیشتر» برمی‌گردد اگر از آن‌جا باز شده
    // بود (مثل WebView)، وگرنه (نوار «طلب و بدهی اشخاص») به خانه.
    val closeAccounts = onClose
    // N12/B189: Back هر لایهٔ باز (منو، فرم، پنجره، صفحه‌کلید، برگهٔ بانک) را پیش از صفحه می‌بندد — handlerهای لایه‌ها فقط وقتی لایه باز است
    // ساخته می‌شوند تا همیشه پس از handler صفحه ثبت شوند و اولویت داشته باشند.
    BackHandler { closeAccounts() }
    if (accountsState.menuKey != null) BackHandler { viewModel.closeMenu() }
    if (accountsState.form != null || accountsState.dialog != null || accountsState.keypad != null || accountsState.bankPicker != null) {
        BackHandler { viewModel.back() }
    }
    AccountsScreen(
        state = accountsState,
        onBack = closeAccounts,
        onTab = viewModel::selectTab,
        onSearch = viewModel::search,
        onToggle = viewModel::toggle,
        onMenu = viewModel::toggleMenu,
        onCloseMenu = viewModel::closeMenu,
        actions = accountActionsOf(viewModel),
    )
}

/** کنش‌های نوشتن «سرفصل حساب‌ها» (صفحه و فرم انتخابگر حساب فرم سند). */
private fun accountActionsOf(viewModel: AccountsViewModel): AccountActions = AccountActions(
    onPin = viewModel::pin,
    onEdit = viewModel::edit,
    onToggleActive = viewModel::toggleActive,
    onDelete = viewModel::delete,
    onAdd = viewModel::add,
    onDialogConfirm = viewModel::dialogConfirm,
    onDialogDismiss = viewModel::dialogDismiss,
    onUndo = viewModel::undo,
    onToastDone = viewModel::toastDone,
    onFormClose = viewModel::closeForm,
    onFormSubmit = viewModel::submit,
    onName = viewModel::setName,
    onDescription = viewModel::setDescription,
    onIconCategory = viewModel::setIconCategory,
    onPicture = viewModel::setPicture,
    onOpenBankPicker = viewModel::openBankPicker,
    onBankSearch = viewModel::bankSearch,
    onBankSelect = viewModel::selectBank,
    onBankPickerClose = viewModel::bankPickerClose,
    onAccountNumber = viewModel::setAccountNumber,
    onTitle = viewModel::setTitle,
    onBranch = viewModel::setBranch,
    onCardNumber = viewModel::setCardNumber,
    onSheba = viewModel::setSheba,
    onOpenKeypad = viewModel::openKeypad,
    onKeypadDigits = viewModel::keypadDigits,
    onKeypadBackspace = viewModel::keypadBackspace,
    onKeypadClear = viewModel::keypadClear,
    onKeypadConfirm = viewModel::keypadConfirm,
    onKeypadClose = viewModel::keypadClose,
)

/**
 * C-4: پنجره‌های کنش چک روی فهرست تراکنش‌ها (دکمه‌های چک کارت بازشده)؛ پس از هر نوشتن موفق فهرست دوباره خوانده می‌شود.
 */
@Composable
private fun ChequeTransactionOverlayHost(viewModel: ChequesViewModel, reload: () -> Unit) {
    val state by viewModel.state.collectAsState()
    LaunchedEffect(state.writeCount) { if (state.writeCount > 0) reload() }
    Box(Modifier.fillMaxSize()) { ChequeOverlays(state, ChequeDialogActions.of(viewModel)) }
}

/**
 * C-3: فرم `wk` که «افزودن …» انتخابگر حساب فرم سند باز می‌کند (روی انتخابگر)؛ Back اول صفحه‌کلید، «انتخاب بانک» و بعد خود
 * فرم را می‌بندد.
 */
@Composable
private fun PickerAccountFormHost(viewModel: AccountsViewModel) {
    val accountsState by viewModel.state.collectAsState()
    if (accountsState.form != null) BackHandler { viewModel.back() }
    AccountFormOverlay(accountsState, accountActionsOf(viewModel))
}

@Composable
private fun NativeMigrationPreviewScreen(
    migrationViewModel: NativeMigrationViewModel,
    onOpenHome: () -> Unit,
    onOpenOnboarding: () -> Unit,
    onOpenLaunchLock: () -> Unit,
    onClose: () -> Unit,
) {
    val migrationState by migrationViewModel.state.collectAsState()
    val today = remember { PersianToday.current() }
    var selectedDate by remember { mutableStateOf(today) }
    var datePickerOpen by remember { mutableStateOf(false) }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MayMoneyTheme(darkTheme = true) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text(
                        text = "حسابداری شخصی",
                        color = MaterialTheme.colorScheme.onBackground,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "پیش‌نمایش آزمایشی Kotlin و Compose",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium,
                    )

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                        ),
                        border = androidx.compose.foundation.BorderStroke(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outline,
                        ),
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Text(
                                text = "پایهٔ رابط Native",
                                color = MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Button(
                        onClick = onOpenHome,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Text(text = "صفحهٔ خانهٔ Native (۵ب)")
                    }
                    // اجرای اول نسخهٔ نصبی (217): تور معرفی و فرم شروع کار روی پایگاه پیش‌نمایش (مثل `?firstRun=1`).
                    Button(
                        onClick = onOpenOnboarding,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Text(text = "اجرای اول: تور معرفی و فرم شروع کار")
                    }
                    // قفل شروع (067): فقط اگر «قفل امنیتی برنامه» در تنظیمات پایه با PIN معتبر روشن باشد.
                    Button(
                        onClick = onOpenLaunchLock,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Text(text = "قفل شروع (اگر در تنظیمات روشن است)")
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "این پیش‌نمایش فقط در نسخهٔ debug در دسترس است. مسیر اصلی برنامه و داده‌های موجود همچنان در WebView باقی مانده‌اند.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                        ),
                        border = androidx.compose.foundation.BorderStroke(
                            width = 1.dp,
                            color = MaterialTheme.colorScheme.outline,
                        ),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = "مرحلهٔ دوم: انتخابگر تاریخ تکی",
                                color = MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "تاریخ انتخاب‌شده: ${JalaliCalendar.toPersianDigits(selectedDate.toStorageString())}",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Button(
                                onClick = { datePickerOpen = true },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                            ) {
                                Text(text = "باز کردن تقویم شمسی")
                            }
                        }
                    }

                    NativeMigrationScreen(
                        state = migrationState,
                        onMigrate = { migrationViewModel.migrate() },
                        onForceMigrate = { migrationViewModel.migrate(force = true) },
                        onClear = migrationViewModel::clearNativeData,
                    )

                    Button(
                        onClick = onOpenHome,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Text(text = "صفحهٔ خانهٔ Native (۵ب)")
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Button(
                        onClick = onClose,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                    ) {
                        Text(text = "بستن پیش‌نمایش")
                    }
                }
                if (datePickerOpen) {
                    JalaliDatePickerSheet(
                        value = selectedDate,
                        today = today,
                        onDateSelected = { selectedDate = it },
                        onDismiss = { datePickerOpen = false },
                    )
                }
            }
        }
    }
}

/**
 * فاز C (C-4b): کنش‌های روش «چک صیادی» فرم سند. بیرون از لامبدای `setContent` تا بدنهٔ آن از سقف ۶۴KB متد JVM نگذرد
 * («Method too large»، مثل C-3).
 */
private fun com.maymoney.app.ui.feature.addtransaction.DocumentFormActions.withCheck(
    vm: com.maymoney.app.ui.feature.addtransaction.AddTransactionViewModel,
) = copy(
    onMethod = vm::setMethod,
    onDuePrevious = { vm.dueShift(-1) },
    onDueNext = { vm.dueShift(1) },
    onDuePicker = vm::openDuePicker,
    onQuickDue = vm::quickDue,
    onCheckNumber = vm::setCheckNumber,
    onSayadiId = vm::setSayadiId,
    onIssuerBank = vm::setIssuerBank,
    onCheckBank = { vm.openPicker(4) },
)

/** فاز C (C-5/C-5b): دکمه‌های کارت/ردیف صفحهٔ وام‌ها (بیرون `setContent` تا متد بیش از ۶۴KB نشود). */
private fun loanActionOf(vm: LoansViewModel): (LoanUnwiredAction, Int) -> Unit = { action, position ->
    when (action) {
        LoanUnwiredAction.PAY -> vm.openPay(position)
        LoanUnwiredAction.CANCEL_PAYMENT -> vm.openCancel(position)
        LoanUnwiredAction.LOTTERY_RECEIVED -> vm.openLottery(position)
        LoanUnwiredAction.DELETE -> vm.openDelete(position)
        LoanUnwiredAction.EDIT -> vm.requestEdit(position)
        // C-5b: «ثبت وام جدید» / «ثبت قسط جدید» و «ثبت اولین …» ⇒ فرم `_q`.
        LoanUnwiredAction.ADD -> vm.openAdd()
        LoanUnwiredAction.ADD_FIRST -> vm.openAddFirst()
    }
}

/** C-7: کنش دکمه‌های صفحهٔ دوره‌ای و میانبرها با جای قلم. */
private fun recurringActionOf(vm: RecurringViewModel): (RecurringAction, Int) -> Unit = { action, position ->
    when (action) {
        RecurringAction.ADD_RULE -> vm.openNewRule()
        RecurringAction.EDIT_RULE -> vm.openEditRule(position)
        RecurringAction.TOGGLE_RULE -> vm.toggleRule(position)
        RecurringAction.DELETE_RULE -> vm.deleteRule(position)
        RecurringAction.REGISTER -> vm.registerRule(position)
        RecurringAction.ADD_SHORTCUT -> vm.openNewShortcut()
        RecurringAction.EDIT_SHORTCUT -> vm.openEditShortcut(position)
        RecurringAction.TOGGLE_SHORTCUT -> vm.toggleShortcut(position)
        RecurringAction.MOVE_UP -> vm.moveShortcut(position, -1)
        RecurringAction.MOVE_DOWN -> vm.moveShortcut(position, 1)
        RecurringAction.DELETE_SHORTCUT -> vm.askDeleteShortcut(position)
    }
}

/** C-7: میزبان صفحهٔ دوره‌ای بیرون از بدنهٔ setContent («Method too large»). */
@Composable
private fun RecurringHost(vm: RecurringViewModel, state: RecurringUiState, onBack: () -> Unit) {
    RecurringScreen(
        state = state,
        onBack = onBack,
        onTab = vm::selectTab,
        onFilter = vm::selectFilter,
        onAction = recurringActionOf(vm),
        dialogs = RecurringDialogActions.of(vm),
        onMoveShortcut = vm::moveShortcutTo,
    )
}

/** C-7b: میزبان صفحهٔ «مدیریت پروژه و خانواده» بیرون از بدنهٔ setContent («Method too large»). */
@Composable
private fun ProjectFamilyHost(vm: ProjectFamilyViewModel, state: ProjectFamilyUiState, onBack: () -> Unit) {
    ProjectFamilyScreen(
        state = state,
        onBack = onBack,
        onTab = vm::selectTab,
        onAction = vm::onAction,
        onFormName = vm::formName,
        onFormDescription = vm::formDescription,
        onFormIcon = vm::formIcon,
        onFormClose = vm::closeForm,
        onFormSave = vm::saveForm,
    )
}

/** C-8: میزبان «تنظیمات پایه» و پنجره‌های نوشتنی بیرون از بدنهٔ setContent («Method too large»). */
@Composable
private fun SettingsHost(vm: SettingsViewModel, state: SettingsUiState, onBack: () -> Unit, homeWidgets: HomeWidgetsViewModel) {
    val context = androidx.compose.ui.platform.LocalContext.current
    SettingsScreen(
        state = state,
        onBack = onBack,
        // فاز C (C-8b): «تنظیمات صفحه اول» پنجرهٔ `jk` را باز می‌کند (پیام‌ها سراسری).
        onAction = { action -> if (action == SettingsAction.HOME_WIDGETS) homeWidgets.open(HomeWidgetsOrigin.SETTINGS) else vm.onAction(action) },
        securityActions = SecurityDialogActions(
            onLock = vm::securityLock,
            onPin = vm::securityPin,
            onConfirm = vm::securityConfirm,
            onPinEye = vm::securityPinEye,
            onConfirmEye = vm::securityConfirmEye,
            onBiometric = vm::securityBiometric,
            onSave = vm::securitySave,
            onClose = vm::closeDialog,
            onAutoLock = vm::securityAutoLock,
        ),
        notificationsActions = NotificationsDialogActions(
            onTab = vm::notificationsTab,
            onReminder = vm::reminder,
            // `input type=time`: انتخابگر ساعت سیستم (۲۴ ساعته) مثل WebView اندروید.
            onTime = {
                val (h, m) = vm.reminderTimeParts()
                android.app.TimePickerDialog(context, { _, hour, minute -> vm.reminderTime(hour, minute) }, h, m, true).show()
            },
            onSave = vm::saveNotifications,
            onPickDays = vm::pickDays,
            onConfirmDays = vm::confirmDays,
            onClose = vm::closeDialog,
        ),
        numberFormatActions = NumberFormatDialogActions(
            onPick = vm::pickNumberFormat,
            onSave = vm::saveNumberFormat,
            onClose = vm::closeDialog,
        ),
    )
}

/**
 * فاز C (C-8b): پنجرهٔ «تنظیمات صفحه اول» (Back بی ذخیره می‌بندد)، پیام‌های سراسری خانه و پنجره (به [onToast])، پیام محلی خانه
 * (`W`، ۲٫۵ ثانیه، فقط روی خانه) و خواندن دوبارهٔ خانه پس از ذخیره. بیرون از `setContent` به‌خاطر سقف اندازهٔ متد.
 */
@Composable
private fun HomeWidgetsHost(vm: HomeWidgetsViewModel, home: HomeViewModel, showHomeToast: Boolean, onToast: (TransactionToastUi) -> Unit) {
    val state by vm.state.collectAsState()
    val homeState by home.state.collectAsState()
    LaunchedEffect(state.toast?.id, state.homeToast?.id) {
        state.toast?.let(onToast)
        state.homeToast?.let(home::showToast)
        if (state.toast != null || state.homeToast != null) vm.consumeToast()
    }
    LaunchedEffect(homeState.toast?.id) {
        homeState.toast?.let { onToast(it); home.consumeToast() }
    }
    LaunchedEffect(state.saved) { if (state.saved > 0) home.refresh() }
    state.dialog?.let { ui ->
        BackHandler { vm.close() }
        HomeWidgetsDialog(
            ui = ui,
            themeRaw = state.themeRaw,
            actions = HomeWidgetsActions(
                onUp = vm::up,
                onDown = vm::down,
                onRemove = vm::remove,
                onAdd = vm::add,
                onDragStart = vm::dragStart,
                onDragOver = vm::dragOver,
                onDragEnd = vm::dragEnd,
                onReset = vm::reset,
                onSave = vm::save,
                onClose = vm::close,
            ),
        )
    }
    val homeToast = homeState.homeToast
    if (homeToast != null) {
        LaunchedEffect(homeToast.id) {
            kotlinx.coroutines.delay(HomeToastUi.DURATION_MS)
            home.consumeHomeToast(homeToast.id)
        }
        // N11/B188: کشیدن افقی یا رو به پایین پیام محلی خانه را پیش از ۲٫۵ ثانیه می‌بندد.
        if (showHomeToast || state.dialog != null) HomeToast(homeToast, homeState.themeRaw, onDismiss = { home.consumeHomeToast(homeToast.id) })
    }
}

/**
 * «سال مالی و دوره‌ها» (بند ۶-۲ + فاز C، C-9). «‹» و Back سیستم به «بیشتر»؛ Back اول انتخابگر بازه، پنجرهٔ دوره/تأیید/بستن دستی، سپس
 * لایهٔ تراز/اختتامیه/آرشیو و جزئیات را می‌بندد. «ثبت دوره مالی»، بستن اتوماتیک/دستی و بازگشایی (بخش ۲، تصمیم مالک ۲۰۲۶-۱۲-۲۹) فقط در
 * پایگاه پیش‌نمایش. پیام کوتاه سراسری ۸۸dp بالای لبهٔ پایین.
 */
@Composable
private fun FiscalYearsHost(vm: FiscalYearsViewModel, onBack: () -> Unit) {
    val state by vm.state.collectAsState()
    BackHandler {
        when {
            state.picker != null -> vm.rangeCancel()
            state.newPeriod != null -> vm.closeNewPeriod()
            state.reopen != null -> vm.closeReopen()
            state.manual != null -> vm.closeManual()
            state.autoClose != null -> vm.closeAutoClose()
            state.overlay != FiscalOverlay.NONE -> vm.closeOverlay()
            state.selected != null -> vm.closeDetail()
            else -> onBack()
        }
    }
    Box(Modifier.fillMaxSize()) {
        FiscalYearsScreen(
            state = state,
            onBack = onBack,
            onSelect = vm::selectPeriod,
            onCloseDetail = vm::closeDetail,
            onOpenTrial = vm::openTrial,
            onTrialTab = vm::selectTrialTab,
            onTrialQuery = vm::setTrialQuery,
            onOpenClosing = vm::openClosing,
            onOpenArchive = vm::openArchive,
            onArchiveQuery = vm::setArchiveQuery,
            onCloseOverlay = vm::closeOverlay,
            dialogs = FiscalDialogActions(
                onNewPeriod = vm::openNewPeriod,
                onTitle = vm::setNewPeriodTitle,
                onNotes = vm::setNewPeriodNotes,
                onOpenRange = vm::openRange,
                onSubmitNewPeriod = vm::submitNewPeriod,
                onCloseNewPeriod = vm::closeNewPeriod,
                onRangeStep = vm::rangeStep,
                onRangePrevious = vm::rangePrevious,
                onRangeNext = vm::rangeNext,
                onRangeDay = vm::rangeDay,
                onRangeToday = vm::rangeToday,
                onRangeMonthStart = vm::rangeMonthStart,
                onRangeYearStart = vm::rangeYearStart,
                onRangeConfirm = vm::rangeConfirm,
                onRangeCancel = vm::rangeCancel,
                onAutoClose = vm::openAutoClose,
                onAutoConfirmed = vm::setAutoConfirmed,
                onCloseAutoClose = vm::closeAutoClose,
                onReopen = vm::openReopen,
                onCloseReopen = vm::closeReopen,
                onAutoConfirm = vm::confirmAutoClose,
                onReopenConfirm = vm::confirmReopen,
                onManual = vm::openManual,
                onCloseManual = vm::closeManual,
                onManualPrevious = vm::manualPrevious,
                onManualNext = vm::manualNext,
                onManualClosingDate = vm::setManualClosingDate,
                onManualNotes = vm::setManualNotes,
                onManualDestination = vm::setManualDestination,
                onManualTitle = vm::setManualTitle,
                onManualRange = vm::openManualRange,
                onManualSubmit = vm::submitManual,
            ),
        )
        state.toast?.let { TransactionToast(it, onUndo = {}, onDone = vm::consumeToast, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 88.dp)) }
    }
}

/** نمونهٔ حرکت: کلید صفحهٔ فعال برای AnimatedContent (گزارش پیشرفتهٔ باز درون «گزارش‌ها» صفحهٔ جداست). */
private data class ScreenKey(val screen: Int, val advanced: String?)

/** B232: کلید حافظهٔ صفحه (زبانه/صفحه + گزارش پیشرفتهٔ باز). */
private fun routeKey(screen: Int, advanced: String?): String = "route/" + screen + "/" + advanced.orEmpty()

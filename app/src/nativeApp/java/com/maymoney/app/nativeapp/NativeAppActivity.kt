package com.maymoney.app.nativeapp

import androidx.lifecycle.lifecycleScope
import com.maymoney.app.di.AppContainer
import com.maymoney.app.domain.model.SmsNotice
import com.maymoney.app.nativepreview.NativeMigrationPreviewActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * نسخهٔ نصبی مالک (تصمیم مالک ۲۰۲۶-۱۲-۲۹ ساعت ۱۳:۴۰؛ build type `nativeApp`، شناسهٔ `com.maymoney.app`): launcher برنامه.
 *
 * همان میزبان Native پیش‌نمایش debug (همهٔ صفحه‌ها و نوشتن‌های فاز C) را اجرا می‌کند، با این تفاوت‌ها: مستقیم با خانهٔ Native
 * باز می‌شود، داده را دائمی در `maymoney.db` (`AppContainer.forInstalledApp`) نگه می‌دارد و هرگز منوی آزمایشی (مهاجرت از
 * WebView / پاک کردن دادهٔ Native) را نشان نمی‌دهد. اجرای اول: دادهٔ پیش‌فرض نصب تازهٔ WebView (`assets/native/first-run-seed.json`،
 * تصمیم مالک ۱۳:۵۵) یک بار روی پایگاه خالی. هیچ دادهٔ WebView خوانده نمی‌شود و همیشه ریال. کد WebView (MainActivity)
 * دست‌نخورده در برنامه می‌ماند اما launcher نیست. این فاز D نیست: مهاجرت و حذف WebView شروع نشده‌اند.
 */
class NativeAppActivity : NativeMigrationPreviewActivity() {
    override val installedAppEntry: Boolean get() = true

    /** کار یادآورها روی IO، مستقل از چرخهٔ Activity (زمان‌بندی کوتاه است و نباید با بسته شدن صفحه نیمه‌کاره بماند). */
    private val reminderScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var container: AppContainer? = null

    /** N20: «ورود با گوگل» (پنجرهٔ حساب/رضایت به همین Activity وصل است). */
    override fun googleAccountGateway() = GoogleAccountLink.get(this).also { it.attach(this) }

    /** N30: به‌روزرسان درون برنامه (GitHub Releases + PackageInstaller). */
    override fun updateGateway(): com.maymoney.app.domain.repository.UpdateGateway = AppUpdater.get(this)

    override fun onDestroy() {
        GoogleAccountLink.get(this).detach(this)
        super.onDestroy()
    }

    /** گیرندهٔ یادآورها وقتی برنامه باز است همین ظرف (همان پایگاه و همان صندوق اعلان‌ها) را به کار می‌برد. */
    override fun onContainerReady(container: AppContainer) {
        this.container = container
        ReminderAlarms.register(container)
        // B199: پشتیبان خودکار روزانه (کار دوره‌ای WorkManager؛ KEEP).
        AutoBackupWorker.schedule(applicationContext)
        // N20: بارگذاری خودکار پشتیبان ابری چند ثانیه پس از هر تغییر (فقط با حساب گوگل پیوندشده).
        CloudAutoSync.install(applicationContext, container)
        // N30: بررسی روزانهٔ نسخهٔ تازه (WorkManager، با شبکه؛ KEEP).
        UpdateWorker.schedule(applicationContext)
        // B219: خواندن ۱۵ دقیقه‌ای صندوق پیامک (KEEP).
        SmsScanWorker.schedule(applicationContext)
        collectSmsCaptureEvents()
    }

    /**
     * گام ۷ ⇒ B175 (۲۰۲۶-۱۲-۳۰): گیرندهٔ زندهٔ `SMS_RECEIVED` (ثبت در `onResume`، لغو در `onPause`، مثل `MainActivity`) برداشته شد؛
     * گیرندهٔ manifest [BankSmsReceiver] هم با برنامهٔ باز و هم بسته پیامک را می‌گیرد (دو گیرنده یک پیامک را دو بار پردازش می‌کردند).
     * نتیجه‌اش برای صفحهٔ باز از [SmsCaptureEvents] به همان جریان [deviceSmsResults] می‌رود (پیام‌بانک و کارت خانه تازه می‌شوند).
     */
    private fun collectSmsCaptureEvents() {
        lifecycleScope.launch { SmsCaptureEvents.results.collect { deviceSmsResults.emit(it) } }
    }

    /** اعلان سیستمی پیامک بانکی تازه با شناسهٔ ردیف «مرکز اعلان‌ها» (`showNotificationWithTarget(title, bank, "sms:<id>")`). */
    override fun postSmsNotices(notices: List<SmsNotice>) {
        notices.forEach { ReminderAlarms.show(applicationContext, it.title, it.body, it.target, it.nativeId) }
    }

    /** باز شدن/بازگشت (`onResume` WebView ⇒ `scheduleInactivityReminder` و 218): آخرین ورود، هشدار چهار روزه و روزانه. */
    override fun onResume() {
        super.onResume()
        reminderScope.launch { runCatching { ReminderAlarms.onAppOpened(applicationContext) }.onFailure { logFailure("onAppOpened", it) } }
        // B199: پشتیبان جایگزین هنگام باز شدن اگر ۲۴ ساعت از آخرین پشتیبان خودکار گذشته (کار روزانه اجرا نشده)؛ هرگز روی رشتهٔ اصلی.
        reminderScope.launch { AutoBackupWorker.onAppOpened(applicationContext) }
        // B220: پیامک‌هایی که گیرنده از دست داد با باز شدن برنامه (همان درگاه و یکتایی؛ بی READ_SMS هیچ).
        reminderScope.launch { runCatching { SmsCaptureGate.scanInbox(applicationContext, "app-open") }.onFailure { android.util.Log.e("MyMoneySms", "inbox scan on open failed", it) } }
        // N20: تغییر در صف (آفلاین/بسته شدن برنامه) ⇒ بارگذاری وقتی شبکه هست.
        container?.let { CloudAutoSync.onAppOpened(applicationContext, it) }
    }

    /** ترک برنامه: هشدار روزانه از آخرین دادهٔ ثبت‌شده (WebView هر بار ذخیرهٔ برنامهٔ مالی را دوباره زمان‌بندی می‌کرد). */
    override fun onStop() {
        super.onStop()
        reminderScope.launch { runCatching { ReminderAlarms.scheduleDaily(applicationContext) }.onFailure { logFailure("scheduleDaily", it) } }
        // B233: خلاصهٔ «اعلان اول» گیرندهٔ پیامک با حساب‌ها/نادیده‌ها/فرستنده‌ها/دسترسی‌های تازهٔ همین نشست (فایل کوچک بی Room).
        reminderScope.launch { SmsCaptureGate.refreshQuickProfile(applicationContext) }
    }

    private fun logFailure(step: String, e: Throwable) = android.util.Log.e("MyMoneyReminders", "reminder $step failed", e)

    /** فایل seed همراه APK (CI وجودش را بررسی می‌کند)؛ نبودنش بی‌صدا بلعیده نمی‌شود و در Logcat ثبت می‌شود. */
    override fun firstRunSeedJson(): String? =
        runCatching { assets.open(FIRST_RUN_SEED_ASSET).bufferedReader(Charsets.UTF_8).use { it.readText() } }
            .onFailure { android.util.Log.e("MyMoneyFirstRun", "first-run seed asset $FIRST_RUN_SEED_ASSET is unreadable", it) }
            .getOrNull()

    private companion object {
        const val FIRST_RUN_SEED_ASSET = "native/first-run-seed.json"
    }
}

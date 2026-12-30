package com.maymoney.app.nativeapp

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.provider.Telephony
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

    /** گیرندهٔ یادآورها وقتی برنامه باز است همین ظرف (همان پایگاه و همان صندوق اعلان‌ها) را به کار می‌برد. */
    override fun onContainerReady(container: AppContainer) {
        this.container = container
        ReminderAlarms.register(container)
    }

    /**
     * گام ۷: دریافت زندهٔ پیامک بانکی وقتی برنامه باز است (گیرندهٔ `smsReceiver` در `MainActivity`: ثبت در `onResume` با هر دو مجوز،
     * لغو در `onPause`؛ پیامک‌های رسیده وقتی برنامه بسته است مثل WebView فقط با «دریافت از گوشی» خوانده می‌شوند).
     */
    private val smsReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent?) {
            if (intent?.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
            val parts = runCatching { Telephony.Sms.Intents.getMessagesFromIntent(intent) }.getOrNull().orEmpty().filterNotNull()
            if (parts.isEmpty()) return
            val sender = parts.firstNotNullOfOrNull { it.originatingAddress }.orEmpty()
            val body = parts.joinToString("") { it.messageBody.orEmpty() }.trim()
            val ts = parts.lastOrNull { it.timestampMillis > 0 }?.timestampMillis ?: System.currentTimeMillis()
            val c = container ?: return
            lifecycleScope.launch {
                runCatching { c.deviceSms.received(sender, body, ts) }.onSuccess { deviceSmsResults.emit(it) }
                    .onFailure { android.util.Log.e("MyMoneySms", "incoming bank sms failed", it) }
            }
        }
    }
    private var smsReceiverRegistered = false

    private fun registerSmsReceiverIfPermitted() {
        val c = container ?: return
        if (smsReceiverRegistered || !c.deviceSms.canReceiveLive()) return
        runCatching {
            val filter = IntentFilter(Telephony.Sms.Intents.SMS_RECEIVED_ACTION)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) registerReceiver(smsReceiver, filter, Context.RECEIVER_EXPORTED)
            else registerReceiver(smsReceiver, filter)
            smsReceiverRegistered = true
        }
    }

    override fun onPause() {
        if (smsReceiverRegistered) {
            runCatching { unregisterReceiver(smsReceiver) }
            smsReceiverRegistered = false
        }
        super.onPause()
    }

    /** اعلان سیستمی پیامک بانکی تازه با شناسهٔ ردیف «مرکز اعلان‌ها» (`showNotificationWithTarget(title, bank, "sms:<id>")`). */
    override fun postSmsNotices(notices: List<SmsNotice>) {
        notices.forEach { ReminderAlarms.show(applicationContext, it.title, it.body, it.target, it.nativeId) }
    }

    /** باز شدن/بازگشت (`onResume` WebView ⇒ `scheduleInactivityReminder` و 218): آخرین ورود، هشدار چهار روزه و روزانه. */
    override fun onResume() {
        super.onResume()
        registerSmsReceiverIfPermitted()
        reminderScope.launch { runCatching { ReminderAlarms.onAppOpened(applicationContext) }.onFailure { logFailure("onAppOpened", it) } }
    }

    /** ترک برنامه: هشدار روزانه از آخرین دادهٔ ثبت‌شده (WebView هر بار ذخیرهٔ برنامهٔ مالی را دوباره زمان‌بندی می‌کرد). */
    override fun onStop() {
        super.onStop()
        reminderScope.launch { runCatching { ReminderAlarms.scheduleDaily(applicationContext) }.onFailure { logFailure("scheduleDaily", it) } }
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

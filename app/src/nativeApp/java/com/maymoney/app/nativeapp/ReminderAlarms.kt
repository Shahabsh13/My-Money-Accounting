package com.maymoney.app.nativeapp

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import com.maymoney.app.R
import com.maymoney.app.di.AppContainer
import com.maymoney.app.domain.model.DevicePreferenceKey
import com.maymoney.app.domain.repository.DevicePreferenceRepository
import com.maymoney.app.domain.usecase.reminders.ReminderRules
import com.maymoney.app.nativepreview.NotificationExtras
import java.time.ZoneId
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * یادآورهای زمان‌بندی‌شدهٔ نسخهٔ نصبی (برگردان `MainActivity.scheduleDailyReminder`/`deliverFinancialReminders`/
 * `scheduleInactivityAlarmAt`/`postStaticNotification` WebView؛ قاعده‌ها در `ReminderRules`/`RemindersUseCase`):
 * - هشدار روزانه در ساعت یادآور با **`setExactAndAllowWhileIdle`** (B217، ۲۰۲۷-۰۱-۰۱: پیش‌تر `setAndAllowWhileIdle` نادقیق مثل WebView بود و
 *   اندروید در Doze/ذخیرهٔ باتری آن را تا ساعت‌ها عقب می‌انداخت — روی همهٔ گوشی‌ها). مجوز: `USE_EXACT_ALARM` (API 33+) و
 *   `SCHEDULE_EXACT_ALARM` (تا API 32)؛ اگر `canScheduleExactAlarms()` نه بگوید (یا SecurityException) همان هشدار نادقیق ([exactAllowed])؛
 *   هنگام هشدار اعلان‌ها از **دادهٔ همان لحظهٔ پایگاه** ساخته می‌شوند (WebView برنامه را هر ثانیه از
 *   localStorage در SharedPreferences کپی می‌کرد).
 * - هشدار چهار روز بی ورود از آخرین باز شدن برنامه.
 * - اعلان: کانال «یادآوری‌ها و اعلان‌های مالی» (همان شناسهٔ WebView)، لمس ⇒ launcher با مقصد ([NotificationExtras.TARGET]) و شناسهٔ اعلان
 *   ([NotificationExtras.ID]) تا برنامه صفحهٔ چک‌ها/وام‌ها/خانه را باز و اعلان صندوق را خوانده کند؛ هر اعلان فرستاده در صندوق «مرکز اعلان‌ها».
 * - اندروید ۱۳+: بی `POST_NOTIFICATIONS` چیزی فرستاده نمی‌شود (مثل `postStaticNotification`)؛ درخواست مجوز همان پنجره‌های موجود
 *   («اعلان‌ها» تنظیمات پایه، «مدیریت دسترسی‌ها»، گام دسترسی‌های اجرای اول).
 * فقط نسخهٔ نصبی (`installedAppEntry`) زمان‌بندی می‌کند و گیرنده فقط در manifest آن ثبت است؛ پیش‌نمایش debug هیچ هشداری نمی‌گذارد.
 */
internal object ReminderAlarms {
    const val ACTION_DAILY = "com.maymoney.app.native.ACTION_DAILY_REMINDER"
    const val ACTION_INACTIVITY = "com.maymoney.app.native.ACTION_INACTIVITY_REMINDER"
    private const val CHANNEL_ID = "hesabno_reminders_channel"
    private const val KEY_LAST_OPEN = DevicePreferenceKey.LAST_APP_OPEN
    private const val KEY_DELIVERED_DAY = DevicePreferenceKey.DELIVERED_DAY
    private const val KEY_DELIVERED_IDS = DevicePreferenceKey.DELIVERED_IDS
    private const val REQUEST_DAILY = 5020
    private const val REQUEST_INACTIVITY = 5004

    @Volatile private var shared: AppContainer? = null

    /** کار دیرهنگام ابری (B218) بیرون از مسیر حیاتی گیرنده‌ها؛ تا زندگی فرایند. */
    private val deferredScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /**
     * ظرف برنامه برای گیرنده‌ها و کارها (همان نمونهٔ Activity وقتی برنامه باز است؛ وگرنه یک نمونهٔ تازه روی `maymoney.db`).
     * **B218 (۲۰۲۷-۰۱-۰۱):** فقط پایگاه و use caseهای lazy — هیچ گوگل/درایو/شبکه‌ای. پیش‌تر ساختن این ظرف با برنامهٔ بسته
     * `GoogleAccountLink` و `CloudAutoSync.install` را هم پیش از پردازش پیامک اجرا می‌کرد و گیرندهٔ پیامک در مهلت ۸ ثانیه‌اش
     * (با شبکه/VPN کند) بی‌صدا اعلان را از دست می‌داد. همگام‌سازی ابری فقط با [cloudContainer] (کار `CloudSyncWorker`) یا پس از کار
     * اصلی با [deferCloud].
     */
    fun container(context: Context): AppContainer =
        shared ?: synchronized(this) {
            shared ?: AppContainer.forInstalledApp(context.applicationContext).also { shared = it }
        }

    /** N20: همان ظرف با «ورود با گوگل» بی‌صدا و صف بارگذاری خودکار (فقط برای کار همگام‌سازی، هرگز در گیرنده‌ها). */
    fun cloudContainer(context: Context): AppContainer = container(context).also { attachCloud(context, it) }

    private fun attachCloud(context: Context, c: AppContainer) {
        if (c.cloudGateway == null) c.cloudGateway = GoogleAccountLink.get(context.applicationContext)
        CloudAutoSync.install(context.applicationContext, c)
    }

    /**
     * B218: پس از کار اصلی گیرنده/یادآور (اعلان فرستاده شد)، بی انتظار: صف بارگذاری خودکار نصب و اگر [changed] دادهٔ کاربر عوض شد در صف
     * ثبت می‌شود (تغییرِ پیش از نصب ناظر Room دیده نمی‌شد). هرگز مسیر اعلان را نگه نمی‌دارد.
     */
    fun deferCloud(context: Context, changed: Boolean) {
        val app = context.applicationContext
        deferredScope.launch {
            runCatching {
                val c = container(app)
                attachCloud(app, c)
                if (changed) CloudAutoSync.noteChange(app, c)
            }.onFailure { android.util.Log.w("MyMoneyCloudSync", "deferred cloud setup failed", it) }
        }
    }

    fun register(container: AppContainer) { shared = container }

    /** B233: ظرف برنامه در همین فرایند ساخته شده است (برنامه باز است یا گیرنده/کاری پیش‌تر اجرا شد) ⇒ شروع گرم. */
    fun isWarm(): Boolean = shared != null

    /** فاز D (D-1): حالت یادآورها در `device_preferences` پایگاه Native (پیش‌تر SharedPreferences `maymoney_native_reminders`). */
    private fun prefs(context: Context): DevicePreferenceRepository = container(context).devicePreferences

    private fun lastOpen(context: Context): Long = prefs(context).get(KEY_LAST_OPEN)?.toLongOrNull() ?: 0L

    private fun zone(): ZoneId = ZoneId.systemDefault()

    /** باز شدن/بازگشت به برنامه: ثبت آخرین ورود، هشدار چهار روزه از اکنون و هشدار روزانه (`scheduleInactivityReminder` + 218). */
    suspend fun onAppOpened(context: Context) {
        val now = System.currentTimeMillis()
        prefs(context).put(mapOf(KEY_LAST_OPEN to now.toString()))
        setAlarm(context, ACTION_INACTIVITY, REQUEST_INACTIVITY, now + ReminderRules.INACTIVITY_THRESHOLD_MS)
        scheduleDaily(context)
    }

    /** هشدار روزانهٔ بعدی از تنظیم‌ها و دادهٔ فعلی (یا لغو آن وقتی نه یادآور روزانه روشن است و نه قلم مالی هست). */
    suspend fun scheduleDaily(context: Context) {
        val next = container(context).reminders.nextAlarm(System.currentTimeMillis(), zone())
        if (next == null) cancel(context, ACTION_DAILY, REQUEST_DAILY) else setAlarm(context, ACTION_DAILY, REQUEST_DAILY, next)
    }

    /** هشدار روزانه رسید: یادآور روزانه و اقلام مالی موعددار (هر قلم یک بار در روز)، سپس هشدار فردا. */
    suspend fun fireDaily(context: Context) {
        val use = container(context).reminders
        val now = System.currentTimeMillis()
        val today = ReminderRules.today(now, zone())
        val p = prefs(context)
        val delivered = if (p.get(KEY_DELIVERED_DAY)?.toLongOrNull() == today) DevicePreferenceKey.splitSet(p.get(KEY_DELIVERED_IDS)).toMutableSet() else mutableSetOf()
        for (notice in use.due(today, delivered)) {
            if (post(context, notice) && notice.entryId != null) {
                delivered += notice.entryId!!
                p.put(mapOf(KEY_DELIVERED_DAY to today.toString(), KEY_DELIVERED_IDS to DevicePreferenceKey.joinSet(delivered)))
            }
        }
        scheduleDaily(context)
    }

    /** هشدار چهار روزه یا روشن شدن گوشی ([boot]). */
    suspend fun inactivity(context: Context, boot: Boolean) {
        val lastOpen = lastOpen(context)
        val allowed = container(context).reminders.notificationsAllowed()
        val step = ReminderRules.inactivity(lastOpen, System.currentTimeMillis(), boot, allowed)
        step.rescheduleAt?.let { setAlarm(context, ACTION_INACTIVITY, REQUEST_INACTIVITY, it) }
        if (step.post) post(context, ReminderRules.Notice(ReminderRules.INACTIVITY_TITLE, ReminderRules.INACTIVITY_BODY, ReminderRules.TARGET_HOME))
    }

    /** تغییر ساعت یا به‌روزرسانی برنامه: هشدار چهار روزه تا موعدش دوباره گذاشته می‌شود (بی اعلان؛ موعد گذشته ⇒ هیچ). */
    fun rescheduleInactivity(context: Context) {
        val lastOpen = lastOpen(context)
        val target = lastOpen + ReminderRules.INACTIVITY_THRESHOLD_MS
        if (lastOpen > 0L && target > System.currentTimeMillis()) setAlarm(context, ACTION_INACTIVITY, REQUEST_INACTIVITY, target)
    }

    private fun pending(context: Context, action: String, request: Int): PendingIntent =
        PendingIntent.getBroadcast(
            context, request, Intent(context, ReminderReceiver::class.java).setAction(action),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    /** B217: هشدار دقیق وقتی اندروید اجازه می‌دهد (زیر API 31 همیشه؛ API 31+ با `canScheduleExactAlarms()`). */
    fun exactAllowed(alarms: AlarmManager): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        return runCatching { alarms.canScheduleExactAlarms() }.getOrDefault(false)
    }

    private fun setAlarm(context: Context, action: String, request: Int, at: Long) {
        val alarms = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pi = pending(context, action, request)
        val exact = exactAllowed(alarms) &&
            runCatching { alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi) }
                .onFailure { android.util.Log.w("MyMoneyReminders", "exact alarm refused; falling back to inexact", it) }
                .isSuccess
        if (!exact) runCatching { alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi) }
    }

    private fun cancel(context: Context, action: String, request: Int) {
        val alarms = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        runCatching { alarms.cancel(pending(context, action, request)) }
    }

    private fun ensureChannel(nm: NotificationManager) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(CHANNEL_ID, "یادآوری‌ها و اعلان‌های مالی", NotificationManager.IMPORTANCE_HIGH)
        channel.description = "یادآور روزانه ثبت هزینه و یادآور ۴ روز عدم ورود به برنامه"
        nm.createNotificationChannel(channel)
    }

    /** `postStaticNotification`: اعلان سیستمی و ثبت در صندوق؛ false ⇒ فرستاده نشد (بی مجوز یا خطا). */
    suspend fun post(context: Context, notice: ReminderRules.Notice): Boolean {
        val id = UUID.randomUUID().toString()
        val ok = show(context, notice.title, notice.body, notice.target, id)
        if (ok) runCatching { container(context).reminders.record(notice, System.currentTimeMillis(), id) }
        return ok
    }

    /**
     * فقط اعلان سیستمی با شناسهٔ [id] (لمس ⇒ launcher با مقصد [target] و همان شناسه). ردیف صندوق را فرستنده ثبت می‌کند (یادآورها
     * پس از فرستادن، پیامک بانکی پیش از آن مثل `HnNotificationCenter.add` در WebView). اندروید ۱۳+ بی `POST_NOTIFICATIONS` ⇒ false.
     */
    fun show(context: Context, title: String, body: String, target: String, id: String): Boolean {
        if (Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) return false
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return false
        return runCatching {
            ensureChannel(nm)
            val open = (context.packageManager.getLaunchIntentForPackage(context.packageName) ?: Intent()).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(NotificationExtras.TARGET, target)
                putExtra(NotificationExtras.ID, id)
                data = Uri.parse("maymoney://notification/$id")
            }
            val request = when (target) { ReminderRules.TARGET_CHECKS -> 1002; ReminderRules.TARGET_LOANS -> 1003; else -> 1001 }
            val pi = PendingIntent.getActivity(context, request, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            @Suppress("DEPRECATION")
            val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) Notification.Builder(context, CHANNEL_ID) else Notification.Builder(context)
            val n = builder
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(Notification.BigTextStyle().bigText(body))
                .setAutoCancel(true)
                .setContentIntent(pi)
                .build()
            nm.notify(id.hashCode() and 0x7FFFFFFF, n)
        }.isSuccess
    }
}

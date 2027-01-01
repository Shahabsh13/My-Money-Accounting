package com.maymoney.app.nativeapp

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
import com.maymoney.app.domain.model.SmsNotice
import com.maymoney.app.domain.usecase.payambank.SmsCaptureRules
import com.maymoney.app.domain.usecase.payambank.SmsInboxScanRules
import com.maymoney.app.domain.usecase.reminders.ReminderRules
import com.maymoney.app.nativepreview.NotificationExtras

/**
 * B178/B179: اعلان سیستمی پیامک بانکی رسیده با برنامهٔ بسته (رفتار تازه):
 * - پیامک پذیرفته ([SmsNotice.capture]): کانال «پیامک‌های بانکی»، عنوان «بانک — برداشت/واریز مبلغ ریال»، لمس و کنش «ثبت» ⇒ برنامه
 *   با مقصد `sms:<id>` (فرم سند پیش‌پر)، کنش «بعداً» ⇒ [SmsNotificationActionReceiver] (فقط بستن اعلان).
 * - پیامک نامفهوم ([SmsNotice.quiet]): کانال کم‌صدای «پیامک‌های بانکی نامفهوم»، لمس ⇒ مقصد `sms-sample:<id>` (صفحهٔ آموزش نمونه).
 * اندروید ۱۳+ بی `POST_NOTIFICATIONS` ⇒ هیچ (پیامک در پیام‌بانک ذخیره شده است). شناسهٔ اعلان = hash شناسهٔ ردیف «مرکز اعلان‌ها».
 */
internal object SmsCaptureNotifier {
    const val ACTION_LATER = "com.maymoney.app.native.ACTION_SMS_LATER"
    const val EXTRA_NOTIFICATION_ID = "maymoney_sms_notification_id"
    private const val CHANNEL_CAPTURE = "hesabno_bank_sms_channel"
    private const val CHANNEL_QUIET = "hesabno_bank_sms_quiet_channel"

    fun notificationId(nativeId: String): Int = nativeId.hashCode() and 0x7FFFFFFF

    private fun ensureChannels(nm: NotificationManager) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_CAPTURE, "پیامک‌های بانکی", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "پیامک واریز/برداشت بانک‌های شما برای ثبت سریع سند"
            },
        )
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_QUIET, "پیامک‌های بانکی نامفهوم", NotificationManager.IMPORTANCE_LOW).apply {
                description = "پیامک بانکی که مبلغ یا نوعش خوانده نشد (شاید قالبش عوض شده)"
            },
        )
    }

    private fun allowed(context: Context): Boolean =
        Build.VERSION.SDK_INT < 33 || context.checkSelfPermission("android.permission.POST_NOTIFICATIONS") == PackageManager.PERMISSION_GRANTED

    /**
     * B218: اعلان سادهٔ «پیامک بانکی تازه — بانک» وقتی گیرنده پیامک بانک حساب‌دار را تشخیص داد ولی کار در مهلت تمام نشد. شناسه از کلید
     * پیامک ([SmsInboxScanRules.fallbackNotificationId]) تا خواندن صندوق (B219/B220) بعداً همان را بی‌صدا با اعلان کامل جایگزین کند. لمس ⇒ خانه
     * (باز شدن برنامه خواندن صندوق را اجرا می‌کند).
     */
    fun postFallback(context: Context, bankName: String?, key: String): Boolean = postPlain(context, SmsInboxScanRules.fallbackTitle(bankName), key)

    /**
     * B233: «اعلان اول» گیرنده — پیش از باز کردن پایگاه، با عنوان از حافظه ([com.maymoney.app.domain.usecase.payambank.SmsQuickRules]:
     * «بانک — برداشت/واریز مبلغ ریال» یا «پیامک بانکی تازه — بانک»). همان شناسهٔ اعلان سادهٔ B218 تا اعلان کامل پس از پردازش آن را بی‌صدا
     * جایگزین کند (یا اگر پیامک تکراری/نادیده بود، [cancel] آن را بردارد).
     */
    fun postQuick(context: Context, title: String, key: String): Boolean = postPlain(context, title, key)

    fun cancel(context: Context, id: Int) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        runCatching { nm.cancel(id) }
    }

    private fun postPlain(context: Context, title: String, key: String): Boolean {
        if (!allowed(context)) return false
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return false
        return runCatching {
            ensureChannels(nm)
            val id = SmsInboxScanRules.fallbackNotificationId(key)
            val open = (context.packageManager.getLaunchIntentForPackage(context.packageName) ?: Intent()).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(NotificationExtras.TARGET, ReminderRules.TARGET_HOME)
                data = Uri.parse("maymoney://sms-fallback/$key")
            }
            val pi = PendingIntent.getActivity(context, id, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            @Suppress("DEPRECATION")
            val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) Notification.Builder(context, CHANNEL_CAPTURE) else Notification.Builder(context)
            val n = builder
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(SmsInboxScanRules.FALLBACK_BODY)
                .setCategory(Notification.CATEGORY_MESSAGE)
                .setAutoCancel(true)
                .setContentIntent(pi)
                .build()
            nm.notify(id, n)
        }.isSuccess
    }

    /** اعلان با شناسهٔ [id] هنوز روی صفحه است (API 23+؛ خطا ⇒ false). */
    fun isActive(context: Context, id: Int): Boolean {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return false
        return runCatching { nm.activeNotifications.any { it.id == id } }.getOrDefault(false)
    }

    /**
     * اعلان پیامک. [replaceId] (B219/B220) ⇒ به‌جای شناسهٔ خود اعلان، همان اعلان سادهٔ B218 بی‌صدا (`setOnlyAlertOnce`) به‌روز می‌شود.
     */
    fun post(context: Context, notice: SmsNotice, replaceId: Int? = null): Boolean {
        if (!allowed(context)) return false
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return false
        return runCatching {
            ensureChannels(nm)
            val id = replaceId ?: notificationId(notice.nativeId)
            val open = (context.packageManager.getLaunchIntentForPackage(context.packageName) ?: Intent()).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(NotificationExtras.TARGET, notice.target)
                putExtra(NotificationExtras.ID, notice.nativeId)
                data = Uri.parse("maymoney://notification/${notice.nativeId}")
            }
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            val openPi = PendingIntent.getActivity(context, id, open, flags)
            val channel = if (notice.quiet) CHANNEL_QUIET else CHANNEL_CAPTURE
            @Suppress("DEPRECATION")
            val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) Notification.Builder(context, channel) else Notification.Builder(context)
            builder
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(notice.title)
                .setContentText(notice.body)
                .setStyle(Notification.BigTextStyle().bigText(notice.body))
                .setAutoCancel(true)
                .setContentIntent(openPi)
                .setOnlyAlertOnce(replaceId != null)
            if (notice.capture) {
                val later = Intent(context, SmsNotificationActionReceiver::class.java).setAction(ACTION_LATER)
                    .putExtra(EXTRA_NOTIFICATION_ID, id).setData(Uri.parse("maymoney://sms-later/${notice.nativeId}"))
                val laterPi = PendingIntent.getBroadcast(context, id, later, flags)
                @Suppress("DEPRECATION")
                builder.addAction(Notification.Action.Builder(0, SmsCaptureRules.ACTION_REGISTER, openPi).build())
                @Suppress("DEPRECATION")
                builder.addAction(Notification.Action.Builder(0, SmsCaptureRules.ACTION_LATER, laterPi).build())
            }
            nm.notify(id, builder.build())
        }.isSuccess
    }
}

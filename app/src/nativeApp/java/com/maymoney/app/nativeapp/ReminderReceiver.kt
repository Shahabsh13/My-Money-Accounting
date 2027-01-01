package com.maymoney.app.nativeapp

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * گیرندهٔ یادآورهای نسخهٔ نصبی (`DailyReminderReceiver` + `InactivityReminderReceiver` WebView در یک گیرنده): هشدار روزانه،
 * هشدار چهار روزه، روشن شدن گوشی (هشدار روزانه دوباره و قاعدهٔ چهار روزهٔ boot)، تغییر ساعت/منطقهٔ زمانی و به‌روزرسانی برنامه
 * (هشدار روزانه دوباره؛ هشدار چهار روزه تا موعدش بی اعلان). کار روی IO با `goAsync`. B217: تغییر اجازهٔ «هشدار دقیق» هم ⇒ زمان‌بندی دوباره.
 * B219/B220: روشن شدن گوشی و به‌روزرسانی برنامه کار خواندن صندوق پیامک را زمان‌بندی می‌کنند (روشن شدن: یک خواندن هم فوراً).
 */
class ReminderReceiver : BroadcastReceiver() {
    private companion object {
        /** `AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED` (API 31). */
        const val ACTION_EXACT_ALARM_PERMISSION = "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED"
    }

    override fun onReceive(context: Context?, intent: Intent?) {
        val ctx = context?.applicationContext ?: return
        val action = intent?.action ?: return
        val result = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                when (action) {
                    ReminderAlarms.ACTION_DAILY -> ReminderAlarms.fireDaily(ctx)
                    ReminderAlarms.ACTION_INACTIVITY -> ReminderAlarms.inactivity(ctx, boot = false)
                    Intent.ACTION_BOOT_COMPLETED -> {
                        // B219/B220: خواندن دوره‌ای صندوق پیامک و یک خواندن پس از روشن شدن (WorkManager، بیرون از این گیرنده).
                        SmsScanWorker.schedule(ctx)
                        SmsScanWorker.runNow(ctx, "boot")
                        ReminderAlarms.scheduleDaily(ctx)
                        ReminderAlarms.inactivity(ctx, boot = true)
                    }
                    Intent.ACTION_MY_PACKAGE_REPLACED -> {
                        SmsScanWorker.schedule(ctx)
                        ReminderAlarms.scheduleDaily(ctx)
                        ReminderAlarms.rescheduleInactivity(ctx)
                    }
                    // B217: تغییر ساعت/منطقهٔ زمانی یا اجازهٔ «هشدار دقیق» (API 31+) ⇒ هشدارها دوباره (دقیق اگر اجازه هست).
                    Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED, ACTION_EXACT_ALARM_PERMISSION -> {
                        ReminderAlarms.scheduleDaily(ctx)
                        ReminderAlarms.rescheduleInactivity(ctx)
                    }
                }
                // B218: کار ابری (صف بارگذاری خودکار) فقط پس از کار یادآور و بی انتظار؛ اعلان‌های یادآور در «مرکز اعلان‌ها» ثبت می‌شوند.
                ReminderAlarms.deferCloud(ctx, changed = action == ReminderAlarms.ACTION_DAILY || action == ReminderAlarms.ACTION_INACTIVITY || action == Intent.ACTION_BOOT_COMPLETED)
            } catch (e: Exception) {
                android.util.Log.e("MyMoneyReminders", "reminder action $action failed", e)
            } finally {
                result.finish()
            }
        }
    }
}

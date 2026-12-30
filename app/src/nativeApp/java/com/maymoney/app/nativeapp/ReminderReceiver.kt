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
 * (هشدار روزانه دوباره؛ هشدار چهار روزه تا موعدش بی اعلان). کار روی IO با `goAsync`.
 */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        val ctx = context?.applicationContext ?: return
        val action = intent?.action ?: return
        val result = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                when (action) {
                    ReminderAlarms.ACTION_DAILY -> ReminderAlarms.fireDaily(ctx)
                    ReminderAlarms.ACTION_INACTIVITY -> ReminderAlarms.inactivity(ctx, boot = false)
                    Intent.ACTION_BOOT_COMPLETED -> { ReminderAlarms.scheduleDaily(ctx); ReminderAlarms.inactivity(ctx, boot = true) }
                    Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED, Intent.ACTION_MY_PACKAGE_REPLACED -> {
                        ReminderAlarms.scheduleDaily(ctx)
                        ReminderAlarms.rescheduleInactivity(ctx)
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("MyMoneyReminders", "reminder action $action failed", e)
            } finally {
                result.finish()
            }
        }
    }
}

package com.maymoney.app.nativeapp

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * B178: کنش «بعداً» اعلان پیامک بانکی (گیرندهٔ داخلی، `exported=false`): فقط اعلان سیستمی بسته می‌شود؛ پیامک در «پیام‌بانک» و ردیف
 * «مرکز اعلان‌ها» می‌ماند تا بعداً ثبت شود.
 */
class SmsNotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        val ctx = context ?: return
        if (intent?.action != SmsCaptureNotifier.ACTION_LATER) return
        val id = intent.getIntExtra(SmsCaptureNotifier.EXTRA_NOTIFICATION_ID, -1)
        if (id == -1) return
        (ctx.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager)?.cancel(id)
    }
}

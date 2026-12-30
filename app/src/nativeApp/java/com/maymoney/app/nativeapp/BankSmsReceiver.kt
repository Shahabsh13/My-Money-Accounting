package com.maymoney.app.nativeapp

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * B175 (تأیید مالک ۲۰۲۶-۱۲-۳۰؛ رفتار تازه بیرون از هم‌ارزی WebView): گیرندهٔ manifest پیامک رسیده (`SMS_RECEIVED`، مجوز
 * `RECEIVE_SMS`) که با برنامهٔ **بسته** هم اجرا می‌شود — نسخهٔ نصبی و release (manifest `src/nativeApp`)؛ debug ندارد.
 *
 * بخش‌های پیامک یک‌جا، سپس با `goAsync` (کار کوتاه روی IO با سقف [WORK_TIMEOUT_MS]، زیر ۱۰ ثانیهٔ اندروید) به
 * `SmsCaptureUseCase.receive` (پردازشگر پیامک بانکی، فقط بانک‌های حساب‌دار کاربر، دیدن تکراری‌ها مثل امروز، دسترسی‌های «پیامک‌ها» و
 * «اعلان‌ها»). اعلان‌ها با [SmsCaptureNotifier]؛ اگر برنامه باز است صفحه‌ها با [SmsCaptureEvents] تازه می‌شوند.
 * گیرندهٔ زندهٔ گام ۷ در `NativeAppActivity` برداشته شد تا یک پیامک دو بار پردازش نشود.
 */
class BankSmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        val ctx = context?.applicationContext ?: return
        if (intent?.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        val parts = runCatching { Telephony.Sms.Intents.getMessagesFromIntent(intent) }.getOrNull().orEmpty().filterNotNull()
        if (parts.isEmpty()) return
        val sender = parts.firstNotNullOfOrNull { it.originatingAddress }.orEmpty()
        val body = parts.joinToString("") { it.messageBody.orEmpty() }.trim()
        val ts = parts.lastOrNull { it.timestampMillis > 0 }?.timestampMillis ?: System.currentTimeMillis()
        if (body.isEmpty()) return
        val result = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                withTimeoutOrNull(WORK_TIMEOUT_MS) {
                    val r = ReminderAlarms.container(ctx).smsCapture.receive(sender, body, ts)
                    r.notices.forEach { SmsCaptureNotifier.post(ctx, it) }
                    if (r.added > 0 || r.notices.isNotEmpty()) SmsCaptureEvents.emit(r.copy(notices = emptyList()))
                }
            } catch (e: Exception) {
                android.util.Log.e("MyMoneySms", "incoming bank sms failed", e)
            } finally {
                result.finish()
            }
        }
    }

    private companion object {
        const val WORK_TIMEOUT_MS = 8_000L
    }
}

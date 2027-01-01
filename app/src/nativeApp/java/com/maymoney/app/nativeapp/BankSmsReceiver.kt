package com.maymoney.app.nativeapp

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * B175 (تأیید مالک ۲۰۲۶-۱۲-۳۰؛ رفتار تازه بیرون از هم‌ارزی WebView): گیرندهٔ manifest پیامک رسیده (`SMS_RECEIVED`، مجوز
 * `RECEIVE_SMS`) که با برنامهٔ **بسته** هم اجرا می‌شود — نسخهٔ نصبی و release (manifest `src/nativeApp`)؛ debug ندارد.
 *
 * بخش‌های پیامک یک‌جا، سپس با `goAsync` (کار کوتاه روی IO با سقف [SmsCaptureGate.WORK_TIMEOUT_MS]، زیر ۱۰ ثانیهٔ اندروید) به
 * [SmsCaptureGate.handleIncoming] ⇒ `SmsCaptureUseCase.receive` (پردازشگر پیامک بانکی، فقط بانک‌های حساب‌دار کاربر، دیدن تکراری‌ها، دسترسی‌های
 * «پیامک‌ها» و «اعلان‌ها»). اعلان‌ها با [SmsCaptureNotifier]؛ اگر برنامه باز است صفحه‌ها با [SmsCaptureEvents] تازه می‌شوند.
 * گیرندهٔ زندهٔ گام ۷ در `NativeAppActivity` برداشته شد تا یک پیامک دو بار پردازش نشود.
 *
 * **B218 (۲۰۲۷-۰۱-۰۱):** شروع سرد فقط پایگاه و `smsCapture` را می‌سازد (نه گوگل/درایو)، اعلان اول می‌رود و کار ابری پس از آن بی انتظار؛
 * اگر پیامک بانک حساب‌دار تشخیص داده شد ولی کار در مهلت تمام نشد ⇒ اعلان ساده به‌جای هیچ. یکتایی با خواندن صندوق (B219/B220) در درگاه.
 *
 * **B233 (۲۰۲۷-۰۱-۰۱):** متن از PDUها در حافظه، سپس **اعلان اول پیش از هر کار پایگاه** (تصمیم با خلاصهٔ فایل کوچک، بی Room/شبکه/ابر)؛
 * پردازش کامل جدا با انتظار لغوشدنی و سپس جایگزینی بی‌صدای همان اعلان. هر رویداد در «گزارش دریافت پیامک» (شروع سرد/گرم، بانک، مبلغ،
 * نتیجه). جزئیات در [com.maymoney.app.domain.usecase.payambank.SmsIncomingFlow].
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
        // B233: شروع سرد = فرایند برای همین پیامک ساخته شد (هیچ Activity/گیرنده‌ای ظرف برنامه را نساخته بود).
        val cold = !ReminderAlarms.isWarm()
        val result = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                SmsCaptureGate.handleIncoming(ctx, sender, body, ts, cold)
            } catch (e: Exception) {
                android.util.Log.e("MyMoneySms", "incoming bank sms failed", e)
            } finally {
                result.finish()
            }
        }
    }
}

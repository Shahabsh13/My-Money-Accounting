package com.maymoney.app.nativeapp

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import com.maymoney.app.domain.model.DevicePreferenceKey
import com.maymoney.app.domain.model.SmsFetch
import com.maymoney.app.domain.usecase.payambank.SmsInboxScanRules
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * یک درگاه برای همهٔ راه‌های رسیدن پیامک بانکی (قاعده‌ها در [SmsInboxScanRules]):
 * - گیرندهٔ manifest [BankSmsReceiver] (لایهٔ ۱)،
 * - خواندن صندوق گوشی ([scanInbox]): کار ۱۵ دقیقه‌ای [SmsScanWorker] (لایهٔ ۲، B219)، باز شدن برنامه و روشن شدن گوشی (لایهٔ ۳، B220).
 *
 * همه زیر یک [mutex] و با کلید پیامک در `device_preferences` ([DevicePreferenceKey.SMS_HANDLED]) — یک پیامک که از چند راه برسد فقط
 * یک بار پردازش و اعلان می‌شود؛ تکراری صندوق `bank_sms` همچنان در `SmsCaptureUseCase.receive`. **B218:** مسیر پیامک فقط پایگاه و
 * `smsCapture` را می‌سازد ([ReminderAlarms.container])، اعلان را **اول** می‌فرستد و کار ابری را پس از آن و بی انتظار ([ReminderAlarms.deferCloud]).
 */
internal object SmsCaptureGate {
    private const val TAG = "MyMoneySms"

    /** گیرنده: زیر ۱۰ ثانیهٔ `goAsync`، با جا برای اعلان ساده. */
    const val WORK_TIMEOUT_MS = 7_000L
    private const val FALLBACK_MARK_TIMEOUT_MS = 1_000L

    val mutex = Mutex()

    private fun handledText(context: Context): String? = ReminderAlarms.container(context).devicePreferences.get(DevicePreferenceKey.SMS_HANDLED)

    private fun saveHandled(context: Context, text: String) =
        ReminderAlarms.container(context).devicePreferences.put(mapOf(DevicePreferenceKey.SMS_HANDLED to text))

    /**
     * یک پیامک (زیر [mutex]): تکراری ⇒ null؛ وگرنه `receive`، اعلان‌ها (جایگزینی بی‌صدای اعلان سادهٔ B218 یا پرش، [SmsInboxScanRules.noticeMode])
     * و ثبت کلید. [onRecognized] ⇒ نام بانک پیش از کار سنگین (برای اعلان ساده). [posted] ⇒ دست‌کم یک اعلان فرستاده شد.
     */
    private suspend fun processLocked(
        context: Context,
        sender: String?,
        body: String,
        ts: Long,
        key: String,
        onRecognized: (suspend (String) -> Unit)?,
        posted: () -> Unit,
    ): SmsFetch? {
        if (SmsInboxScanRules.isHandled(handledText(context), key)) return null
        val r = ReminderAlarms.container(context).smsCapture.receive(sender, body, ts, onRecognized)
        if (r.notices.isNotEmpty()) {
            val fallbackId = SmsInboxScanRules.fallbackNotificationId(key)
            val mode = SmsInboxScanRules.noticeMode(
                fallbackShown = SmsInboxScanRules.fallbackShown(handledText(context), key),
                fallbackActive = SmsCaptureNotifier.isActive(context, fallbackId),
            )
            r.notices.forEachIndexed { i, n ->
                val ok = when (mode) {
                    SmsInboxScanRules.NoticeMode.POST -> SmsCaptureNotifier.post(context, n)
                    SmsInboxScanRules.NoticeMode.REPLACE_FALLBACK -> SmsCaptureNotifier.post(context, n, replaceId = if (i == 0) fallbackId else null)
                    SmsInboxScanRules.NoticeMode.SKIP -> false
                }
                if (ok) posted()
            }
        }
        runCatching { saveHandled(context, SmsInboxScanRules.markHandled(handledText(context), key)) }
            .onFailure { android.util.Log.w(TAG, "could not record the handled sms key", it) }
        return r
    }

    private fun emit(r: SmsFetch?) {
        if (r != null && (r.added > 0 || r.notices.isNotEmpty())) SmsCaptureEvents.emit(r.copy(notices = emptyList()))
    }

    /**
     * پیامک رسیده از گیرندهٔ manifest. با مهلت [WORK_TIMEOUT_MS]؛ اگر پیامک از بانک حساب‌دار تشخیص داده شد ولی کار تمام نشد
     * (یا خطا داد) و اعلانی نرفت ⇒ اعلان ساده (B218). پیامک نادیده/بی حساب/«اعلان‌ها» خاموش هرگز اعلان ساده نمی‌گیرد.
     */
    suspend fun handleIncoming(context: Context, sender: String?, body: String, ts: Long) {
        val key = SmsInboxScanRules.key(body)
        var recognized: String? = null
        var posted = false
        var finished = false
        var result: SmsFetch? = null
        try {
            withTimeoutOrNull(WORK_TIMEOUT_MS) {
                mutex.withLock {
                    result = processLocked(context, sender, body, ts, key, { bank -> recognized = bank }) { posted = true }
                    finished = true
                }
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            android.util.Log.e(TAG, "incoming bank sms failed", e)
        }
        if (SmsInboxScanRules.needsFallback(recognized, finished, posted)) {
            android.util.Log.w(TAG, "bank sms not finished in time; posting the plain notification")
            if (SmsCaptureNotifier.postFallback(context, recognized, key)) {
                withContext(NonCancellable) {
                    withTimeoutOrNull(FALLBACK_MARK_TIMEOUT_MS) {
                        runCatching { saveHandled(context, SmsInboxScanRules.markFallback(handledText(context), key)) }
                    }
                }
            }
        }
        emit(result)
        // B218: کار ابری فقط پس از اعلان و بی انتظار.
        ReminderAlarms.deferCloud(context, changed = (result?.added ?: 0) > 0)
    }

    private fun canReadSms(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.M ||
            context.checkSelfPermission(Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED

    /**
     * B219/B220: پیامک‌های تازهٔ صندوق گوشی از آخرین نشانگر ⇒ همان [processLocked]. بی `READ_SMS` بی‌صدا هیچ. اجرای اول فقط نشانگر را
     * می‌گذارد (هیچ پیامک کهنه‌ای اعلان نمی‌گیرد). [reason] فقط برای Logcat.
     */
    suspend fun scanInbox(context: Context, reason: String) {
        val app = context.applicationContext
        if (!canReadSms(app)) return
        var changed = false
        mutex.withLock {
            val prefs = ReminderAlarms.container(app).devicePreferences
            val marker = SmsInboxScanRules.parseMarker(prefs.get(DevicePreferenceKey.SMS_SCAN_LAST_ID))
            val latest = latestId(app)
            val rows = if (marker != null && latest != null && latest > marker) rowsAfter(app, marker) else emptyList()
            val plan = SmsInboxScanRules.plan(marker, latest, rows, System.currentTimeMillis())
            for (row in plan.process) {
                val body = row.body ?: continue
                val r = runCatching { processLocked(app, row.address, body, row.date, SmsInboxScanRules.key(body), null) {} }
                    .onFailure { android.util.Log.e(TAG, "inbox scan ($reason) failed on one sms", it) }
                    .getOrNull()
                if ((r?.added ?: 0) > 0) changed = true
                emit(r)
            }
            plan.nextMarker?.let { prefs.put(mapOf(DevicePreferenceKey.SMS_SCAN_LAST_ID to it.toString())) }
            if (plan.process.isNotEmpty()) android.util.Log.i(TAG, "inbox scan ($reason): ${plan.process.size} new sms")
        }
        if (changed) ReminderAlarms.deferCloud(app, changed = true)
    }

    private val inbox: Uri = Uri.parse("content://sms/inbox")

    private fun latestId(context: Context): Long? = runCatching {
        context.contentResolver.query(inbox, arrayOf("_id"), null, null, "_id DESC")?.use { c ->
            if (c.moveToFirst()) c.getLong(0) else null
        }
    }.onFailure { android.util.Log.w(TAG, "sms inbox is not readable", it) }.getOrNull()

    private fun rowsAfter(context: Context, marker: Long): List<SmsInboxScanRules.Row> = runCatching {
        val out = mutableListOf<SmsInboxScanRules.Row>()
        context.contentResolver.query(
            inbox, arrayOf("_id", "address", "body", "date"), "_id > ?", arrayOf(marker.toString()),
            "_id ASC",
        )?.use { c ->
            // بی LIMIT در sortOrder (برخی فراهم‌کننده‌های پیامک آن را نمی‌پذیرند).
            while (out.size < SmsInboxScanRules.MAX_ROWS && c.moveToNext()) out += SmsInboxScanRules.Row(c.getLong(0), c.getString(1), c.getString(2), c.getLong(3))
        }
        out.toList()
    }.onFailure { android.util.Log.w(TAG, "sms inbox query failed", it) }.getOrDefault(emptyList())
}

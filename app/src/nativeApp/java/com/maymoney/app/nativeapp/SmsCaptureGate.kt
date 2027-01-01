package com.maymoney.app.nativeapp

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import com.maymoney.app.domain.model.DevicePreferenceKey
import com.maymoney.app.domain.model.SmsFetch
import com.maymoney.app.domain.usecase.payambank.SmsInboxScanRules
import com.maymoney.app.data.repository.SmsQuickProfileRepositoryImpl
import com.maymoney.app.data.repository.SmsReceiveLogRepositoryImpl
import com.maymoney.app.domain.model.SmsReceiveLogEntry
import com.maymoney.app.domain.model.SmsReceiveResult
import com.maymoney.app.domain.repository.SmsQuickProfileRepository
import com.maymoney.app.domain.repository.SmsReceiveLogRepository
import com.maymoney.app.domain.usecase.payambank.SmsIncomingFlow
import com.maymoney.app.domain.usecase.payambank.SmsReceiveLogRules
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File

/**
 * یک درگاه برای همهٔ راه‌های رسیدن پیامک بانکی (قاعده‌ها در [SmsInboxScanRules]):
 * - گیرندهٔ manifest [BankSmsReceiver] (لایهٔ ۱)،
 * - خواندن صندوق گوشی ([scanInbox]): کار ۱۵ دقیقه‌ای [SmsScanWorker] (لایهٔ ۲، B219)، باز شدن برنامه و روشن شدن گوشی (لایهٔ ۳، B220).
 *
 * همه زیر یک [mutex] و با کلید پیامک در `device_preferences` ([DevicePreferenceKey.SMS_HANDLED]) — یک پیامک که از چند راه برسد فقط
 * یک بار پردازش و اعلان می‌شود؛ تکراری صندوق `bank_sms` همچنان در `SmsCaptureUseCase.receive`. **B218:** مسیر پیامک فقط پایگاه و
 * `smsCapture` را می‌سازد ([ReminderAlarms.container])، اعلان را **اول** می‌فرستد و کار ابری را پس از آن و بی انتظار ([ReminderAlarms.deferCloud]).
 * **B233:** گیرنده اعلان اول را پیش از باز کردن پایگاه و فقط از حافظه می‌دهد ([SmsIncomingFlow])، و هر رویداد گیرنده/خواندن صندوق
 * یک ردیف «گزارش دریافت پیامک» ([receiveLog]، فایل `no_backup`) می‌شود.
 */
internal object SmsCaptureGate {
    private const val TAG = "MyMoneySms"

    /** گیرنده: زیر ۱۰ ثانیهٔ `goAsync`، با جا برای اعلان ساده. */
    const val WORK_TIMEOUT_MS = 7_000L

    val mutex = Mutex()

    private fun handledText(context: Context): String? = ReminderAlarms.container(context).devicePreferences.get(DevicePreferenceKey.SMS_HANDLED)

    private fun saveHandled(context: Context, text: String) =
        ReminderAlarms.container(context).devicePreferences.put(mapOf(DevicePreferenceKey.SMS_HANDLED to text))

    /**
     * یک پیامک (زیر [mutex]): تکراری ⇒ null؛ وگرنه `receive`، اعلان‌ها (جایگزینی بی‌صدای اعلان اول/سادهٔ B218/B233 یا پرش،
     * [SmsInboxScanRules.noticeMode]) و ثبت کلید. [onRecognized] ⇒ نام بانک پیش از کار سنگین. [quickShown] ⇒ گیرنده همین حالا اعلان اول
     * را گذاشت (اگر کاربر آن را بسته، اعلان دوباره نه). [posted] ⇒ دست‌کم یک اعلان فرستاده شد؛ [skipped] ⇒ چون اعلان اول بسته شده بود نه.
     */
    private suspend fun processLocked(
        context: Context,
        sender: String?,
        body: String,
        ts: Long,
        key: String,
        onRecognized: (suspend (String) -> Unit)?,
        quickShown: Boolean = false,
        skipped: () -> Unit = {},
        posted: () -> Unit,
    ): SmsFetch? {
        if (SmsInboxScanRules.isHandled(handledText(context), key)) return null
        val r = ReminderAlarms.container(context).smsCapture.receive(sender, body, ts, onRecognized)
        if (r.notices.isNotEmpty()) {
            val fallbackId = SmsInboxScanRules.fallbackNotificationId(key)
            val mode = SmsInboxScanRules.noticeMode(
                fallbackShown = quickShown || SmsInboxScanRules.fallbackShown(handledText(context), key) || quick(context).wasShown(key),
                fallbackActive = SmsCaptureNotifier.isActive(context, fallbackId),
            )
            r.notices.forEachIndexed { i, n ->
                val ok = when (mode) {
                    SmsInboxScanRules.NoticeMode.POST -> SmsCaptureNotifier.post(context, n)
                    SmsInboxScanRules.NoticeMode.REPLACE_FALLBACK -> SmsCaptureNotifier.post(context, n, replaceId = if (i == 0) fallbackId else null)
                    SmsInboxScanRules.NoticeMode.SKIP -> false.also { skipped() }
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

    // ── B233: فایل‌های کوچک بی Room (گزارش دریافت و خلاصهٔ اعلان اول) ─────────────────────────────────────────────────────

    fun receiveLog(context: Context): SmsReceiveLogRepository =
        SmsReceiveLogRepositoryImpl(File(context.applicationContext.noBackupFilesDir, SmsReceiveLogRepositoryImpl.FILE_NAME))

    private fun quick(context: Context): SmsQuickProfileRepository = SmsQuickProfileRepositoryImpl(context.applicationContext.noBackupFilesDir)

    /** کار پس‌زمینهٔ گیرنده (پردازش کامل پس از مهلت هم ادامه می‌یابد، تا زندگی فرایند). */
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** B233: خلاصهٔ «اعلان اول» از پایگاه (پس از پردازش، خواندن صندوق و بستن برنامه). هرگز پیش از اعلان. */
    suspend fun refreshQuickProfile(context: Context) {
        val app = context.applicationContext
        runCatching { quick(app).save(ReminderAlarms.container(app).smsCapture.quickProfile(System.currentTimeMillis())) }
            .onFailure { android.util.Log.w(TAG, "could not refresh the quick sms profile", it) }
    }

    /**
     * پیامک رسیده از گیرندهٔ manifest (B233، [SmsIncomingFlow]): تصمیم از حافظه و **اعلان اول پیش از باز کردن پایگاه**؛ پردازش کامل در
     * کوروتین جدا با انتظار لغوشدنی [WORK_TIMEOUT_MS] (زیر ۱۰ ثانیهٔ `goAsync`)؛ مهلت ⇒ اعلان اول می‌ماند (بی خلاصه: اعلان سادهٔ B218 برای
     * بانک شناخته)؛ هر رویداد یک ردیف «گزارش دریافت پیامک». [cold] ⇒ فرایند برای همین پیامک از صفر شروع شد.
     */
    suspend fun handleIncoming(context: Context, sender: String?, body: String, ts: Long, cold: Boolean = false) {
        val app = context.applicationContext
        val flow = SmsIncomingFlow(
            object : SmsIncomingFlow.Host {
                override fun profile() = quick(app).profile()
                override fun postQuick(title: String, key: String) = SmsCaptureNotifier.postQuick(app, title, key)
                override fun markShown(key: String) = quick(app).markShown(key)
                override fun cancelQuick(key: String) = SmsCaptureNotifier.cancel(app, SmsInboxScanRules.fallbackNotificationId(key))
                override fun postFallback(bank: String?, key: String) = SmsCaptureNotifier.postFallback(app, bank, key)
                override suspend fun process(
                    sender: String?, body: String, ts: Long, key: String, quickShown: Boolean, onRecognized: suspend (String) -> Unit,
                ): SmsIncomingFlow.Processed {
                    var posted = false
                    var skipped = false
                    val r = mutex.withLock {
                        processLocked(app, sender, body, ts, key, onRecognized, quickShown, { skipped = true }) { posted = true }
                    }
                    // پس از اعلان: صفحه‌های باز، خلاصهٔ تازه و کار ابری (بی انتظار).
                    emit(r)
                    scope.launch { refreshQuickProfile(app) }
                    ReminderAlarms.deferCloud(app, changed = (r?.added ?: 0) > 0)
                    return SmsIncomingFlow.Processed(r, posted, skipped)
                }
                override fun log(entry: SmsReceiveLogEntry) = receiveLog(app).add(entry)
                override fun now() = System.currentTimeMillis()
            },
            WORK_TIMEOUT_MS,
        )
        val outcome = flow.run(scope, sender, body, ts, cold)
        if (outcome.entry.result != SmsReceiveResult.NOTIFIED) android.util.Log.i(TAG, "incoming sms: ${outcome.entry.result} ${outcome.entry.reason.orEmpty()}")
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
                var posted = false
                val result = runCatching { processLocked(app, row.address, body, row.date, SmsInboxScanRules.key(body), null) { posted = true } }
                    .onFailure { android.util.Log.e(TAG, "inbox scan ($reason) failed on one sms", it) }
                val r = result.getOrNull()
                if ((r?.added ?: 0) > 0) changed = true
                emit(r)
                // B233: فقط رویدادهای پیامک بانکی (اعلان، بانک بی اعلان، خطا) در گزارش؛ پیامک شخصی و تکراری نه.
                scanLogEntry(reason, r, posted, result.exceptionOrNull())?.let { e -> runCatching { receiveLog(app).add(e) } }
            }
            plan.nextMarker?.let { prefs.put(mapOf(DevicePreferenceKey.SMS_SCAN_LAST_ID to it.toString())) }
            if (plan.process.isNotEmpty()) android.util.Log.i(TAG, "inbox scan ($reason): ${plan.process.size} new sms")
        }
        if (changed) ReminderAlarms.deferCloud(app, changed = true)
        refreshQuickProfile(app)
    }

    private fun scanLogEntry(reason: String, r: SmsFetch?, posted: Boolean, error: Throwable?): SmsReceiveLogEntry? {
        val path = SmsReceiveLogRules.scanPath(reason)
        val now = System.currentTimeMillis()
        return when {
            error != null -> SmsReceiveLogEntry(now, path, false, false, false, SmsReceiveResult.ERROR, null, SmsReceiveLogRules.errorText(error))
            r == null -> null
            r.notices.isNotEmpty() -> SmsReceiveLogEntry(
                now, path, false, true, r.parsed, if (posted) SmsReceiveResult.NOTIFIED else SmsReceiveResult.IGNORED, r.bank,
                if (posted) null else SmsReceiveLogRules.REASON_QUICK_DISMISSED,
            )
            r.bank != null -> SmsReceiveLogEntry(now, path, false, true, r.parsed, SmsReceiveResult.IGNORED, r.bank, SmsReceiveLogRules.skipText(r.skip))
            else -> null
        }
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

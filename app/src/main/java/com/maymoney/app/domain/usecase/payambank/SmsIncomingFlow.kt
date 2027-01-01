package com.maymoney.app.domain.usecase.payambank

import com.maymoney.app.domain.model.SmsFetch
import com.maymoney.app.domain.model.SmsReceiveLogEntry
import com.maymoney.app.domain.model.SmsReceivePath
import com.maymoney.app.domain.model.SmsReceiveResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.withTimeoutOrNull

/**
 * B233 (۲۰۲۷-۰۱-۰۱؛ اصلاح اعلان گاه‌به‌گاه پیامک روی HyperOS): مسیر گیرندهٔ `SMS_RECEIVED` با **اعلان اول**.
 *
 * ریشه (B218): گیرنده پیش از هر اعلانی باید پایگاه Room را باز و «پیامک‌ها»، الگوها، حساب‌ها، فرستنده‌ها و «نادیده»ها را می‌خواند تا
 * بفهمد پیامک از بانک حساب‌دار است؛ این خواندن‌ها (`runBlocking` روی `device_preferences` و Room) با `withTimeoutOrNull` لغوشدنی نبودند و
 * اعلان سادهٔ مهلت هم فقط **پس از** همان تشخیص ممکن بود. با فرایند سرد و صفحهٔ خاموش (CPU کند HyperOS) یا قفل مشترک در دست خواندن
 * صندوق، کار از پنجرهٔ پخش می‌گذشت و هیچ اعلانی نمی‌رفت؛ خواندن صندوق هنگام باز کردن برنامه بعداً همان پیامک را می‌دید و اعلان می‌داد.
 *
 * اکنون: (۱) تصمیم از حافظه ([SmsQuickRules.decide] با خلاصهٔ فایل [Host.profile]) و اعلان اول **پیش از** هر کار پایگاه؛ (۲) پردازش کامل
 * (پایگاه، صندوق پیامبانک، «مرکز اعلان‌ها») در کوروتین جدا و انتظار لغوشدنی با سقف [timeoutMs] — کار مسدود دیگر مهلت را نمی‌بلعد؛
 * (۳) پایان: اعلان کامل همان اعلان اول را بی‌صدا جایگزین می‌کند (میزبان)، تکراری/«نادیده» ⇒ اعلان اول برداشته می‌شود، مهلت ⇒ اعلان اول
 * می‌ماند (یا بی خلاصه، اعلان سادهٔ B218 برای بانک شناخته)؛ (۴) هر رویداد یک ردیف «گزارش دریافت پیامک» ([Host.log]).
 */
class SmsIncomingFlow(private val host: Host, private val timeoutMs: Long) {
    interface Host {
        /** خلاصهٔ فایل (بی Room)؛ نبود/خطا ⇒ null. */
        fun profile(): com.maymoney.app.domain.model.SmsQuickProfile?

        /** اعلان اول با شناسهٔ اعلان سادهٔ پیامک [key]؛ false ⇒ فرستاده نشد (بی اجازهٔ اعلان…). */
        fun postQuick(title: String, key: String): Boolean

        fun markShown(key: String)

        fun cancelQuick(key: String)

        /** اعلان سادهٔ B218 (بی خلاصه، مهلت/خطا). */
        fun postFallback(bank: String?, key: String): Boolean

        /** پردازش کامل زیر قفل مشترک؛ [Processed.fetch] null ⇒ همین پیامک پیش‌تر پردازش شده بود. */
        suspend fun process(sender: String?, body: String, ts: Long, key: String, quickShown: Boolean, onRecognized: suspend (String) -> Unit): Processed

        fun log(entry: SmsReceiveLogEntry)

        fun now(): Long
    }

    /** [posted] دست‌کم یک اعلان (تازه یا جایگزین اعلان اول) رفت؛ [skipped] اعلان کامل چون اعلان اول بسته شده بود فرستاده نشد. */
    data class Processed(val fetch: SmsFetch?, val posted: Boolean, val skipped: Boolean = false)

    /** نتیجه برای میزبان (رویداد صفحه‌ها و کار ابری پس از اعلان). */
    data class Outcome(val entry: SmsReceiveLogEntry, val fetch: SmsFetch?)

    suspend fun run(scope: CoroutineScope, sender: String?, body: String, ts: Long, cold: Boolean): Outcome {
        val key = SmsInboxScanRules.key(body)
        val profile = runCatching { host.profile() }.getOrNull()
        val quick = SmsQuickRules.decide(sender, body, profile)
        var quickShown = false
        if (quick is SmsQuickRules.Decision.Notify) {
            quickShown = runCatching { host.postQuick(quick.title, key) }.getOrDefault(false)
            if (quickShown) runCatching { host.markShown(key) }
        }
        var recognized: String? = null
        val work = scope.async { host.process(sender, body, ts, key, quickShown) { bank -> recognized = bank } }
        var failure: Throwable? = null
        val done: Processed? = try {
            withTimeoutOrNull(timeoutMs) { work.await() }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            failure = e
            null
        }
        val matched = quick.bank != null || done?.fetch?.bank != null || recognized != null
        val parsed = quick.parsed || done?.fetch?.parsed == true
        val bank = done?.fetch?.bank ?: recognized ?: quick.bank
        fun entry(result: SmsReceiveResult, reason: String?) =
            SmsReceiveLogEntry(host.now(), SmsReceivePath.RECEIVER, cold, matched, parsed, result, bank, reason)

        val e: SmsReceiveLogEntry = when {
            done == null -> {
                // مهلت یا خطا: اعلان اول می‌ماند؛ بی اعلان اول و بانک شناخته ⇒ اعلان سادهٔ B218.
                val fallbackBank = recognized ?: (quick as? SmsQuickRules.Decision.Unknown)?.takeIf { it.transactionLike }?.bank
                var fallback = false
                if (SmsInboxScanRules.needsFallback(fallbackBank, finished = false, posted = quickShown)) {
                    fallback = runCatching { host.postFallback(fallbackBank, key) }.getOrDefault(false)
                    if (fallback) runCatching { host.markShown(key) }
                }
                val shown = quickShown || fallback
                val reason = when {
                    quickShown -> SmsReceiveLogRules.REASON_QUICK_KEPT
                    fallback -> SmsReceiveLogRules.REASON_FALLBACK
                    else -> SmsReceiveLogRules.REASON_NO_NOTICE
                }
                val error = failure
                if (error != null) {
                    entry(SmsReceiveResult.ERROR, SmsReceiveLogRules.errorText(error) + if (shown) " · " + SmsReceiveLogRules.REASON_QUICK else "")
                } else {
                    entry(SmsReceiveResult.TIMEOUT, reason)
                }
            }
            done.fetch == null -> {
                if (quickShown) runCatching { host.cancelQuick(key) }
                entry(SmsReceiveResult.DUPLICATE, SmsReceiveLogRules.REASON_HANDLED_ELSEWHERE)
            }
            done.fetch.notices.isNotEmpty() -> when {
                done.posted -> entry(
                    SmsReceiveResult.NOTIFIED,
                    when {
                        quickShown -> SmsReceiveLogRules.REASON_QUICK_THEN_FULL
                        done.fetch.notices.all { it.quiet } -> SmsReceiveLogRules.REASON_SUSPICIOUS
                        else -> null
                    },
                )
                done.skipped || quickShown -> entry(SmsReceiveResult.NOTIFIED, SmsReceiveLogRules.REASON_QUICK_DISMISSED)
                else -> entry(SmsReceiveResult.IGNORED, SmsReceiveLogRules.REASON_NOT_POSTED)
            }
            else -> {
                // خلاصهٔ کهنه: پایگاه می‌گوید اعلان نمی‌خواهد ⇒ اعلان اول برداشته می‌شود.
                if (quickShown) runCatching { host.cancelQuick(key) }
                val reason = SmsReceiveLogRules.skipText(done.fetch.skip)
                entry(SmsReceiveResult.IGNORED, reason)
            }
        }
        runCatching { host.log(e) }
        return Outcome(e, done?.fetch)
    }
}

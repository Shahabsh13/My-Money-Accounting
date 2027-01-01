package com.maymoney.app.domain.usecase.payambank

import java.security.MessageDigest

/**
 * B219/B220 (تأیید مالک ۲۰۲۷-۰۱-۰۱ ساعت ۰۸:۰۱؛ رفتار تازه): لایه‌های ۲ و ۳ اطمینان پیامک بانکی — خواندن دوره‌ای صندوق گوشی
 * (`content://sms/inbox`) از آخرین ردیف پردازش‌شده (کار ۱۵ دقیقه‌ای WorkManager، باز شدن برنامه و روشن شدن گوشی) و دادن پیامک‌های
 * تازه به همان `SmsCaptureUseCase.receive` گیرنده. قاعده‌های خالص (بی اندروید) این‌جا:
 *
 * - **نشانگر:** بزرگ‌ترین `_id` پردازش‌شده در `device_preferences` ([DevicePreferenceKey.SMS_SCAN_LAST_ID]، بی migration). اجرای اول
 *   (بی نشانگر) یا صندوقی که شماره‌هایش از نو شروع شده ⇒ فقط نشانگر روی آخرین ردیف می‌نشیند و **هیچ** پیامک کهنه‌ای اعلان نمی‌گیرد.
 * - **سقف:** هر بار حداکثر [MAX_ROWS] ردیف (قدیمی به جدید) و فقط پیامک‌های تا [MAX_AGE_MS] پیش.
 * - **یکتایی مشترک با گیرنده:** کلید هر پیامک = hash متن ([key]). گیرنده و خواندن صندوق زیر یک قفل کار می‌کنند و کلید را در
 *   [DevicePreferenceKey.SMS_HANDLED] می‌نویسند (`h:` پردازش کامل، `f:` فقط اعلان ساده نشان داده شد)؛ کلید `h:` ⇒ دوباره پردازش
 *   نمی‌شود. تکراری صندوق `bank_sms` (هم‌شناسه/هم‌متن) همچنان در `BankSmsIngestRules.ingest`.
 * - **اعلان ساده (B218):** اگر گیرنده پیامک بانک شناخته را تشخیص داد ولی کار در مهلت تمام نشد، اعلانی ساده با شناسهٔ
 *   [fallbackNotificationId] می‌گذارد؛ خواندن صندوق بعداً همان اعلان را (اگر هنوز روی صفحه است) بی‌صدا با اعلان کامل جایگزین می‌کند و اگر
 *   کاربر آن را بسته بود دوباره اعلان نمی‌دهد ([noticeMode]) — یک پیامک هرگز دو بار اعلان نمی‌گیرد.
 */
object SmsInboxScanRules {
    /** کمینهٔ دورهٔ WorkManager (اندروید). */
    const val PERIOD_MINUTES = 15L

    /** پیامک‌های کهنه‌تر از سه روز (مثلاً گوشی خاموش طولانی) اعلان نمی‌گیرند. */
    const val MAX_AGE_MS = 3L * 24 * 60 * 60 * 1000

    const val MAX_ROWS = 50

    /** اندازهٔ فهرست کلیدهای پردازش‌شده (جدیدترها می‌مانند). */
    const val HANDLED_MAX = 200

    private const val HANDLED = "h:"
    private const val FALLBACK = "f:"

    data class Row(val id: Long, val address: String?, val body: String?, val date: Long)

    /** [process] = ردیف‌هایی که باید به `receive` داده شوند (قدیمی به جدید)؛ [nextMarker] = نشانگر تازه (null ⇒ بی تغییر). */
    data class Plan(val process: List<Row>, val nextMarker: Long?)

    /** کلید پایدار پیامک (متن بی فاصلهٔ دو سر؛ بخش‌های پیامک چندتکه در گیرنده یک‌جا می‌شوند، صندوق هم یک‌جا نگه می‌دارد). */
    fun key(body: String?): String {
        val text = body.orEmpty().trim()
        val digest = MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8))
        return digest.take(12).joinToString("") { "%02x".format(it) }
    }

    /** شناسهٔ اعلان ساده (B218) از کلید پیامک؛ همیشه مثبت و جدا از شناسه‌های اعلان کامل (hash شناسهٔ ردیف «مرکز اعلان‌ها»). */
    fun fallbackNotificationId(key: String): Int = ("sms-fallback:$key".hashCode() and 0x7FFFFFFF) or 0x40000000

    fun parseMarker(text: String?): Long? = text?.trim()?.toLongOrNull()?.takeIf { it >= 0 }

    /**
     * [marker] نشانگر ذخیره‌شده، [latestId] بزرگ‌ترین `_id` صندوق (null = صندوق خالی)، [rows] ردیف‌های `_id > marker` (هر ترتیبی).
     */
    fun plan(marker: Long?, latestId: Long?, rows: List<Row>, now: Long): Plan {
        if (latestId == null) return Plan(emptyList(), if (marker == null) 0L else null)
        // اجرای اول یا صندوق از نو شماره‌گذاری‌شده ⇒ فقط نشانگر.
        if (marker == null || marker > latestId) return Plan(emptyList(), latestId)
        val fresh = rows.filter { it.id > marker }.sortedBy { it.id }.take(MAX_ROWS)
        if (fresh.isEmpty()) return Plan(emptyList(), null)
        val process = fresh.filter { !it.body.isNullOrBlank() && it.date > 0 && now - it.date <= MAX_AGE_MS }
        return Plan(process, fresh.last().id)
    }

    private fun entries(text: String?): List<String> = text.orEmpty().split('\n').filter { it.isNotEmpty() }

    fun isHandled(text: String?, key: String): Boolean = entries(text).contains(HANDLED + key)

    fun fallbackShown(text: String?, key: String): Boolean = entries(text).contains(FALLBACK + key)

    private fun add(text: String?, entry: String, drop: String?): String {
        val list = entries(text).filter { it != entry && it != drop } + entry
        return list.takeLast(HANDLED_MAX).joinToString("\n")
    }

    /** پردازش کامل شد (کلید `f:` همان پیامک برداشته می‌شود). */
    fun markHandled(text: String?, key: String): String = add(text, HANDLED + key, FALLBACK + key)

    /** فقط اعلان ساده نشان داده شد (پیامک هنوز پردازش کامل نشده). */
    fun markFallback(text: String?, key: String): String =
        if (isHandled(text, key)) text.orEmpty() else add(text, FALLBACK + key, null)

    enum class NoticeMode {
        /** اعلان عادی. */
        POST,
        /** اعلان ساده هنوز روی صفحه است ⇒ همان شناسه، بی‌صدا با اعلان کامل جایگزین می‌شود. */
        REPLACE_FALLBACK,
        /** اعلان ساده نشان داده و کاربر آن را بسته ⇒ اعلان دوباره نه (ردیف «مرکز اعلان‌ها» می‌ماند). */
        SKIP,
    }

    fun noticeMode(fallbackShown: Boolean, fallbackActive: Boolean): NoticeMode = when {
        fallbackActive -> NoticeMode.REPLACE_FALLBACK
        fallbackShown -> NoticeMode.SKIP
        else -> NoticeMode.POST
    }

    /**
     * B218: اعلان ساده فقط وقتی پیامک از بانک حساب‌دار کاربر تشخیص داده شد (پس از قاعده‌های «نادیده» و حساب تعریف‌شده و با
     * «اعلان‌ها»ی روشن — [recognizedBank] غیر null)، کار تمام نشد و هیچ اعلانی هم فرستاده نشد.
     */
    fun needsFallback(recognizedBank: String?, finished: Boolean, posted: Boolean): Boolean = recognizedBank != null && !finished && !posted

    const val FALLBACK_BODY = "برای دیدن و ثبت، برنامه را باز کنید."

    fun fallbackTitle(bankName: String?): String = "پیامک بانکی تازه — " + (bankName?.trim()?.ifEmpty { null } ?: BankSmsIngestRules.DEFAULT_BANK)
}

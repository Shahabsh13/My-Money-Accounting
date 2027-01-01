package com.maymoney.app.domain.usecase.payambank

import com.maymoney.app.domain.model.SmsReceiveLogEntry
import com.maymoney.app.domain.model.SmsReceivePath
import com.maymoney.app.domain.model.SmsReceiveResult
import com.maymoney.app.domain.model.SmsSkipReason

/**
 * B233 (۲۰۲۷-۰۱-۰۱؛ رفتار تازه): «گزارش دریافت پیامک» — آخرین [MAX] رویداد گیرنده و خواندن صندوق، تازه‌ترین اول، در یک فایل متنی
 * کوچک همین گوشی (پوشهٔ `no_backup`؛ هرگز در پشتیبان یا ابر). هر سطر یک رویداد با فیلدهای جدا با `|`؛ متن و شمارهٔ فرستندهٔ پیامک هرگز.
 */
object SmsReceiveLogRules {
    const val MAX = 30
    private const val VERSION = "1"
    private const val SEP = '|'
    private const val REASON_MAX = 80

    /** [entry] اول فهرست؛ بیش از [MAX] ⇒ کهنه‌ترها بیرون. */
    fun append(list: List<SmsReceiveLogEntry>, entry: SmsReceiveLogEntry): List<SmsReceiveLogEntry> = (listOf(entry) + list).take(MAX)

    private fun clean(v: String?): String = v.orEmpty().replace(SEP, '/').replace('\n', ' ').replace('\r', ' ').trim().take(REASON_MAX)

    fun encode(list: List<SmsReceiveLogEntry>): String = list.take(MAX).joinToString("\n") { e ->
        listOf(
            VERSION, e.time.toString(), e.path.name, if (e.cold) "1" else "0", if (e.senderMatched) "1" else "0", if (e.parsed) "1" else "0",
            e.result.name, clean(e.bank), clean(e.reason),
        ).joinToString(SEP.toString())
    }

    /** سطر خراب یا نسخهٔ دیگر کنار گذاشته می‌شود. */
    fun decode(text: String?): List<SmsReceiveLogEntry> = text.orEmpty().split('\n').mapNotNull { line ->
        val f = line.split(SEP)
        if (f.size < 9 || f[0] != VERSION) return@mapNotNull null
        val time = f[1].toLongOrNull() ?: return@mapNotNull null
        val path = runCatching { SmsReceivePath.valueOf(f[2]) }.getOrNull() ?: return@mapNotNull null
        val result = runCatching { SmsReceiveResult.valueOf(f[6]) }.getOrNull() ?: return@mapNotNull null
        SmsReceiveLogEntry(time, path, f[3] == "1", f[4] == "1", f[5] == "1", result, f[7].ifEmpty { null }, f[8].ifEmpty { null })
    }.take(MAX)

    /** برچسب خواندن صندوق ([SmsCaptureGate.scanInbox] نسخهٔ نصبی) ⇒ مسیر. */
    fun scanPath(reason: String): SmsReceivePath = when (reason) {
        "app-open" -> SmsReceivePath.APP_OPEN_SCAN
        "boot" -> SmsReceivePath.BOOT_SCAN
        else -> SmsReceivePath.PERIODIC_SCAN
    }

    /** دلیل کوتاه فارسی هر [SmsSkipReason]. */
    fun skipText(reason: SmsSkipReason?): String? = when (reason) {
        SmsSkipReason.SETTING_OFF -> "«پیامک‌ها» در دسترسی‌ها خاموش است"
        SmsSkipReason.NOT_BANK -> "پیامک بانکی نیست"
        SmsSkipReason.NO_ACCOUNT -> "حسابی از این بانک تعریف نشده"
        SmsSkipReason.IGNORED -> "بانک یا حساب نادیده گرفته شده"
        SmsSkipReason.NOT_TRANSACTION -> "شبیه تراکنش نیست"
        SmsSkipReason.DUPLICATE_INBOX -> "پیش‌تر در صندوق پیامبانک بود"
        SmsSkipReason.NOTIFICATIONS_OFF -> "«اعلان‌ها» در دسترسی‌ها خاموش است"
        null -> null
    }

    const val REASON_QUICK = "اعلان فوری پیش از پردازش"
    const val REASON_QUICK_THEN_FULL = "اعلان فوری، سپس کامل"
    const val REASON_QUICK_KEPT = "اعلان فوری ماند؛ پردازش کامل در مهلت تمام نشد"
    const val REASON_FALLBACK = "اعلان ساده؛ پردازش کامل در مهلت تمام نشد"
    const val REASON_NO_NOTICE = "پردازش در مهلت تمام نشد؛ اعلانی نرفت"
    const val REASON_HANDLED_ELSEWHERE = "راه دیگری پیش‌تر پردازش کرده بود"
    const val REASON_NOT_POSTED = "اعلان فرستاده نشد (اجازهٔ اعلان؟)"
    const val REASON_QUICK_DISMISSED = "اعلان فوری را پیش‌تر بسته بودید"
    const val REASON_SUSPICIOUS = "پیامک بانک خوانده نشد (اعلان کم‌صدا)"

    // ── برچسب‌های صفحه (ردیف «گزارش دریافت پیامک» در «مدیریت دسترسی‌ها») ───────────────────────────────────────────────

    const val TITLE = "گزارش دریافت پیامک"
    const val EMPTY = "هنوز رویدادی ثبت نشده است. پس از رسیدن پیامک بانکی، این‌جا می‌بینید کدام راه آن را گرفت."
    const val NOTE = "فقط روی همین گوشی نگه داشته می‌شود (آخرین ۳۰ رویداد، بی متن پیامک) و در پشتیبان یا گوگل درایو نمی‌رود."

    fun pathLabel(path: SmsReceivePath): String = when (path) {
        SmsReceivePath.RECEIVER -> "گیرندهٔ پیامک"
        SmsReceivePath.PERIODIC_SCAN -> "بررسی ۱۵ دقیقه‌ای"
        SmsReceivePath.APP_OPEN_SCAN -> "باز شدن برنامه"
        SmsReceivePath.BOOT_SCAN -> "روشن شدن گوشی"
    }

    fun resultLabel(result: SmsReceiveResult): String = when (result) {
        SmsReceiveResult.NOTIFIED -> "اعلان داده شد"
        SmsReceiveResult.DUPLICATE -> "تکراری"
        SmsReceiveResult.IGNORED -> "بی اعلان"
        SmsReceiveResult.TIMEOUT -> "دیر شد"
        SmsReceiveResult.ERROR -> "خطا"
    }

    /** «۱۴۰۵/۱۰/۱۱ · ۲۰:۱۶:۰۵» (رقم فارسی، منطقهٔ زمانی گوشی). */
    fun timeLabel(time: Long, zone: java.time.ZoneId): String {
        val t = java.time.Instant.ofEpochMilli(time).atZone(zone).toLocalTime()
        val clock = com.maymoney.app.domain.JalaliCalendar.toPersianDigits("%02d:%02d:%02d".format(java.util.Locale.ROOT, t.hour, t.minute, t.second))
        val date = BankSmsIngestRules.receivedAt(time, zone).split('/').let { p ->
            if (p.size == 3) p[0] + "/" + p[1].padStart(2, '۰') + "/" + p[2].padStart(2, '۰') else p.joinToString("/")
        }
        return "$date · $clock"
    }

    /** سطر دوم: مسیر · برنامه بسته/باز · بانک · فرستنده و مبلغ · دلیل. */
    fun detail(e: SmsReceiveLogEntry): String = listOfNotNull(
        pathLabel(e.path),
        if (e.cold) "برنامه بسته بود" else "برنامه در حافظه بود",
        e.bank?.takeIf { it.isNotBlank() } ?: if (e.senderMatched) "بانک شناخته شد" else "بانک شناخته نشد",
        if (e.parsed) "مبلغ خوانده شد" else "مبلغ خوانده نشد",
        e.reason?.takeIf { it.isNotBlank() },
    ).joinToString(" · ")

    /** خطا ⇒ دلیل کوتاه (نام کلاس و پیام، بی متن پیامک). */
    fun errorText(e: Throwable): String = clean((e::class.simpleName ?: "Error") + (e.message?.let { ": $it" } ?: ""))
}

package com.maymoney.app.domain.usecase.backup

import com.maymoney.app.domain.model.AutoBackupTrigger

/**
 * قاعده‌های خالص «پشتیبان خودکار روزانه» (قابلیت تازهٔ مالک ۲۰۲۶-۱۲-۳۱، B199؛ WebView چنین قابلیتی نداشت):
 * - نام فایل با تاریخ شمسی تهران: `mymoney-auto-1405-10-10.json` (یک فایل برای هر روز؛ اجرای دوباره در همان روز همان فایل را تازه می‌کند).
 * - نگه‌داری [KEEP] فایل تازه‌تر و حذف بقیه (ترتیب با تاریخ درون نام، نه زمان فایل).
 * - زمان اجرا: کار روزانه وقتی دست‌کم [DAILY_MIN_GAP_MS] از آخرین پشتیبان گذشته (کار دوره‌ای اندروید ممکن است کمی زودتر از ۲۴ ساعت
 *   برسد)؛ باز شدن برنامه فقط وقتی [APP_OPEN_GAP_MS] (۲۴ ساعت) گذشته؛ ساعت عقب‌رفته (آخرین > اکنون) ⇒ اجرا.
 */
object AutoBackupRules {
    const val KEEP = 7
    const val DIRECTORY = "auto-backups"
    const val PREFIX = "mymoney-auto-"
    const val SUFFIX = ".json"
    const val HOUR_MS = 60L * 60L * 1000L
    const val APP_OPEN_GAP_MS = 24L * HOUR_MS
    const val DAILY_MIN_GAP_MS = 20L * HOUR_MS

    private val NAME = Regex("^mymoney-auto-(\\d{4})-(\\d{2})-(\\d{2})\\.json$")
    private val SHAMSI = Regex("^(\\d{4})/(\\d{2})/(\\d{2})$")

    /** نام فایل روز [shamsiDate] (`1405/10/10`، رقم لاتین). */
    fun fileName(shamsiDate: String): String {
        val m = SHAMSI.matchEntire(shamsiDate.trim()) ?: throw IllegalArgumentException("not a yyyy/MM/dd Jalali date: $shamsiDate")
        val (y, mo, d) = m.destructured
        return "$PREFIX$y-$mo-$d$SUFFIX"
    }

    fun isAutoBackupName(name: String): Boolean = NAME.matches(name)

    /** تاریخ شمسی درون نام (`1405/10/10`) یا null. */
    fun dateOf(name: String): String? = NAME.matchEntire(name)?.destructured?.let { (y, m, d) -> "$y/$m/$d" }

    /** نام‌های پشتیبان خودکار، تازه‌ترین اول (نام‌های دیگر کنار گذاشته می‌شوند). */
    fun newestFirst(names: Collection<String>): List<String> = names.filter(::isAutoBackupName).sortedDescending()

    /** نام‌هایی که پس از نگه داشتن [keep] فایل تازه‌تر باید حذف شوند. */
    fun retentionVictims(names: Collection<String>, keep: Int = KEEP): List<String> = newestFirst(names).drop(keep.coerceAtLeast(0))

    /**
     * آیا اکنون پشتیبان بگیریم؟ [enabled] کلید کاربر؛ [firstRunDone] اجرای اول تمام شده؛ [lastMillis] زمان آخرین پشتیبان خودکار
     * (null = هرگز)؛ [nowMillis] اکنون.
     */
    fun isDue(trigger: AutoBackupTrigger, enabled: Boolean, firstRunDone: Boolean, lastMillis: Long?, nowMillis: Long): Boolean {
        if (!enabled || !firstRunDone) return false
        if (lastMillis == null || lastMillis > nowMillis) return true
        val gap = if (trigger == AutoBackupTrigger.DAILY_WORK) DAILY_MIN_GAP_MS else APP_OPEN_GAP_MS
        return nowMillis - lastMillis >= gap
    }

    /** پایگاه خالی (هیچ سرفصل و هیچ سند) ⇒ پشتیبانی گرفته نمی‌شود. */
    fun isEmpty(accounts: Int, documents: Int): Boolean = accounts <= 0 && documents <= 0

    /** مقدار ذخیره‌شدهٔ کلید روشن/خاموش: نبود ⇒ روشن (پیش‌فرض)، فقط "0" خاموش. */
    fun enabledFrom(raw: String?): Boolean = raw != "0"

    fun enabledValue(enabled: Boolean): String = if (enabled) "1" else "0"
}

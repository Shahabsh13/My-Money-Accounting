package com.maymoney.app.domain.usecase.backup

import com.maymoney.app.domain.model.AutoBackupTrigger

/**
 * قاعده‌های خالص «پشتیبان خودکار روزانه» (قابلیت تازهٔ مالک ۲۰۲۶-۱۲-۳۱، B199؛ WebView چنین قابلیتی نداشت):
 * - نام فایل (N20، تأیید مالک ۲۰۲۶-۱۲-۳۱): همان نام همهٔ پشتیبان‌ها [BackupNameRules] (`MyMoney_1405-10-10_17-53.json`)؛ نام قدیمی B199
 *   (`mymoney-auto-1405-10-10.json`، فایل‌های پیشین گوشی) همچنان شناخته، فهرست و در نگه‌داری شمرده می‌شود ([legacyFileName]).
 * - نگه‌داری [KEEP] فایل تازه‌تر و حذف بقیه (ترتیب با تاریخ/ساعت درون نام، نه زمان فایل؛ نام قدیمی = نیمه‌شب همان روز).
 * - زمان اجرا: کار روزانه وقتی دست‌کم [DAILY_MIN_GAP_MS] از آخرین پشتیبان گذشته (کار دوره‌ای اندروید ممکن است کمی زودتر از ۲۴ ساعت
 *   برسد)؛ باز شدن برنامه فقط وقتی [APP_OPEN_GAP_MS] (۲۴ ساعت) گذشته؛ ساعت عقب‌رفته (آخرین > اکنون) ⇒ اجرا.
 */
object AutoBackupRules {
    const val KEEP = 7
    const val DIRECTORY = "auto-backups"
    const val LEGACY_PREFIX = "mymoney-auto-"
    const val SUFFIX = ".json"
    const val HOUR_MS = 60L * 60L * 1000L
    const val APP_OPEN_GAP_MS = 24L * HOUR_MS
    const val DAILY_MIN_GAP_MS = 20L * HOUR_MS

    private val LEGACY_NAME = Regex("^mymoney-auto-(\\d{4})-(\\d{2})-(\\d{2})\\.json$")
    private val SHAMSI = Regex("^(\\d{4})/(\\d{2})/(\\d{2})$")

    /** نام قدیمی B199 روز [shamsiDate] (`1405/10/10`، رقم لاتین)؛ از N20 فقط برای شناختن فایل‌های پیشین. */
    fun legacyFileName(shamsiDate: String): String {
        val m = SHAMSI.matchEntire(shamsiDate.trim()) ?: throw IllegalArgumentException("not a yyyy/MM/dd Jalali date: $shamsiDate")
        val (y, mo, d) = m.destructured
        return "$LEGACY_PREFIX$y-$mo-$d$SUFFIX"
    }

    fun isAutoBackupName(name: String): Boolean = BackupNameRules.isBackupName(name) || LEGACY_NAME.matches(name)

    /** تاریخ شمسی درون نام (`1405/10/10`) یا null. */
    fun dateOf(name: String): String? =
        BackupNameRules.dateOf(name) ?: LEGACY_NAME.matchEntire(name)?.destructured?.let { (y, m, d) -> "$y/$m/$d" }

    /** ساعت درون نام تازه (`17:53`)؛ نام قدیمی ⇒ null. */
    fun timeOf(name: String): String? = BackupNameRules.timeOf(name)

    private fun sortKey(name: String): String? =
        BackupNameRules.sortKey(name) ?: LEGACY_NAME.matchEntire(name)?.destructured?.let { (y, m, d) -> "$y$m${d}000000" + "0000" }

    /** نام‌های پشتیبان خودکار، تازه‌ترین اول (نام‌های دیگر کنار گذاشته می‌شوند). */
    fun newestFirst(names: Collection<String>): List<String> =
        names.mapNotNull { n -> sortKey(n)?.let { it to n } }.sortedWith(compareByDescending<Pair<String, String>> { it.first }.thenByDescending { it.second }).map { it.second }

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

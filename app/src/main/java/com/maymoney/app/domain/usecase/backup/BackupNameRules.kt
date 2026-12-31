package com.maymoney.app.domain.usecase.backup

import com.maymoney.app.domain.model.BackupStamp

/**
 * N20 (تأیید مالک ۲۰۲۶-۱۲-۳۱): نام یکسان **همهٔ** فایل‌های پشتیبان (دستی «دانلود فایل پشتیبان (JSON)»، پشتیبان خودکار گوشی و پشتیبان ابری
 * گوگل): `MyMoney_<تاریخ شمسی تهران yyyy-MM-dd>_<HH-mm>.json`، مثلاً `MyMoney_1405-10-10_17-53.json`. فقط اگر نام تکراری باشد ثانیه
 * افزوده می‌شود (`MyMoney_1405-10-10_17-53-07.json`) و اگر باز هم تکراری بود پسوند شماره (`…_17-53-07_2.json`). نسخهٔ رمزگذاری‌شده همان
 * قرارداد پسوند پیشین (`.json`، مثل `hesabno-encrypted-backup-….json` اسکریپت 203) را نگه می‌دارد. رقم لاتین.
 */
object BackupNameRules {
    const val PREFIX = "MyMoney_"
    const val SUFFIX = ".json"

    private val NAME = Regex("^MyMoney_(\\d{4})-(\\d{2})-(\\d{2})_(\\d{2})-(\\d{2})(?:-(\\d{2}))?(?:_(\\d{1,4}))?\\.json$")
    private val FILE_STAMP = Regex("^(\\d{4})-(\\d{2})-(\\d{2})_(\\d{2})-(\\d{2})-(\\d{2})$")

    private fun parts(stamp: BackupStamp): List<String> =
        FILE_STAMP.matchEntire(stamp.fileStamp.trim())?.groupValues?.drop(1)
            ?: throw IllegalArgumentException("not a yyyy-MM-dd_HH-mm-ss Jalali file stamp: ${stamp.fileStamp}")

    /** نام پایه (بی ثانیه). */
    fun fileName(stamp: BackupStamp): String {
        val (y, mo, d, h, mi) = parts(stamp)
        return "$PREFIX$y-$mo-${d}_$h-$mi$SUFFIX"
    }

    /** نام پایه، وگرنه با ثانیه، وگرنه با پسوند شماره؛ هرگز یکی از [existing]. */
    fun uniqueName(stamp: BackupStamp, existing: Collection<String>): String {
        val taken = existing.toHashSet()
        val base = fileName(stamp)
        if (base !in taken) return base
        val p = parts(stamp)
        val withSeconds = "$PREFIX${p[0]}-${p[1]}-${p[2]}_${p[3]}-${p[4]}-${p[5]}"
        if ("$withSeconds$SUFFIX" !in taken) return "$withSeconds$SUFFIX"
        var n = 2
        while ("${withSeconds}_$n$SUFFIX" in taken) n++
        return "${withSeconds}_$n$SUFFIX"
    }

    fun isBackupName(name: String): Boolean = NAME.matches(name)

    /** تاریخ شمسی درون نام (`1405/10/10`) یا null. */
    fun dateOf(name: String): String? = NAME.matchEntire(name)?.groupValues?.let { "${it[1]}/${it[2]}/${it[3]}" }

    /** ساعت درون نام (`17:53`) یا null. */
    fun timeOf(name: String): String? = NAME.matchEntire(name)?.groupValues?.let { "${it[4]}:${it[5]}" }

    /**
     * کلید مرتب‌سازی زمانی (هم‌طول، پس مقایسهٔ رشته‌ای = ترتیب زمانی): `yyyyMMddHHmmss` + شمارهٔ چهاررقمی تکرار؛ null برای نام‌های دیگر.
     */
    fun sortKey(name: String): String? = NAME.matchEntire(name)?.groupValues?.let { g ->
        g[1] + g[2] + g[3] + g[4] + g[5] + g[6].ifEmpty { "00" } + g[7].ifEmpty { "0" }.padStart(4, '0')
    }
}

package com.maymoney.app.domain.usecase.cloud

import com.maymoney.app.domain.model.CloudBackupFile
import com.maymoney.app.domain.model.CloudSyncOutcome
import com.maymoney.app.domain.usecase.backup.BackupNameRules

/**
 * N20 (تأیید مالک ۲۰۲۶-۱۲-۳۱) — قاعده‌های خالص همگام‌سازی گوگل:
 * - ابر فقط [KEEP] (۱۰) پشتیبان آخر را نگه می‌دارد و بقیه حذف می‌شوند (فقط فایل‌هایی با نام پشتیبان My Money؛ فایل ناشناس دست نمی‌خورد).
 * - بارگذاری خودکار [DEBOUNCE_MS] پس از آخرین تغییر داده (چند تغییر پیاپی ⇒ یک بارگذاری).
 * - صف آفلاین: «تغییر ثبت‌شده» ([isPending]: شمارهٔ تغییر > شمارهٔ آخرین بارگذاری موفق) تا بارگذاری موفق می‌ماند؛ تلاش دوباره با
 *   تأخیر فزاینده ([backoffMs]) وقتی شبکه برمی‌گردد.
 * - گذرواژهٔ رمزگذاری دست‌کم [MIN_PASSPHRASE] نویسه (همان قاعدهٔ پشتیبان رمزگذاری‌شدهٔ 203).
 */
object CloudSyncRules {
    const val KEEP = 10
    const val DEBOUNCE_MS = 4_000L
    const val MIN_PASSPHRASE = 12
    const val BACKOFF_BASE_MS = 30_000L
    const val BACKOFF_MAX_MS = 60L * 60L * 1000L

    const val PASSPHRASE_SHORT = "برای رمزگذاری، گذرواژه‌ای با حداقل ۱۲ نویسه وارد کنید."

    /** فقط پشتیبان‌های My Money، تازه‌ترین اول (زمان تغییر درایو، سپس زمان درون نام). */
    fun newestFirst(files: Collection<CloudBackupFile>): List<CloudBackupFile> =
        files.filter { BackupNameRules.isBackupName(it.name) }
            .sortedWith(compareByDescending<CloudBackupFile> { it.modifiedMillis }.thenByDescending { BackupNameRules.sortKey(it.name) })

    /** فایل‌هایی که پس از نگه داشتن [keep] پشتیبان تازه‌تر حذف می‌شوند. */
    fun retentionVictims(files: Collection<CloudBackupFile>, keep: Int = KEEP): List<CloudBackupFile> = newestFirst(files).drop(keep.coerceAtLeast(0))

    fun latest(files: Collection<CloudBackupFile>): CloudBackupFile? = newestFirst(files).firstOrNull()

    /** شمارهٔ تغییر تازه: هرگز کمتر یا برابر قبلی (ساعت عقب‌رفته یا دو تغییر در یک میلی‌ثانیه). */
    fun nextChangeMark(previous: Long?, nowMillis: Long): Long = maxOf(nowMillis, (previous ?: 0L) + 1)

    fun isPending(changeMark: Long?, syncedMark: Long?): Boolean = changeMark != null && (syncedMark == null || changeMark > syncedMark)

    /** تأخیر تلاش [attempt] (۰ = اولین تکرار): ۳۰ ثانیه × ۲^n، سقف یک ساعت. */
    fun backoffMs(attempt: Int): Long {
        val n = attempt.coerceIn(0, 20)
        return (BACKOFF_BASE_MS shl n).coerceAtMost(BACKOFF_MAX_MS).let { if (it <= 0) BACKOFF_MAX_MS else it }
    }

    /** آیا نتیجه با تأخیر دوباره امتحان شود؟ فقط خطای شبکه (VPN/اینترنت) — ورود دوباره و خطای دیگر نه. */
    fun shouldRetry(outcome: CloudSyncOutcome): Boolean = outcome == CloudSyncOutcome.NETWORK_ERROR

    fun passphraseError(passphrase: String): String? = if (passphrase.length < MIN_PASSPHRASE) PASSPHRASE_SHORT else null

    fun outcomeFrom(raw: String?): CloudSyncOutcome? = raw?.let { r -> CloudSyncOutcome.values().firstOrNull { it.name == r } }
}

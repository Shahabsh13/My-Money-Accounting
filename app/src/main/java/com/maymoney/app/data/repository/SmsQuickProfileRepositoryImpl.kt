package com.maymoney.app.data.repository

import com.maymoney.app.domain.model.SmsQuickProfile
import com.maymoney.app.domain.repository.SmsQuickProfileRepository
import com.maymoney.app.domain.usecase.payambank.SmsQuickRules
import com.maymoney.app.data.local.file.FileLocks
import java.io.File

/**
 * B233: خلاصهٔ تنظیم‌های پیامک و کلیدهای «اعلان اول» در دو فایل کوچک در [dir] (نسخهٔ نصبی: `noBackupFilesDir`؛ بیرون از Room و هر
 * پشتیبان). گیرندهٔ پیامک این‌ها را بی باز کردن پایگاه می‌خواند.
 */
class SmsQuickProfileRepositoryImpl(dir: File) : SmsQuickProfileRepository {
    private val profileFile = File(dir, PROFILE_FILE)
    private val shownFile = File(dir, SHOWN_FILE)
    private val lock: Any = FileLocks.of(profileFile)

    override fun profile(): SmsQuickProfile? = synchronized(lock) {
        runCatching { if (profileFile.exists()) SmsQuickRules.decode(profileFile.readText(Charsets.UTF_8)) else null }.getOrNull()
    }

    override fun save(profile: SmsQuickProfile) {
        synchronized(lock) { runCatching { FileLocks.writeAtomic(profileFile, SmsQuickRules.encode(profile)) } }
    }

    private fun shown(): List<String> =
        runCatching { if (shownFile.exists()) shownFile.readText(Charsets.UTF_8).split('\n').filter { it.isNotBlank() } else emptyList() }.getOrDefault(emptyList())

    override fun markShown(key: String) {
        if (key.isBlank()) return
        synchronized(lock) {
            runCatching { FileLocks.writeAtomic(shownFile, (shown().filter { it != key } + key).takeLast(SHOWN_MAX).joinToString("\n")) }
        }
    }

    override fun wasShown(key: String): Boolean = synchronized(lock) { key in shown() }

    companion object {
        const val PROFILE_FILE = "sms_quick_profile.txt"
        const val SHOWN_FILE = "sms_quick_shown.txt"
        const val SHOWN_MAX = 100
    }
}

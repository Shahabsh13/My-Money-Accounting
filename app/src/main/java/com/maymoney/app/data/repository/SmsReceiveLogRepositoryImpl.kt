package com.maymoney.app.data.repository

import com.maymoney.app.domain.model.SmsReceiveLogEntry
import com.maymoney.app.domain.repository.SmsReceiveLogRepository
import com.maymoney.app.domain.usecase.payambank.SmsReceiveLogRules
import com.maymoney.app.data.local.file.FileLocks
import java.io.File

/**
 * B233: «گزارش دریافت پیامک» در یک فایل متنی کوچک ([file]، در نسخهٔ نصبی `noBackupFilesDir/sms_receive_log.txt`: نه Auto Backup
 * اندروید، نه پشتیبان JSON، نه گوگل درایو). بی Room تا گیرندهٔ پیامک با فرایند سرد هم در چند میلی‌ثانیه بنویسد. نوشتن اتمی
 * (فایل موقت + rename) زیر قفل همان مسیر در همهٔ نمونه‌های فرایند.
 */
class SmsReceiveLogRepositoryImpl(private val file: File) : SmsReceiveLogRepository {
    private val lock: Any = FileLocks.of(file)

    override fun entries(): List<SmsReceiveLogEntry> = synchronized(lock) {
        runCatching { if (file.exists()) SmsReceiveLogRules.decode(file.readText(Charsets.UTF_8)) else emptyList() }.getOrDefault(emptyList())
    }

    override fun add(entry: SmsReceiveLogEntry) {
        synchronized(lock) {
            runCatching { FileLocks.writeAtomic(file, SmsReceiveLogRules.encode(SmsReceiveLogRules.append(entries(), entry))) }
        }
    }

    override fun clear() {
        synchronized(lock) { runCatching { file.delete() } }
    }

    companion object {
        const val FILE_NAME = "sms_receive_log.txt"
    }
}

package com.maymoney.app.domain.repository

import com.maymoney.app.domain.model.BackupFilePreview
import com.maymoney.app.domain.model.BackupJsonExport
import com.maymoney.app.domain.model.BackupRestoreChoice
import com.maymoney.app.domain.model.BackupStamp
import com.maymoney.app.domain.model.BackupWriteResult
import com.maymoney.app.domain.model.ExportFile

/**
 * نوشتن‌های «پشتیبان‌گیری و بازیابی» (برش پشتیبان‌گیری نسخهٔ نصبی، تصمیم مالک ۲۰۲۶-۱۲-۲۹ ساعت ۱۵:۴۸) روی پایگاه Room (`maymoney.db` در
 * نسخهٔ نصبی، پایگاه پیش‌نمایش در debug؛ هرگز `kv_store`، هرگز `hesabno:currency`). بازیابی/ریست کل پایگاه را **در یک تراکنش** از نگاشت
 * localStorage تازه بازنویسی و پیش از پایان تراکنش بازخوانی و تطبیق می‌کند؛ هر ناهمخوانی ⇒ برگشت کامل (هیچ دادهٔ نیمه‌کاره).
 */
interface BackupWriteRepository {
    /** متن پشتیبان JSON (`ge` + `Q$`). */
    suspend fun manualBackup(stamp: BackupStamp): BackupJsonExport

    /** پس از ذخیرهٔ موفق: رکورد بایگانی (`Vo`) و `hesabno:last_backup_date` = [BackupStamp.createdAt]. */
    suspend fun recordManualBackup(stamp: BackupStamp, savedName: String, bytes: Int, accounts: Int, documents: Int)

    /** فقط `hesabno:last_backup_date` (همگام‌سازی درایو). */
    suspend fun markBackupDate(createdAt: String)

    /** فایل اکسل جامع (`Z$`) و رکورد بایگانی آن. */
    suspend fun excelBackup(stamp: BackupStamp): ExportFile

    /** فایل `downloadBackup` اسکریپت 108 (نام، متن). */
    suspend fun beforeResetBackup(timestamp: Long, isoDate: String): Pair<String, String>

    /** «سپر سلامت» فایل انتخاب‌شده؛ null یعنی فایل JSON پشتیبان My Money نیست. */
    suspend fun preview(text: String, today: String): BackupFilePreview?

    suspend fun restore(text: String, choice: BackupRestoreChoice, stamp: BackupStamp): BackupWriteResult

    /** گام بازیابی اجرای اول (217). */
    suspend fun onboardingRestore(text: String): BackupWriteResult

    suspend fun reset(): BackupWriteResult

    suspend fun hasResetSafety(): Boolean

    suspend fun restoreResetSafety(): BackupWriteResult

    /** (`hesabno:lock`, `hesabno:pin`) برای پرسش PIN ریست. */
    suspend fun lockState(): Pair<String?, String?>

    /** «تعمیر ایمن» (078) کلید خراب: فقط حذف BOM ابتدای JSON معتبر (B153)؛ null = تعمیر شد، وگرنه پیام WebView. */
    suspend fun safeRepair(key: String): String?

    /** (شمار سرفصل‌ها، شمار اسناد) فعلی برای پرسش جایگزینی کامل. */
    suspend fun counts(): Pair<Int, Int>
}

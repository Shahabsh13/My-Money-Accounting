package com.maymoney.app.domain.usecase.backup

import com.maymoney.app.domain.model.BackupPageSource
import com.maymoney.app.domain.model.BackupPageView

/**
 * قواعد زبانهٔ «پشتیبان‌گیری» پنجرهٔ `vq` (بند ۷): «آخرین پشتیبان‌گیری کامل» = `hesabno:last_backup_date` اگر truthy وگرنه
 * «تاکنون پشتیبان گرفته نشده است»؛ «N سند فعال» = `transactions.length`؛ درایو = `readGdStatus` (نام پیش‌فرض
 * `MyMoney-GoogleDrive-Backup.json`، همگام‌سازی خالی). هیچ چیز نوشته نمی‌شود (WebView با باز شدن پنجره
 * `hesabno:local_snapshots` را بازنویسی و `hesabno:currency` را می‌خواند؛ Native هیچ‌کدام).
 */
object BackupPageRules {
    const val NO_BACKUP = "تاکنون پشتیبان گرفته نشده است"
    const val DEFAULT_DRIVE_FILE = "MyMoney-GoogleDrive-Backup.json"

    fun view(source: BackupPageSource): BackupPageView {
        val last = source.lastBackupDate?.takeIf { it.isNotEmpty() }
        return BackupPageView(
            lastBackupText = last ?: NO_BACKUP,
            hasBackup = last != null,
            documentCount = source.documentCount,
            driveConnected = source.drive.connected,
            driveFileName = source.drive.fileName.ifEmpty { DEFAULT_DRIVE_FILE },
            driveLastSync = source.drive.lastSync,
        )
    }
}

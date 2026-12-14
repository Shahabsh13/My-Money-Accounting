package com.maymoney.app.domain.model

/**
 * دادهٔ خام پنجرهٔ «پشتیبان‌گیری و بازیابی داده‌ها» (بند ۷، `vq`): [lastBackupDate] مقدار `hesabno:last_backup_date`،
 * [documentCount] شمار اسناد (`transactions.length`) و [drive] وضعیت گوگل درایو. `hesabno:currency` و
 * `hesabno:local_snapshots` خوانده نمی‌شوند.
 */
data class BackupPageSource(
    val lastBackupDate: String?,
    val documentCount: Int,
    val drive: CloudDriveStatus,
)

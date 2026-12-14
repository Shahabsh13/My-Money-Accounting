package com.maymoney.app.domain.model

/**
 * نمای زبانهٔ «پشتیبان‌گیری» (بند ۷): [lastBackupText] متن «آخرین پشتیبان‌گیری کامل» (مقدار ذخیره‌شده یا «تاکنون پشتیبان
 * گرفته نشده است»)، [hasBackup]، [documentCount] (برای «N سند فعال»)، و وضعیت درایو ([driveConnected]، [driveFileName]،
 * [driveLastSync] خام `yyyy/MM/dd HH:mm` یا خالی).
 */
data class BackupPageView(
    val lastBackupText: String,
    val hasBackup: Boolean,
    val documentCount: Int,
    val driveConnected: Boolean,
    val driveFileName: String,
    val driveLastSync: String,
)

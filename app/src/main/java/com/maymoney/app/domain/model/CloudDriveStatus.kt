package com.maymoney.app.domain.model

/**
 * وضعیت اتصال پشتیبان گوگل درایو، همان خروجی `HnBridge.getCloudDriveStatus` در `MainActivity` (کلیدهای `cloud_drive_uri`،
 * `cloud_drive_name` و `cloud_drive_last_sync` در `hesabno_cloud_prefs`): [connected] اگر URI ناخالی است، [fileName] (پیش‌فرض
 * `MyMoney-GoogleDrive-Backup.json`) و [lastSync] (`yyyy/MM/dd HH:mm` یا خالی). فقط خوانده می‌شود.
 */
data class CloudDriveStatus(
    val connected: Boolean,
    val fileName: String,
    val lastSync: String,
)

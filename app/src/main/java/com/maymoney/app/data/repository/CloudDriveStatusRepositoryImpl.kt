package com.maymoney.app.data.repository

import com.maymoney.app.domain.model.CloudDriveStatus
import com.maymoney.app.domain.repository.CloudDriveStatusRepository

/**
 * وضعیت گوگل درایو با همان قاعدهٔ `HnBridge.getCloudDriveStatus` (`MainActivity`): [readPref] فقط `getString` روی
 * `hesabno_cloud_prefs` است (از `AppContainer`)؛ هیچ `edit()`، اتصال، همگام‌سازی یا قطع. متصل = `cloud_drive_uri` ناخالی.
 */
class CloudDriveStatusRepositoryImpl(private val readPref: (key: String) -> String?) : CloudDriveStatusRepository {
    override fun current(): CloudDriveStatus {
        val uri = readPref(KEY_URI).orEmpty()
        return CloudDriveStatus(
            connected = uri.isNotEmpty(),
            fileName = readPref(KEY_NAME) ?: DEFAULT_NAME,
            lastSync = readPref(KEY_LAST_SYNC).orEmpty(),
        )
    }

    companion object {
        const val PREFS = "hesabno_cloud_prefs"
        const val KEY_URI = "cloud_drive_uri"
        const val KEY_NAME = "cloud_drive_name"
        const val KEY_LAST_SYNC = "cloud_drive_last_sync"
        const val DEFAULT_NAME = "MyMoney-GoogleDrive-Backup.json"
    }
}

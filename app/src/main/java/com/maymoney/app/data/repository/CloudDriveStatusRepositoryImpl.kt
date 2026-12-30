package com.maymoney.app.data.repository

import com.maymoney.app.domain.model.CloudDriveStatus
import com.maymoney.app.domain.model.DevicePreferenceKey
import com.maymoney.app.domain.repository.CloudDriveStatusRepository

/**
 * وضعیت گوگل درایو با همان قاعدهٔ `HnBridge.getCloudDriveStatus` (`MainActivity`): [readPref] فقط خواندن کلیدهای اتصال درایو است
 * (از فاز D، D-1: `device_preferences` Room از راه `AppContainer.devicePreferences`؛ پیش‌تر `hesabno_cloud_prefs`)؛ هیچ نوشتن،
 * اتصال، همگام‌سازی یا قطع. متصل = `cloud_drive_uri` ناخالی.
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
        const val KEY_URI = DevicePreferenceKey.CLOUD_DRIVE_URI
        const val KEY_NAME = DevicePreferenceKey.CLOUD_DRIVE_NAME
        const val KEY_LAST_SYNC = DevicePreferenceKey.CLOUD_DRIVE_LAST_SYNC
        const val DEFAULT_NAME = "MyMoney-GoogleDrive-Backup.json"
    }
}

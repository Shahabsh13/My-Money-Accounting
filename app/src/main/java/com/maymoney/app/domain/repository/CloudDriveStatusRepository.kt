package com.maymoney.app.domain.repository

import com.maymoney.app.domain.model.CloudDriveStatus

/** وضعیت فقط-خواندنی اتصال گوگل درایو (همان `HnBridge.getCloudDriveStatus`). هیچ اتصال، همگام‌سازی یا قطعی انجام نمی‌دهد. */
interface CloudDriveStatusRepository {
    /** وضعیت فعلی از `hesabno_cloud_prefs`. */
    fun current(): CloudDriveStatus
}

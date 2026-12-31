package com.maymoney.app.domain.repository

import com.maymoney.app.domain.model.CloudBackupFile

/**
 * N20: پوشهٔ پنهان برنامه در گوگل درایو (`appDataFolder`، دامنهٔ `drive.appdata`) با توکن دسترسی کاربر. هر خطا
 * [com.maymoney.app.domain.model.CloudDriveException] است.
 */
interface CloudDriveRepository {
    suspend fun list(token: String): List<CloudBackupFile>
    suspend fun upload(token: String, name: String, text: String): CloudBackupFile
    suspend fun download(token: String, id: String): String
    /** حذف؛ فایلِ از پیش حذف‌شده (۴۰۴) خطا نیست. */
    suspend fun delete(token: String, id: String)
}

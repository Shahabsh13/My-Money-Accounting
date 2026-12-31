package com.maymoney.app.domain.repository

import com.maymoney.app.domain.model.AutoBackupFile

/**
 * پوشهٔ «پشتیبان خودکار» در حافظهٔ خصوصی برنامه (`filesDir/auto-backups`؛ B199). فقط فایل‌های JSON پشتیبان؛ هیچ دادهٔ دیگری،
 * هرگز `kv_store` و هرگز `hesabno:currency`. نوشتن اتمی است (فایل موقت ⇒ تغییر نام) تا فایل نیمه‌کاره هرگز دیده نشود.
 */
interface AutoBackupFileRepository {
    /** همهٔ فایل‌های پوشه با نام پشتیبان خودکار (ترتیب دلخواه). */
    suspend fun list(): List<AutoBackupFile>

    /** نوشتن/جایگزینی [name] با [text]؛ false = خطای نوشتن. */
    suspend fun write(name: String, text: String): Boolean

    /** متن [name] یا null (نبود/خطا). */
    suspend fun read(name: String): String?

    /** حذف [name] (نبود ⇒ هیچ). */
    suspend fun delete(name: String)
}

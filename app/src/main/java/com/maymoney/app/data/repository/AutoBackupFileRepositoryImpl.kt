package com.maymoney.app.data.repository

import com.maymoney.app.domain.model.AutoBackupFile
import com.maymoney.app.domain.repository.AutoBackupFileRepository
import com.maymoney.app.domain.usecase.backup.AutoBackupRules
import java.io.File
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * پوشهٔ پشتیبان خودکار روی دیسک ([directory] = `filesDir/auto-backups` برنامهٔ نصبی؛ پیش‌نمایش debug پوشهٔ جدای خودش). فقط نام‌های
 * [AutoBackupRules.isAutoBackupName] خوانده/نوشته/حذف می‌شوند؛ نوشتن در `<name>.tmp` و سپس تغییر نام (فایل نیمه‌کاره هرگز نام پشتیبان را ندارد).
 */
class AutoBackupFileRepositoryImpl(
    private val directory: File,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : AutoBackupFileRepository {
    override suspend fun list(): List<AutoBackupFile> = withContext(io) {
        directory.listFiles().orEmpty()
            .filter { it.isFile && AutoBackupRules.isAutoBackupName(it.name) }
            .map { AutoBackupFile(it.name, it.length(), it.lastModified()) }
    }

    override suspend fun write(name: String, text: String): Boolean = withContext(io) {
        if (!AutoBackupRules.isAutoBackupName(name)) return@withContext false
        runCatching {
            if (!directory.isDirectory && !directory.mkdirs()) error("cannot create $directory")
            val tmp = File(directory, "$name.tmp")
            tmp.writeText(text, Charsets.UTF_8)
            val target = File(directory, name)
            if (!tmp.renameTo(target)) {
                target.delete()
                if (!tmp.renameTo(target)) { tmp.delete(); error("cannot move $tmp") }
            }
            true
        }.getOrDefault(false)
    }

    override suspend fun read(name: String): String? = withContext(io) {
        if (!AutoBackupRules.isAutoBackupName(name)) return@withContext null
        runCatching { File(directory, name).takeIf { it.isFile }?.readText(Charsets.UTF_8) }.getOrNull()
    }

    override suspend fun delete(name: String) {
        withContext(io) { if (AutoBackupRules.isAutoBackupName(name)) File(directory, name).delete() }
    }
}

package com.maymoney.app.data.repository

import com.maymoney.app.data.local.dao.StoredValueDao
import com.maymoney.app.data.local.entity.StoredValueEntity
import com.maymoney.app.data.mapper.ExportedFilesWriteMapper
import com.maymoney.app.domain.model.ExportedFileDraft
import com.maymoney.app.domain.model.ExportedFileSaveSource
import com.maymoney.app.domain.repository.ExportedFilesWriteRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * `hesabno:exported_files` در `stored_values` پایگاه پیش‌نمایش Native (همان کلید WebView؛ هرگز `kv_store`). [io] پیش‌فرض
 * `Dispatchers.IO`؛ آزمون‌ها `Dispatchers.Unconfined` می‌دهند تا نوشتن هم‌زمان با کنش ViewModel دیده شود (مثل `SettingsWriteRepositoryImpl`).
 */
class ExportedFilesWriteRepositoryImpl(
    private val dao: StoredValueDao,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : ExportedFilesWriteRepository {
    override suspend fun prepend(record: ExportedFileDraft) = withContext(io) {
        dao.upsert(StoredValueEntity(KEY, ExportedFilesWriteMapper.prepend(dao.get(KEY)?.rawValue, record)))
    }

    override suspend fun delete(position: Int): Boolean = withContext(io) {
        val next = ExportedFilesWriteMapper.delete(dao.get(KEY)?.rawValue, position) ?: return@withContext false
        dao.upsert(StoredValueEntity(KEY, next))
        true
    }

    override suspend fun clear() = withContext(io) { dao.delete(KEY) }

    override suspend fun saveSource(position: Int): ExportedFileSaveSource? = withContext(io) {
        ExportedFilesWriteMapper.saveSource(dao.get(KEY)?.rawValue, position)
    }

    companion object {
        const val KEY = BackupPageRepositoryImpl.KEY_EXPORTED_FILES
    }
}

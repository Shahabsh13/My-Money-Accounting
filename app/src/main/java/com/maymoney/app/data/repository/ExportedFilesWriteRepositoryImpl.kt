package com.maymoney.app.data.repository

import com.maymoney.app.data.local.dao.StoredValueDao
import com.maymoney.app.data.local.entity.StoredValueEntity
import com.maymoney.app.data.mapper.ExportedFilesWriteMapper
import com.maymoney.app.domain.model.ExportedFileDraft
import com.maymoney.app.domain.model.ExportedFileSaveSource
import com.maymoney.app.domain.repository.ExportedFilesWriteRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** `hesabno:exported_files` در `stored_values` پایگاه پیش‌نمایش Native (همان کلید WebView؛ هرگز `kv_store`). */
class ExportedFilesWriteRepositoryImpl(private val dao: StoredValueDao) : ExportedFilesWriteRepository {
    override suspend fun prepend(record: ExportedFileDraft) = withContext(Dispatchers.IO) {
        dao.upsert(StoredValueEntity(KEY, ExportedFilesWriteMapper.prepend(dao.get(KEY)?.rawValue, record)))
    }

    override suspend fun delete(position: Int): Boolean = withContext(Dispatchers.IO) {
        val next = ExportedFilesWriteMapper.delete(dao.get(KEY)?.rawValue, position) ?: return@withContext false
        dao.upsert(StoredValueEntity(KEY, next))
        true
    }

    override suspend fun clear() = withContext(Dispatchers.IO) { dao.delete(KEY) }

    override suspend fun saveSource(position: Int): ExportedFileSaveSource? = withContext(Dispatchers.IO) {
        ExportedFilesWriteMapper.saveSource(dao.get(KEY)?.rawValue, position)
    }

    companion object {
        const val KEY = BackupPageRepositoryImpl.KEY_EXPORTED_FILES
    }
}

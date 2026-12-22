package com.maymoney.app.data.repository

import com.maymoney.app.data.local.dao.ShortcutDao
import com.maymoney.app.data.mapper.toEntity
import com.maymoney.app.domain.model.Shortcut
import com.maymoney.app.domain.repository.ShortcutWriteRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** میانبر «ذخیره به عنوان میانبر در داشبورد» (فاز C، C-2) فقط در جدول `shortcuts` پایگاه دادهٔ Native؛ هرگز `kv_store`. */
class ShortcutWriteRepositoryImpl(private val dao: ShortcutDao) : ShortcutWriteRepository {
    override suspend fun count(): Int = withContext(Dispatchers.IO) { dao.count() }

    override suspend fun append(shortcut: Shortcut) = withContext(Dispatchers.IO) { dao.insertAll(listOf(shortcut.toEntity())) }
}

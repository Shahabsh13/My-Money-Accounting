package com.maymoney.app.exports

import com.maymoney.app.data.local.dao.StoredValueDao
import com.maymoney.app.data.local.entity.StoredValueEntity
import com.maymoney.app.data.mapper.ExportedFilesJsonMapper
import com.maymoney.app.data.repository.BankLogoRepositoryImpl
import com.maymoney.app.data.repository.ExportedFilesWriteRepositoryImpl
import com.maymoney.app.domain.usecase.cheques.ChequePageRules
import com.maymoney.app.domain.usecase.exports.EditExportedFilesUseCase
import com.maymoney.app.ui.feature.backup.BackupTestData
import com.maymoney.app.ui.feature.exported.ExportedFilesViewModel

/**
 * جدول `stored_values` درون‌حافظه (پیاده‌سازی [StoredValueDao]) برای آزمون‌های نوشتن «فایل‌های خروجی» (فاز C، C-9b): مخزن و use case
 * واقعی ([ExportedFilesWriteRepositoryImpl]، [EditExportedFilesUseCase]) و صفحهٔ [ExportedFilesViewModel] که از همین جدول می‌خواند.
 * `hesabno:currency = toman` هست تا ثابت شود خوانده/نوشته نمی‌شود.
 */
class ExportedFilesWriteTestStore(initial: String? = BackupTestData.exportedRaw, theme: String? = null) : StoredValueDao {
    val values = LinkedHashMap<String, String>().apply {
        put("hesabno:currency", "toman")
        if (initial != null) put(KEY, initial)
        if (theme != null) put("hesabno:theme", theme)
    }
    val writtenKeys = mutableListOf<String>()

    override suspend fun upsert(value: StoredValueEntity) { writtenKeys += value.storageKey; values[value.storageKey] = value.rawValue }
    override suspend fun upsertAll(values: List<StoredValueEntity>) = values.forEach { upsert(it) }
    override suspend fun get(storageKey: String): StoredValueEntity? = values[storageKey]?.let { StoredValueEntity(storageKey, it) }
    override suspend fun getAll(): List<StoredValueEntity> = values.map { StoredValueEntity(it.key, it.value) }.sortedBy { it.storageKey }
    override suspend fun count(): Int = values.size
    override suspend fun deleteAll() = values.clear()
    override suspend fun delete(storageKey: String) { writtenKeys += storageKey; values.remove(storageKey) }

    val raw: String? get() = values[KEY]

    val edit = EditExportedFilesUseCase(ExportedFilesWriteRepositoryImpl(this, kotlinx.coroutines.Dispatchers.Unconfined))

    val stored = BackupTestData.Stored(values)

    fun viewModel(): ExportedFilesViewModel = ExportedFilesViewModel(
        getFiles = { ExportedFilesJsonMapper.fromJson(values[KEY]) },
        getLogos = { list ->
            list.flatMap { f -> f.summaryStats.map { it.second } }.toSet().mapNotNull { v ->
                ChequePageRules.bankLogoKey(v)?.let { k -> BackupTestData.logoTable[k]?.let(BankLogoRepositoryImpl::decode)?.let { v to it } }
            }.toMap()
        },
        storedValues = stored,
        today = { BackupTestData.today },
        edit = edit,
    )

    companion object {
        const val KEY = "hesabno:exported_files"
    }
}

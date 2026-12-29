package com.maymoney.app.homewidgets

import com.maymoney.app.data.local.dao.StoredValueDao
import com.maymoney.app.data.local.entity.StoredValueEntity
import com.maymoney.app.data.repository.HomeDisplayWriteRepositoryImpl
import com.maymoney.app.domain.model.StoredValue
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.usecase.home.EditHomeDisplayUseCase
import com.maymoney.app.ui.feature.homewidgets.HomeWidgetsViewModel
import kotlinx.coroutines.Dispatchers

/**
 * `stored_values` درون‌حافظه برای آزمون‌های «تنظیمات صفحه اول» و ترجیح‌های نمایشی خانه (فاز C، C-8b): [HomeDisplayWriteRepositoryImpl]
 * **واقعی** روی یک `StoredValueDao` جعلی، [EditHomeDisplayUseCase] و [HomeWidgetsViewModel] واقعی. خواندن یا نوشتن `hesabno:currency`
 * آزمون را می‌شکند.
 */
class HomeWidgetsWriteTestStore(seed: Map<String, String>) {
    val values = LinkedHashMap(seed)
    var upserts = 0

    val dao = object : StoredValueDao {
        override suspend fun upsert(value: StoredValueEntity) {
            check(value.storageKey != CURRENCY) { "Native must never write hesabno:currency" }
            upserts++
            values[value.storageKey] = value.rawValue
        }
        override suspend fun upsertAll(values: List<StoredValueEntity>) {
            values.forEach { upsert(it) }
        }
        override suspend fun get(storageKey: String): StoredValueEntity? {
            check(storageKey != CURRENCY) { "Native must never read hesabno:currency" }
            return values[storageKey]?.let { StoredValueEntity(storageKey, it) }
        }
        override suspend fun getAll(): List<StoredValueEntity> = error("getAll must not be used")
        override suspend fun count(): Int = values.size
        override suspend fun deleteAll() = error("deleteAll must not be used")
        override suspend fun delete(storageKey: String) = error("delete must not be used")
    }

    private val stored = object : StoredValueRepository {
        override suspend fun get(storageKey: String) = values[storageKey]?.let { StoredValue(storageKey, it) }
        override suspend fun getAll() = values.map { StoredValue(it.key, it.value) }
        override suspend fun save(value: StoredValue) = error("read-only here")
    }

    val repository = HomeDisplayWriteRepositoryImpl(dao, io = Dispatchers.Unconfined)
    val edit = EditHomeDisplayUseCase(repository)
    val vm = HomeWidgetsViewModel(edit, stored)

    companion object {
        const val CURRENCY = "hesabno:currency"
    }
}

package com.maymoney.app.data.repository

import com.maymoney.app.data.local.dao.StoredValueDao
import com.maymoney.app.data.mapper.toDomain
import com.maymoney.app.data.mapper.toEntity
import com.maymoney.app.domain.model.StoredValue
import com.maymoney.app.domain.repository.StoredValueRepository

/** پیاده‌سازی Room برای [StoredValueRepository]. */
class StoredValueRepositoryImpl(private val dao: StoredValueDao) : StoredValueRepository {
    override suspend fun get(storageKey: String): StoredValue? = dao.get(storageKey)?.toDomain()

    override suspend fun getAll(): List<StoredValue> = dao.getAll().map { it.toDomain() }

    override suspend fun save(value: StoredValue) = dao.upsert(value.toEntity())
}

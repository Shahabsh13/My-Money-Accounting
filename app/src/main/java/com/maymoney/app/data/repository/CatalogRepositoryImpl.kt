package com.maymoney.app.data.repository

import com.maymoney.app.data.local.dao.CatalogItemDao
import com.maymoney.app.data.local.dao.CatalogMetaDao
import com.maymoney.app.data.local.db.TransactionRunner
import com.maymoney.app.data.mapper.toDomain
import com.maymoney.app.data.mapper.toEntity
import com.maymoney.app.domain.model.CatalogItem
import com.maymoney.app.domain.model.CatalogMeta
import com.maymoney.app.domain.repository.CatalogRepository

/** پیاده‌سازی Room برای [CatalogRepository]. */
class CatalogRepositoryImpl(
    private val itemDao: CatalogItemDao,
    private val metaDao: CatalogMetaDao,
    private val transactionRunner: TransactionRunner,
) : CatalogRepository {
    override suspend fun getItems(sourceKey: String): List<CatalogItem> =
        itemDao.getBySource(sourceKey).map { it.toDomain() }

    override suspend fun replaceItems(sourceKey: String, items: List<CatalogItem>) = transactionRunner.inTransaction {
        itemDao.deleteBySource(sourceKey)
        itemDao.insertAll(items.map { it.copy(sourceKey = sourceKey).toEntity() })
    }

    override suspend fun getMeta(sourceKey: String): List<CatalogMeta> =
        metaDao.getBySource(sourceKey).map { it.toDomain() }

    override suspend fun replaceMeta(sourceKey: String, meta: List<CatalogMeta>) = transactionRunner.inTransaction {
        metaDao.deleteBySource(sourceKey)
        metaDao.insertAll(meta.map { it.copy(sourceKey = sourceKey).toEntity() })
    }
}

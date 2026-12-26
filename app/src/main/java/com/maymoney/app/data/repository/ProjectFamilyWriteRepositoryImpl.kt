package com.maymoney.app.data.repository

import com.maymoney.app.data.local.dao.CatalogItemDao
import com.maymoney.app.data.local.dao.CatalogMetaDao
import com.maymoney.app.data.local.dao.ProjectFamilyDao
import com.maymoney.app.data.local.db.TransactionRunner
import com.maymoney.app.data.mapper.ProjectFamilyPageMapper
import com.maymoney.app.data.mapper.ProjectFamilyWriteMapper
import com.maymoney.app.data.mapper.toDomain
import com.maymoney.app.data.migration.LegacyStorageKeys
import com.maymoney.app.domain.model.CatalogItem
import com.maymoney.app.domain.model.CatalogMeta
import com.maymoney.app.domain.model.ProjectFamilyCatalog
import com.maymoney.app.domain.model.ProjectFamilyTab
import com.maymoney.app.domain.repository.ProjectFamilyWriteRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * نوشتن Room فهرست پروژه‌ها/اعضای خانواده (فاز C، C-7b) فقط در `maymoney_native.db` (`catalog_items`، `catalog_meta`)؛ هرگز
 * `kv_store`. هر جایگزینی (فهرست، کلید قدیمی اعضا و فراداده) در یک تراکنش Room. نام‌های به‌کاررفته فقط از ستون‌های صریح
 * `project`/`familyMember` اسناد خوانده می‌شوند.
 */
class ProjectFamilyWriteRepositoryImpl(
    private val itemDao: CatalogItemDao,
    private val metaDao: CatalogMetaDao,
    private val documents: ProjectFamilyDao,
    private val runner: TransactionRunner,
    /** آزمون‌های ViewModel همان dispatcher اصلی را می‌دهند تا نوشتن هم‌گام بماند. */
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ProjectFamilyWriteRepository {
    override suspend fun catalog(tab: ProjectFamilyTab): ProjectFamilyCatalog = withContext(ioDispatcher) {
        val projects = tab == ProjectFamilyTab.PROJECTS
        val rows = if (projects) {
            itemDao.getBySource(LegacyStorageKeys.PROJECTS)
        } else {
            itemDao.getBySource(LegacyStorageKeys.FAMILY_MEMBERS).ifEmpty { itemDao.getBySource(LegacyStorageKeys.FAMILY_MEMBERS_LEGACY) }
        }
        val meta = metaDao.getBySource(if (projects) LegacyStorageKeys.PROJECT_META else LegacyStorageKeys.FAMILY_MEMBER_META)
        ProjectFamilyCatalog(
            tab = tab,
            items = rows.map { it.toDomain() },
            entries = rows.map(ProjectFamilyPageMapper::entry),
            meta = meta.map { it.toDomain() },
            metaRecords = meta.map(ProjectFamilyPageMapper::meta),
            documentNames = if (projects) documents.documentProjects() else documents.documentFamilyMembers(),
        )
    }

    override suspend fun replace(tab: ProjectFamilyTab, items: List<CatalogItem>, meta: List<CatalogMeta>) = withContext(ioDispatcher) {
        val projects = tab == ProjectFamilyTab.PROJECTS
        val itemKeys = if (projects) listOf(LegacyStorageKeys.PROJECTS) else listOf(LegacyStorageKeys.FAMILY_MEMBERS, LegacyStorageKeys.FAMILY_MEMBERS_LEGACY)
        val metaKey = if (projects) LegacyStorageKeys.PROJECT_META else LegacyStorageKeys.FAMILY_MEMBER_META
        runner.inTransaction {
            for (key in itemKeys) {
                itemDao.deleteBySource(key)
                itemDao.insertAll(items.mapIndexed { i, it -> ProjectFamilyWriteMapper.item(it, key, i) })
            }
            metaDao.deleteBySource(metaKey)
            metaDao.insertAll(meta.mapIndexed { i, it -> ProjectFamilyWriteMapper.meta(it, metaKey, i) })
        }
    }
}

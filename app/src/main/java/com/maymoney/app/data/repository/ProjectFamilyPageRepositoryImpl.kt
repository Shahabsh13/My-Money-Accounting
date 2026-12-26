package com.maymoney.app.data.repository

import com.maymoney.app.data.local.dao.CatalogItemDao
import com.maymoney.app.data.local.dao.CatalogMetaDao
import com.maymoney.app.data.local.dao.ProjectFamilyDao
import com.maymoney.app.data.mapper.ProjectFamilyPageMapper
import com.maymoney.app.data.migration.LegacyStorageKeys
import com.maymoney.app.domain.model.ProjectFamilyEntry
import com.maymoney.app.domain.model.ProjectFamilyMetaRecord
import com.maymoney.app.domain.repository.ProjectFamilyPageRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * خواندن فقط-خواندنی جدول‌های `catalog_items`، `catalog_meta` و نام‌های متمایز `project`/`familyMember` جدول `transactions`
 * برای صفحهٔ «مدیریت پروژه و خانواده» (بند ۴). هیچ متد نوشتنی صدا زده نمی‌شود؛ نوشتن‌ها (C-7b) در
 * [ProjectFamilyWriteRepositoryImpl] است.
 */
class ProjectFamilyPageRepositoryImpl(
    private val items: CatalogItemDao,
    private val metaDao: CatalogMetaDao,
    private val documents: ProjectFamilyDao,
    /** آزمون‌های ViewModel (C-7b) همان dispatcher اصلی را می‌دهند تا خواندن پس از نوشتن هم‌گام بماند. */
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ProjectFamilyPageRepository {
    override suspend fun getProjects(): List<ProjectFamilyEntry> = entries(LegacyStorageKeys.PROJECTS)

    override suspend fun getFamilyMembers(): List<ProjectFamilyEntry> = entries(LegacyStorageKeys.FAMILY_MEMBERS)

    override suspend fun getLegacyFamilyMembers(): List<ProjectFamilyEntry> = entries(LegacyStorageKeys.FAMILY_MEMBERS_LEGACY)

    override suspend fun getProjectMeta(): List<ProjectFamilyMetaRecord> = meta(LegacyStorageKeys.PROJECT_META)

    override suspend fun getFamilyMemberMeta(): List<ProjectFamilyMetaRecord> = meta(LegacyStorageKeys.FAMILY_MEMBER_META)

    override suspend fun getDocumentProjects(): List<String> = withContext(ioDispatcher) { documents.documentProjects() }

    override suspend fun getDocumentFamilyMembers(): List<String> = withContext(ioDispatcher) { documents.documentFamilyMembers() }

    private suspend fun entries(key: String) = withContext(ioDispatcher) { items.getBySource(key).map(ProjectFamilyPageMapper::entry) }

    private suspend fun meta(key: String) = withContext(ioDispatcher) { metaDao.getBySource(key).map(ProjectFamilyPageMapper::meta) }
}

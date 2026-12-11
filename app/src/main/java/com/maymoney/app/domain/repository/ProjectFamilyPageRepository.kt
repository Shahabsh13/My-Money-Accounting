package com.maymoney.app.domain.repository

import com.maymoney.app.domain.model.ProjectFamilyEntry
import com.maymoney.app.domain.model.ProjectFamilyMetaRecord

/** خواندن فقط-خواندنی دادهٔ صفحهٔ «مدیریت پروژه و خانواده» (بند ۴). هیچ متد نوشتنی ندارد. */
interface ProjectFamilyPageRepository {
    /** اقلام `hesabno:projects` به ترتیب اصلی. */
    suspend fun getProjects(): List<ProjectFamilyEntry>

    /** اقلام کلید اصلی `hesabno:familyMembers` به ترتیب اصلی. */
    suspend fun getFamilyMembers(): List<ProjectFamilyEntry>

    /** اقلام کلید قدیمی `hesabno:family_members` به ترتیب اصلی. */
    suspend fun getLegacyFamilyMembers(): List<ProjectFamilyEntry>

    /** فرادادهٔ `hesabno:projectMeta`. */
    suspend fun getProjectMeta(): List<ProjectFamilyMetaRecord>

    /** فرادادهٔ `hesabno:familyMemberMeta`. */
    suspend fun getFamilyMemberMeta(): List<ProjectFamilyMetaRecord>

    /** مقدارهای متمایز ناخالی ستون `project` اسناد (فقط همین ستون، نه کل اسناد). */
    suspend fun getDocumentProjects(): List<String>

    /** مقدارهای متمایز ناخالی ستون `familyMember` اسناد. */
    suspend fun getDocumentFamilyMembers(): List<String>
}

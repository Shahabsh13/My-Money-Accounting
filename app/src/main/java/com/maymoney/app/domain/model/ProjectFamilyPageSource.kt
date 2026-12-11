package com.maymoney.app.domain.model

/**
 * دادهٔ خام فقط-خواندنی صفحهٔ «مدیریت پروژه و خانواده» (بند ۴).
 *
 * @property familyMembers کلید اصلی `hesabno:familyMembers`.
 * @property legacyFamilyMembers کلید قدیمی `hesabno:family_members`.
 * @property documentProjects مقدارهای متمایز ناخالی `project` اسناد (`hesabno:transactions`) برای نشان «استفاده‌شده در سند».
 * @property documentFamilyMembers مقدارهای متمایز ناخالی `familyMember` اسناد.
 */
data class ProjectFamilyPageSource(
    val projects: List<ProjectFamilyEntry>,
    val familyMembers: List<ProjectFamilyEntry>,
    val legacyFamilyMembers: List<ProjectFamilyEntry>,
    val projectMeta: List<ProjectFamilyMetaRecord>,
    val familyMemberMeta: List<ProjectFamilyMetaRecord>,
    val documentProjects: List<String>,
    val documentFamilyMembers: List<String>,
)

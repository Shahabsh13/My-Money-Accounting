package com.maymoney.app.domain.usecase.projects

import com.maymoney.app.domain.model.ProjectFamilyPageSource
import com.maymoney.app.domain.repository.ProjectFamilyPageRepository

/**
 * دادهٔ فقط-خواندنی صفحهٔ «مدیریت پروژه و خانواده» (بند ۴): پروژه‌ها، اعضای خانواده (کلید اصلی و قدیمی)، فرادادهٔ هر دو و
 * نام‌های پروژه/عضو به‌کاررفته در اسناد. هیچ چیز نمی‌نویسد (WebView 077 هنگام بارگذاری هم چیزی نمی‌نویسد؛ ترمیم کلید اصلی
 * اعضا در 109 کار WebView است و Native آن را با [ProjectFamilyPageRules.entries] فقط در خواندن جبران می‌کند).
 */
class GetProjectFamilyPageUseCase(private val repository: ProjectFamilyPageRepository) {
    suspend operator fun invoke(): ProjectFamilyPageSource = ProjectFamilyPageSource(
        projects = repository.getProjects(),
        familyMembers = repository.getFamilyMembers(),
        legacyFamilyMembers = repository.getLegacyFamilyMembers(),
        projectMeta = repository.getProjectMeta(),
        familyMemberMeta = repository.getFamilyMemberMeta(),
        documentProjects = repository.getDocumentProjects(),
        documentFamilyMembers = repository.getDocumentFamilyMembers(),
    )
}

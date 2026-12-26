package com.maymoney.app.domain.usecase.projects

import com.maymoney.app.domain.model.ProjectFamilyFormDraft
import com.maymoney.app.domain.model.ProjectFamilyTab
import com.maymoney.app.domain.model.ProjectFamilyWriteResult
import com.maymoney.app.domain.repository.ProjectFamilyWriteRepository

/**
 * نوشتن‌های صفحهٔ «مدیریت پروژه و خانواده» (فاز C، C-7b؛ اسکریپت 077): باز کردن پنجره، ذخیره و حذف. هر نوشتن دادهٔ تازهٔ زبانه را
 * می‌خواند، [ProjectFamilyWriteRules] را اجرا می‌کند و فقط در صورت [ProjectFamilyWriteResult.Saved] در یک تراکنش جایگزین می‌کند.
 */
class EditProjectFamilyUseCase(private val repository: ProjectFamilyWriteRepository) {
    suspend fun openForm(tab: ProjectFamilyTab, index: Int): ProjectFamilyFormDraft =
        ProjectFamilyWriteRules.openForm(repository.catalog(tab), index)

    suspend fun save(tab: ProjectFamilyTab, draft: ProjectFamilyFormDraft, name: String, description: String): ProjectFamilyWriteResult {
        val catalog = repository.catalog(tab)
        if (draft.isEdit && draft.index !in catalog.entries.indices) return ProjectFamilyWriteResult.Refused("")
        return persist(tab, ProjectFamilyWriteRules.save(catalog, draft, name, description))
    }

    suspend fun delete(tab: ProjectFamilyTab, index: Int): ProjectFamilyWriteResult {
        val catalog = repository.catalog(tab)
        if (index !in catalog.entries.indices) return ProjectFamilyWriteResult.Refused("")
        return persist(tab, ProjectFamilyWriteRules.delete(catalog, index))
    }

    private suspend fun persist(tab: ProjectFamilyTab, result: ProjectFamilyWriteResult): ProjectFamilyWriteResult {
        if (result is ProjectFamilyWriteResult.Saved) repository.replace(tab, result.items, result.meta)
        return result
    }
}

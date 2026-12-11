package com.maymoney.app.ui.feature.projects

import com.maymoney.app.domain.model.StoredValue
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.usecase.projects.GetProjectFamilyPageUseCase
import com.maymoney.app.projects.ProjectFamilyTestData

/** ViewModel صفحهٔ «مدیریت پروژه و خانواده» روی سناریوی مرجع بند ۴ با مخزن و تنظیمات جعلی که هر نوشتن را می‌شمارند. */
object ProjectFamilyUiTestData {
    class Stored(val values: MutableMap<String, String>) : StoredValueRepository {
        var writes = 0
        override suspend fun get(storageKey: String) = values[storageKey]?.let { StoredValue(storageKey, it) }
        override suspend fun getAll() = values.map { StoredValue(it.key, it.value) }
        override suspend fun save(value: StoredValue) { writes++ }
    }

    data class Fixture(val vm: ProjectFamilyViewModel, val repo: ProjectFamilyTestData.Repo, val stored: Stored)

    fun viewModel(theme: String? = null, scenario: String = "seed"): Fixture {
        val values = mutableMapOf<String, String>()
        if (theme != null) values["hesabno:theme"] = theme
        val stored = Stored(values)
        val repo = ProjectFamilyTestData.Repo(ProjectFamilyTestData.source(scenario))
        return Fixture(ProjectFamilyViewModel(GetProjectFamilyPageUseCase(repo), stored), repo, stored)
    }
}

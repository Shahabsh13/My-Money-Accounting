package com.maymoney.app.ui.feature.settings

import com.maymoney.app.domain.model.StoredValue
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.usecase.settings.GetSettingsPageUseCase
import com.maymoney.app.settings.SettingsTestData

/**
 * ViewModel صفحهٔ «تنظیمات پایه» روی سناریوهای مرجع بند ۵ (`settings/settings-reference.json`) با `StoredValueDao` جعلی که هر
 * کلید خوانده‌شده و هر نوشتن را ثبت می‌کند، و مخزن تنظیمات جعلی برای تم.
 */
object SettingsUiTestData {
    class Stored(val values: MutableMap<String, String>) : StoredValueRepository {
        var writes = 0
        val requested = mutableListOf<String>()
        override suspend fun get(storageKey: String): StoredValue? {
            requested += storageKey
            return values[storageKey]?.let { StoredValue(storageKey, it) }
        }
        override suspend fun getAll() = values.map { StoredValue(it.key, it.value) }
        override suspend fun save(value: StoredValue) { writes++ }
    }

    class Fixture(val vm: SettingsViewModel, val dao: SettingsTestData.Dao, val stored: Stored)

    fun viewModel(theme: String? = null, scenario: String = "defaults"): Fixture {
        val (repo, dao) = SettingsTestData.uiRepository(SettingsTestData.settingsValues(scenario))
        val stored = Stored(if (theme != null) mutableMapOf("hesabno:theme" to theme) else mutableMapOf())
        return Fixture(SettingsViewModel(GetSettingsPageUseCase(repo), stored), dao, stored)
    }
}

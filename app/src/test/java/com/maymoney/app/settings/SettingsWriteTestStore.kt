package com.maymoney.app.settings

import com.maymoney.app.data.local.dao.StoredValueDao
import com.maymoney.app.data.local.entity.StoredValueEntity
import com.maymoney.app.data.mapper.StoredPermissionsMapper
import com.maymoney.app.data.repository.SettingsPageRepositoryImpl
import com.maymoney.app.data.repository.SettingsWriteRepositoryImpl
import com.maymoney.app.domain.model.SettingsPageSource
import com.maymoney.app.domain.model.StoredPermissions
import com.maymoney.app.domain.model.StoredValue
import com.maymoney.app.domain.repository.SettingsPageRepository
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.usecase.settings.EditSettingsUseCase
import com.maymoney.app.domain.usecase.settings.GetSettingsPageUseCase
import com.maymoney.app.ui.feature.settings.SettingsViewModel
import kotlinx.coroutines.Dispatchers

/**
 * `stored_values` درون‌حافظه برای آزمون‌های پنجره‌های «تنظیمات پایه» (فاز C، C-8): [SettingsWriteRepositoryImpl] **واقعی** روی یک
 * `StoredValueDao` جعلی، مخزن خواندن هم‌رفتار [SettingsPageRepositoryImpl] بی `Dispatchers.IO` (تا ViewModel با
 * `UnconfinedTestDispatcher` همزمان کار کند) و ViewModel واقعی. خواندن یا نوشتن `hesabno:currency` آزمون را می‌شکند.
 */
class SettingsWriteTestStore(seed: Map<String, String>, theme: String? = null) {
    val values = LinkedHashMap(seed)
    var upserts = 0
    val batches = mutableListOf<List<String>>()

    val dao = object : StoredValueDao {
        override suspend fun upsert(value: StoredValueEntity) {
            check(value.storageKey != CURRENCY) { "Native must never write hesabno:currency" }
            upserts++
            batches += listOf(value.storageKey)
            values[value.storageKey] = value.rawValue
        }
        override suspend fun upsertAll(values: List<StoredValueEntity>) {
            values.forEach { check(it.storageKey != CURRENCY) { "Native must never write hesabno:currency" } }
            upserts++
            batches += values.map { it.storageKey }
            values.forEach { this@SettingsWriteTestStore.values[it.storageKey] = it.rawValue }
        }
        override suspend fun get(storageKey: String): StoredValueEntity? {
            check(storageKey != CURRENCY) { "Native must never read hesabno:currency" }
            return values[storageKey]?.let { StoredValueEntity(storageKey, it) }
        }
        override suspend fun getAll(): List<StoredValueEntity> = error("getAll must not be used")
        override suspend fun count(): Int = values.size
        override suspend fun deleteAll() = error("deleteAll must not be used")
        override suspend fun delete(storageKey: String) = error("delete must not be used")
    }

    private val page = object : SettingsPageRepository {
        private suspend fun raw(key: String) = dao.get(key)?.rawValue
        override suspend fun getSettingsSource() = SettingsPageSource(
            lockRaw = raw(SettingsPageRepositoryImpl.KEY_LOCK),
            pinRaw = raw(SettingsPageRepositoryImpl.KEY_PIN),
            reminderRaw = raw(SettingsPageRepositoryImpl.KEY_REMINDER),
            reminderTimeRaw = raw(SettingsPageRepositoryImpl.KEY_REMINDER_TIME),
            checkAlertDaysRaw = raw(SettingsPageRepositoryImpl.KEY_CHECK_ALERT_DAYS),
            numFormatRaw = raw(SettingsPageRepositoryImpl.KEY_NUM_FORMAT),
            numberFormatRaw = raw(SettingsPageRepositoryImpl.KEY_NUMBER_FORMAT),
        )
        override suspend fun getStoredPermissions() = StoredPermissions(
            flags = StoredPermissionsMapper.flags(raw(SettingsPageRepositoryImpl.KEY_PERMISSIONS)),
            smsRaw = raw(SettingsPageRepositoryImpl.KEY_SMS),
            biometricRaw = raw(SettingsPageRepositoryImpl.KEY_BIOMETRIC),
        )
    }

    private val stored = object : StoredValueRepository {
        private val themeValues = if (theme != null) mapOf("hesabno:theme" to theme) else emptyMap()
        override suspend fun get(storageKey: String) = themeValues[storageKey]?.let { StoredValue(storageKey, it) }
        override suspend fun getAll() = themeValues.map { StoredValue(it.key, it.value) }
        override suspend fun save(value: StoredValue) = error("theme is read-only here")
    }

    val write = SettingsWriteRepositoryImpl(dao, io = Dispatchers.Unconfined)
    val edit = EditSettingsUseCase(page, write)
    /** B212: `device_preferences` درون‌حافظه برای «قفل خودکار». */
    val prefs = LinkedHashMap<String, String>()
    val autoLock = com.maymoney.app.domain.usecase.lock.AutoLockUseCase(object : com.maymoney.app.domain.repository.DevicePreferenceRepository {
        override fun get(key: String): String? = prefs[key]
        override fun put(values: Map<String, String>) { prefs.putAll(values) }
        override fun remove(keys: Collection<String>) { keys.forEach { prefs.remove(it) } }
    })
    val vm = SettingsViewModel(GetSettingsPageUseCase(page), stored, edit, autoLock = autoLock)

    companion object {
        const val CURRENCY = "hesabno:currency"
    }
}

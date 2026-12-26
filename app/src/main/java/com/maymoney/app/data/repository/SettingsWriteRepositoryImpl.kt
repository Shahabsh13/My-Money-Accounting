package com.maymoney.app.data.repository

import com.maymoney.app.data.local.dao.StoredValueDao
import com.maymoney.app.data.local.entity.StoredValueEntity
import com.maymoney.app.data.mapper.SecurityPermissionsMapper
import com.maymoney.app.domain.model.SecuritySettingsSource
import com.maymoney.app.domain.repository.SettingsWriteRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * نوشتن پنجره‌های «تنظیمات پایه» (فاز C، C-8) در `stored_values` پایگاه پیش‌نمایش Native؛ هرگز `kv_store` و هرگز
 * `hesabno:currency`. ترتیب نوشتن قفل مثل WebView: PIN، قفل، بیومتریک، دسترسی‌ها — همه در یک `upsertAll` (یک تراکنش Room).
 */
class SettingsWriteRepositoryImpl(
    private val dao: StoredValueDao,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : SettingsWriteRepository {
    override suspend fun getSecuritySource(): SecuritySettingsSource = withContext(io) {
        SecuritySettingsSource(
            lockRaw = raw(SettingsPageRepositoryImpl.KEY_LOCK),
            pinRaw = raw(SettingsPageRepositoryImpl.KEY_PIN),
            biometricRaw = raw(SettingsPageRepositoryImpl.KEY_BIOMETRIC),
        )
    }

    override suspend fun saveSecurity(pin: String?, lock: Boolean, biometric: Boolean) = withContext(io) {
        val values = mutableListOf<StoredValueEntity>()
        if (pin != null) values += StoredValueEntity(SettingsPageRepositoryImpl.KEY_PIN, pin)
        values += StoredValueEntity(SettingsPageRepositoryImpl.KEY_LOCK, lock.toString())
        values += StoredValueEntity(SettingsPageRepositoryImpl.KEY_BIOMETRIC, biometric.toString())
        SecurityPermissionsMapper.withBiometrics(raw(SettingsPageRepositoryImpl.KEY_PERMISSIONS), biometric)?.let {
            values += StoredValueEntity(SettingsPageRepositoryImpl.KEY_PERMISSIONS, it)
        }
        dao.upsertAll(values)
    }

    override suspend fun saveReminder(on: Boolean) = put(SettingsPageRepositoryImpl.KEY_REMINDER, on.toString())

    override suspend fun saveReminderTime(time: String) = put(SettingsPageRepositoryImpl.KEY_REMINDER_TIME, time)

    override suspend fun saveCheckAlertDays(days: String) = put(SettingsPageRepositoryImpl.KEY_CHECK_ALERT_DAYS, days)

    override suspend fun saveNumberFormat(id: String) = put(SettingsPageRepositoryImpl.KEY_NUM_FORMAT, id)

    private suspend fun put(key: String, value: String) = withContext(io) { dao.upsert(StoredValueEntity(key, value)) }

    private suspend fun raw(key: String): String? = dao.get(key)?.rawValue
}

package com.maymoney.app.data.repository

import com.maymoney.app.data.local.dao.StoredValueDao
import com.maymoney.app.data.local.entity.StoredValueEntity
import com.maymoney.app.data.mapper.PermissionsPatchMapper
import com.maymoney.app.domain.repository.PermissionsWriteRepository
import com.maymoney.app.domain.usecase.settings.PermissionsWriteRules
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * نوشتن «مدیریت دسترسی‌ها» (فاز C، C-8c) در `stored_values` پایگاه پیش‌نمایش Native؛ هرگز `kv_store` و هرگز `hesabno:currency`.
 * ترتیب مثل `db`: `hesabno:permissions`، `hesabno:sms`، `hesabno:biometric` — همه در یک `upsertAll` (یک تراکنش Room).
 */
class PermissionsWriteRepositoryImpl(
    private val dao: StoredValueDao,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : PermissionsWriteRepository {
    override suspend fun apply(patch: List<Pair<String, Boolean>>) = withContext(io) {
        if (patch.isEmpty()) return@withContext
        val raw = dao.get(SettingsPageRepositoryImpl.KEY_PERMISSIONS)?.rawValue
        val values = mutableListOf(StoredValueEntity(SettingsPageRepositoryImpl.KEY_PERMISSIONS, PermissionsPatchMapper.merge(raw, patch)))
        // B125: `hesabno:sms`/`hesabno:biometric` فقط از کلید خود وصله، نه از شیء ادغام‌شده.
        patch.lastOrNull { it.first == "sms" }?.let { values += StoredValueEntity(SettingsPageRepositoryImpl.KEY_SMS, it.second.toString()) }
        patch.lastOrNull { it.first == "biometrics" }?.let {
            values += StoredValueEntity(SettingsPageRepositoryImpl.KEY_BIOMETRIC, it.second.toString())
        }
        dao.upsertAll(values)
    }

    override suspend fun reset() = withContext(io) {
        val raw = dao.get(SettingsPageRepositoryImpl.KEY_PERMISSIONS)?.rawValue
        val defaults = PermissionsWriteRules.DEFAULTS
        dao.upsertAll(
            listOf(
                StoredValueEntity(SettingsPageRepositoryImpl.KEY_PERMISSIONS, PermissionsPatchMapper.merge(raw, defaults, defaults)),
                StoredValueEntity(SettingsPageRepositoryImpl.KEY_SMS, "false"),
                StoredValueEntity(SettingsPageRepositoryImpl.KEY_BIOMETRIC, "false"),
            ),
        )
    }
}

package com.maymoney.app.settings

import com.maymoney.app.data.local.dao.StoredValueDao
import com.maymoney.app.data.local.entity.StoredValueEntity
import com.maymoney.app.data.mapper.StoredPermissionsMapper
import com.maymoney.app.data.repository.PermissionsWriteRepositoryImpl
import com.maymoney.app.data.repository.SettingsPageRepositoryImpl
import com.maymoney.app.data.repository.SettingsWriteRepositoryImpl
import com.maymoney.app.domain.model.DevicePermissionState
import com.maymoney.app.domain.model.DeviceRequestKind
import com.maymoney.app.domain.model.PermissionKey
import com.maymoney.app.domain.model.SettingsPageSource
import com.maymoney.app.domain.model.StoredPermissions
import com.maymoney.app.domain.model.StoredValue
import com.maymoney.app.domain.repository.DevicePermissionRepository
import com.maymoney.app.domain.repository.SettingsPageRepository
import com.maymoney.app.domain.repository.StoredValueRepository
import com.maymoney.app.domain.usecase.settings.EditPermissionsUseCase
import com.maymoney.app.domain.usecase.settings.EditSettingsUseCase
import com.maymoney.app.domain.usecase.settings.GetPermissionsPageUseCase
import com.maymoney.app.domain.usecase.settings.GetSettingsPageUseCase
import com.maymoney.app.ui.feature.permissions.PermissionsViewModel
import com.maymoney.app.ui.feature.settings.SettingsViewModel
import kotlinx.coroutines.Dispatchers

/**
 * `stored_values` درون‌حافظه برای آزمون‌های «مدیریت دسترسی‌ها» و مجوز «ذخیره اعلان‌ها» (فاز C، C-8c): [PermissionsWriteRepositoryImpl]
 * **واقعی** روی یک `StoredValueDao` جعلی، مخزن خواندن هم‌رفتار [SettingsPageRepositoryImpl] بی `Dispatchers.IO`، گوشی جعلی
 * [Device] هم‌رفتار `DevicePermissionRepositoryImpl` (همان قاعدهٔ نسخهٔ اندروید) و ViewModelهای واقعی. خواندن یا نوشتن
 * `hesabno:currency` آزمون را می‌شکند.
 */
class PermissionsWriteTestStore(seed: Map<String, String>, val device: Device = Device(), theme: String? = null) {
    val values = LinkedHashMap(seed)
    var upserts = 0

    /**
     * گوشی جعلی: [sdk]، `POST_NOTIFICATIONS` ([postNotifications])، اعلان‌های برنامه ([notificationsEnabled])، پیامک، دوربین و حافظه
     * (اندروید ۱۰+ همیشه داده‌شده).
     */
    class Device(
        var sdk: Int = 34,
        var postNotifications: Boolean = false,
        var notificationsEnabled: Boolean = true,
        var sms: Boolean = false,
        var camera: Boolean = false,
        var storage: Boolean = false,
    ) : DevicePermissionRepository {
        override fun current() = DevicePermissionState(
            notifications = (sdk < 33 || postNotifications) && notificationsEnabled,
            sms = sms,
            camera = camera,
            storage = sdk >= 29 || storage,
        )

        override fun requestKind(key: PermissionKey): DeviceRequestKind {
            val d = current()
            return when (key) {
                PermissionKey.NOTIFICATIONS -> when {
                    sdk >= 33 && !postNotifications -> DeviceRequestKind.RUNTIME_DIALOG
                    sdk >= 26 && !notificationsEnabled -> DeviceRequestKind.APP_SETTINGS
                    else -> DeviceRequestKind.GRANTED
                }
                PermissionKey.SMS -> if (d.sms) DeviceRequestKind.GRANTED else DeviceRequestKind.RUNTIME_DIALOG
                PermissionKey.CAMERA -> if (d.camera) DeviceRequestKind.GRANTED else DeviceRequestKind.RUNTIME_DIALOG
                PermissionKey.STORAGE -> if (d.storage) DeviceRequestKind.GRANTED else DeviceRequestKind.RUNTIME_DIALOG
                else -> DeviceRequestKind.GRANTED
            }
        }

        /** پاسخ کاربر به پنجرهٔ سیستم برای [key]. */
        fun answer(key: PermissionKey, granted: Boolean) {
            when (key) {
                PermissionKey.NOTIFICATIONS -> postNotifications = granted
                PermissionKey.SMS -> sms = granted
                PermissionKey.CAMERA -> camera = granted
                PermissionKey.STORAGE -> storage = granted
                else -> Unit
            }
        }
    }

    val dao = object : StoredValueDao {
        override suspend fun upsert(value: StoredValueEntity) = upsertAll(listOf(value))
        override suspend fun upsertAll(values: List<StoredValueEntity>) {
            values.forEach { check(it.storageKey != CURRENCY) { "Native must never write hesabno:currency" } }
            upserts++
            values.forEach { this@PermissionsWriteTestStore.values[it.storageKey] = it.rawValue }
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
        override suspend fun get(storageKey: String): StoredValue? =
            if (storageKey == "hesabno:theme" && theme != null) StoredValue(storageKey, theme) else null
        override suspend fun getAll() = emptyList<StoredValue>()
        override suspend fun save(value: StoredValue) = error("theme is read-only here")
    }

    val write = PermissionsWriteRepositoryImpl(dao, io = Dispatchers.Unconfined)
    val edit = EditPermissionsUseCase(page, device, write)
    val vm = PermissionsViewModel(GetPermissionsPageUseCase(page, device), stored, edit)
    val settings = SettingsViewModel(
        GetSettingsPageUseCase(page),
        stored,
        EditSettingsUseCase(page, SettingsWriteRepositoryImpl(dao, io = Dispatchers.Unconfined)),
        edit,
    )

    companion object {
        const val CURRENCY = "hesabno:currency"
    }
}

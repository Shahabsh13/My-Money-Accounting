package com.maymoney.app.data.repository

import com.maymoney.app.data.local.dao.StoredValueDao
import com.maymoney.app.data.mapper.StoredPermissionsMapper
import com.maymoney.app.domain.model.SettingsPageSource
import com.maymoney.app.domain.model.StoredPermissions
import com.maymoney.app.domain.repository.SettingsPageRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * خواندن فقط-خواندنی کلیدهای تنظیمات از جدول `stored_values` (مقدار خام localStorage که مهاجرت یک‌باره کپی کرده) برای
 * «تنظیمات پایه» و «مدیریت دسترسی‌ها» (بند ۵). فقط `StoredValueDao.get` صدا زده می‌شود؛ `hesabno:currency` خوانده نمی‌شود.
 */
class SettingsPageRepositoryImpl(private val dao: StoredValueDao) : SettingsPageRepository {
    override suspend fun getSettingsSource(): SettingsPageSource = withContext(Dispatchers.IO) {
        SettingsPageSource(
            lockRaw = raw(KEY_LOCK),
            pinRaw = raw(KEY_PIN),
            reminderRaw = raw(KEY_REMINDER),
            reminderTimeRaw = raw(KEY_REMINDER_TIME),
            checkAlertDaysRaw = raw(KEY_CHECK_ALERT_DAYS),
            numFormatRaw = raw(KEY_NUM_FORMAT),
            numberFormatRaw = raw(KEY_NUMBER_FORMAT),
        )
    }

    override suspend fun getStoredPermissions(): StoredPermissions = withContext(Dispatchers.IO) {
        StoredPermissions(
            flags = StoredPermissionsMapper.flags(raw(KEY_PERMISSIONS)),
            smsRaw = raw(KEY_SMS),
            biometricRaw = raw(KEY_BIOMETRIC),
        )
    }

    private suspend fun raw(key: String): String? = dao.get(key)?.rawValue

    companion object {
        const val KEY_LOCK = "hesabno:lock"
        const val KEY_PIN = "hesabno:pin"
        const val KEY_REMINDER = "hesabno:reminder"
        const val KEY_REMINDER_TIME = "hesabno:reminderTime"
        const val KEY_CHECK_ALERT_DAYS = "hesabno:checkAlertDays"
        const val KEY_NUM_FORMAT = "hesabno:numFormat"
        const val KEY_NUMBER_FORMAT = "hesabno:number_format"
        const val KEY_PERMISSIONS = "hesabno:permissions"
        const val KEY_SMS = "hesabno:sms"
        const val KEY_BIOMETRIC = "hesabno:biometric"
    }
}

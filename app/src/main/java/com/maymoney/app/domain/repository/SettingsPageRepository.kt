package com.maymoney.app.domain.repository

import com.maymoney.app.domain.model.SettingsPageSource
import com.maymoney.app.domain.model.StoredPermissions

/**
 * خواندن فقط-خواندنی تنظیمات ذخیره‌شده برای «تنظیمات پایه» و «مدیریت دسترسی‌ها» (بند ۵). هیچ متد نوشتنی ندارد و
 * `hesabno:currency` را نمی‌خواند (تصمیم صاحب پروژه: Native کاملاً ریالی).
 */
interface SettingsPageRepository {
    /** مقدارهای خام ردیف‌های «تنظیمات پایه». */
    suspend fun getSettingsSource(): SettingsPageSource

    /** `hesabno:permissions` (خاصیت‌های بولی)، `hesabno:sms` و `hesabno:biometric`. */
    suspend fun getStoredPermissions(): StoredPermissions
}

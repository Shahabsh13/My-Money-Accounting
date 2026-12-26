package com.maymoney.app.domain.repository

import com.maymoney.app.domain.model.SecuritySettingsSource

/**
 * نوشتن پنجره‌های «تنظیمات پایه» (فاز C، برش C-8) **فقط** در جدول `stored_values` پایگاه پیش‌نمایش Native
 * (`maymoney_native.db`)، با همان کلیدهای WebView؛ هرگز `kv_store`. `hesabno:currency` نه خوانده و نه نوشته می‌شود.
 */
interface SettingsWriteRepository {
    /** `hesabno:lock`، `hesabno:pin` و `hesabno:biometric` برای باز شدن پنجرهٔ قفل. */
    suspend fun getSecuritySource(): SecuritySettingsSource

    /**
     * «ذخیره تنظیمات» قفل در یک تراکنش: [pin] (null ⇒ دست نمی‌خورد)، `hesabno:lock` = [lock]، `hesabno:biometric` = [biometric] و
     * `biometrics` درون شیء JSON `hesabno:permissions` (JSON نامعتبر یا غیرشیء دست نمی‌خورد، مثل try/catch WebView).
     */
    suspend fun saveSecurity(pin: String?, lock: Boolean, biometric: Boolean)

    /** `hesabno:reminder` = "true"/"false". */
    suspend fun saveReminder(on: Boolean)

    /** `hesabno:reminderTime` (HH:mm). */
    suspend fun saveReminderTime(time: String)

    /** `hesabno:checkAlertDays`. */
    suspend fun saveCheckAlertDays(days: String)

    /** `hesabno:numFormat` (comma/standard/space/slash). */
    suspend fun saveNumberFormat(id: String)
}

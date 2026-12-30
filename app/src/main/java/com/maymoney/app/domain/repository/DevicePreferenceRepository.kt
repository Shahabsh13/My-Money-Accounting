package com.maymoney.app.domain.repository

/**
 * تنظیم‌های همین دستگاه (فاز D، D-1): اتصال فایل گوگل درایو و حالت یادآورهای زمان‌بندی‌شده. در پایگاه Native (جدول
 * `device_preferences`)، جدا از دادهٔ کاربر: هرگز در پشتیبان JSON نوشته نمی‌شوند و بازیابی/ریست به آن‌ها دست نمی‌زند (مثل
 * SharedPreferences پیشین). فراخوانی‌ها هم‌زمان‌اند (پس از نخستین خواندن از حافظه) تا کارهای پنجره‌های سیستم مثل پیش بمانند.
 */
interface DevicePreferenceRepository {
    /** مقدار [key] یا null. */
    fun get(key: String): String?

    /** نوشتن/جایگزینی چند کلید یک‌جا. */
    fun put(values: Map<String, String>)

    /** حذف کلیدها (کلید نبود ⇒ هیچ). */
    fun remove(keys: Collection<String>)
}

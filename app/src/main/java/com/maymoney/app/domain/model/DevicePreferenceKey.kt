package com.maymoney.app.domain.model

/**
 * کلیدهای تنظیم‌های همین دستگاه (`device_preferences`، فاز D، D-1) = همان نام‌های SharedPreferences پیشین، و نام فایل‌های
 * SharedPreferences که یک‌بار به پایگاه Native منتقل و سپس پاک می‌شوند.
 */
object DevicePreferenceKey {
    /** فایل اتصال گوگل درایو (همان نام `MainActivity` WebView). */
    const val LEGACY_CLOUD_PREFS = "hesabno_cloud_prefs"

    /** فایل حالت یادآورهای نسخهٔ نصبی (`nativeapp.ReminderAlarms` تا ۲۰۲۶-۱۲-۳۰). */
    const val LEGACY_REMINDER_PREFS = "maymoney_native_reminders"

    val LEGACY_FILES: List<String> = listOf(LEGACY_CLOUD_PREFS, LEGACY_REMINDER_PREFS)

    const val CLOUD_DRIVE_URI = "cloud_drive_uri"
    const val CLOUD_DRIVE_NAME = "cloud_drive_name"
    const val CLOUD_DRIVE_LAST_SYNC = "cloud_drive_last_sync"
    const val LAST_APP_OPEN = "last_app_open_ts"
    const val DELIVERED_DAY = "delivered_day"
    const val DELIVERED_IDS = "delivered_ids"

    /** مجموعهٔ رشته ⇒ متن (مرتب، هر عضو یک سطر). */
    fun joinSet(values: Set<String>): String = values.filter { it.isNotEmpty() }.sorted().joinToString("\n")

    /** متن [joinSet] ⇒ مجموعه. */
    fun splitSet(text: String?): Set<String> = text.orEmpty().split('\n').filter { it.isNotEmpty() }.toSet()
}

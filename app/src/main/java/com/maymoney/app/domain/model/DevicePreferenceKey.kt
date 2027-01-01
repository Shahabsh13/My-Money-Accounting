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

    /**
     * دریافت پیامک با برنامهٔ بسته (B175–B180، ۲۰۲۶-۱۲-۳۰): پیشوند حساب به خاطر سپردهٔ هر بانک (+ چهار رقم آخر)، شماره‌فرستنده‌های
     * کاربر (شیء JSON) و پیامک‌های نامفهوم (آرایهٔ JSON). فقط همین دستگاه؛ هرگز در پشتیبان JSON.
     */
    const val SMS_ACCOUNT_PREFIX = "sms_capture_account:"
    const val SMS_SENDERS = "sms_capture_senders"
    const val SMS_SUSPICIOUS = "sms_capture_suspicious"
    /** N29: پسوندهای آموخته‌شده (آرایهٔ JSON `{bank, suffix, ref}`) و نادیده‌ها (شیء JSON `{suffixes:[…], banks:[…]}`). */
    const val SMS_LEARNED = "sms_capture_learned"
    const val SMS_IGNORED = "sms_capture_ignored"
    /**
     * B219/B220 (۲۰۲۷-۰۱-۰۱): بزرگ‌ترین `_id` صندوق پیامک گوشی که خواندن دوره‌ای پردازش کرده، و کلیدهای پیامک‌های پردازش‌شده
     * (`h:`) یا فقط اعلان سادهٔ B218 گرفته (`f:`)، یکی در هر سطر، مشترک میان گیرنده و خواندن صندوق (`SmsInboxScanRules`).
     */
    const val SMS_SCAN_LAST_ID = "sms_capture_scan_last_id"
    const val SMS_HANDLED = "sms_capture_handled"
    /** N30 به‌روزرسان (فقط نسخهٔ نصبی): آخرین بررسی، آخرین پاسخ سالم `releases/latest`، نسخهٔ اعلان‌شده و «بعداً»ی نسخه. */
    const val UPDATE_LAST_CHECK = "update_last_check_ts"
    const val UPDATE_LATEST_JSON = "update_latest_json"
    const val UPDATE_NOTIFIED = "update_notified_key"
    const val UPDATE_POSTPONED = "update_postponed_key"

    /**
     * پشتیبان خودکار روزانه (B199، ۲۰۲۶-۱۲-۳۱): کلید روشن/خاموش ("0" = خاموش، نبود = روشن)، زمان (میلی‌ثانیه) و برچسب `Zn()` آخرین پشتیبان
     * خودکار. فقط همین دستگاه؛ هرگز در پشتیبان JSON (پشتیبان بازیابی‌شده زمان پشتیبان خودکار را عوض نمی‌کند).
     */
    const val AUTO_BACKUP_ENABLED = "auto_backup_enabled"
    const val AUTO_BACKUP_LAST_TS = "auto_backup_last_ts"
    const val AUTO_BACKUP_LAST_LABEL = "auto_backup_last_label"

    /**
     * «قفل خودکار» (B212، ۲۰۲۶-۱۲-۳۱): شناسهٔ گزینه (`close`، `1m`، `5m`، `15m`، `30m`؛ نبود = `close` = رفتار پیشین). فقط همین دستگاه؛
     * تنظیم‌های قفل (`hesabno:lock`/`pin`/`biometric`) هم در پشتیبان JSON نیستند.
     */
    const val LOCK_AUTO = "launch_lock_auto"

    /**
     * N20 همگام‌سازی گوگل (۲۰۲۶-۱۲-۳۱): ایمیل حساب پیوندشده، زمان آخرین بارگذاری موفق، شمارهٔ آخرین تغییر داده و شمارهٔ تغییری که آخرین
     * بارگذاری موفق پوشاند (صف آفلاین)، اثر انگشت آخرین دادهٔ بارگذاری‌شده، گذرواژهٔ رمزگذاری اختیاری و نتیجهٔ آخرین تلاش ناموفق. فقط همین
     * دستگاه؛ هرگز در پشتیبان JSON (پیوند حساب جزو محتوای پشتیبان نیست).
     */
    const val CLOUD_EMAIL = "cloud_google_email"
    const val CLOUD_LAST_SYNC_TS = "cloud_google_last_sync_ts"
    const val CLOUD_CHANGE_MARK = "cloud_google_change_mark"
    const val CLOUD_SYNCED_MARK = "cloud_google_synced_mark"
    const val CLOUD_FINGERPRINT = "cloud_google_fingerprint"
    const val CLOUD_PASSPHRASE = "cloud_google_passphrase"
    const val CLOUD_LAST_OUTCOME = "cloud_google_last_outcome"

    val CLOUD_KEYS: List<String> = listOf(
        CLOUD_EMAIL, CLOUD_LAST_SYNC_TS, CLOUD_CHANGE_MARK, CLOUD_SYNCED_MARK, CLOUD_FINGERPRINT, CLOUD_PASSPHRASE, CLOUD_LAST_OUTCOME,
    )

    /** مجموعهٔ رشته ⇒ متن (مرتب، هر عضو یک سطر). */
    fun joinSet(values: Set<String>): String = values.filter { it.isNotEmpty() }.sorted().joinToString("\n")

    /** متن [joinSet] ⇒ مجموعه. */
    fun splitSet(text: String?): Set<String> = text.orEmpty().split('\n').filter { it.isNotEmpty() }.toSet()
}

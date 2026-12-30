package com.maymoney.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * فاز D (D-1، شِمای ۴): تنظیم‌های **همین دستگاه** که پیش‌تر در SharedPreferences بودند (`hesabno_cloud_prefs` اتصال گوگل درایو و
 * `maymoney_native_reminders` حالت یادآورها). جدا از `stored_values` چون هرگز در پشتیبان JSON، بازیابی یا ریست نمی‌آیند (نشانی فایل
 * درایو با مجوز ماندگار فقط روی همین گوشی معتبر است؛ WebView هم آن‌ها را بیرون از localStorage نگه می‌داشت).
 */
@Entity(tableName = "device_preferences")
data class DevicePreferenceEntity(
    @PrimaryKey val prefKey: String,
    val prefValue: String,
    /** محفوظ برای فیلدهای آینده (قاعدهٔ همهٔ جدول‌ها)؛ اکنون همیشه null. */
    val extraJson: String? = null,
)

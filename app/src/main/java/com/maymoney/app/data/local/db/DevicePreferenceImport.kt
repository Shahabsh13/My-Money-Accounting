package com.maymoney.app.data.local.db

import com.maymoney.app.data.local.entity.DevicePreferenceEntity
import com.maymoney.app.domain.model.DevicePreferenceKey

/**
 * قاعدهٔ متن کردن مقدارهای SharedPreferences برای `device_preferences` (فاز D، D-1؛ مهاجرت یک‌باره). نام کلیدها همان نام‌های
 * SharedPreferences است ([DevicePreferenceKey]). مجموعهٔ رشته ⇒ [DevicePreferenceKey.joinSet]؛ عدد/بولی ⇒ `toString()`؛ نوع دیگر یا
 * null ⇒ کنار گذاشته می‌شود.
 */
object DevicePreferenceImport {
    fun encode(value: Any?): String? = when (value) {
        null -> null
        is String -> value
        is Long, is Int, is Boolean, is Float, is Double -> value.toString()
        is Set<*> -> DevicePreferenceKey.joinSet(value.filterIsInstance<String>().toSet())
        else -> null
    }

    fun rows(values: Map<String, *>): List<DevicePreferenceEntity> =
        values.entries.sortedBy { it.key }.mapNotNull { (k, v) -> encode(v)?.let { DevicePreferenceEntity(k, it) } }
}

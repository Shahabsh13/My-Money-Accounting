package com.maymoney.app.data.mapper

import com.maymoney.app.data.mapper.json.LegacyJson
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull

/**
 * خواندن `hesabno:permissions` مثل `JSON.parse(t) || {}` در `B4`: فقط خاصیت‌های بولی شیء JSON نگه داشته می‌شوند. JSON
 * نامعتبر، `null`، آرایه، عدد یا رشته هیچ خاصیتی نمی‌دهد؛ مقدار غیربولی (مثلاً `"false"` یا `0`) هم کنار می‌رود چون `B4`
 * فقط `=== true` و `!== false` می‌سنجد و هر دو برای آن مثل «نبودن» رفتار می‌کنند.
 */
object StoredPermissionsMapper {
    fun flags(raw: String?): Map<String, Boolean> {
        if (raw.isNullOrEmpty()) return emptyMap()
        val element = runCatching { LegacyJson.parseToJsonElement(raw) }.getOrNull() as? JsonObject ?: return emptyMap()
        val out = LinkedHashMap<String, Boolean>()
        for ((key, value) in element) {
            val primitive = value as? JsonPrimitive ?: continue
            if (primitive.isString) continue
            primitive.booleanOrNull?.let { out[key] = it }
        }
        return out
    }
}

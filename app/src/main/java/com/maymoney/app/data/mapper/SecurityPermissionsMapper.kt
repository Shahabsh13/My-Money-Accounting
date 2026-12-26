package com.maymoney.app.data.mapper

import com.maymoney.app.data.mapper.json.LegacyJson
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * `permissions.biometrics = !!(V && B)` در «ذخیره تنظیمات» قفل (067): `JSON.parse(raw)` (نبودن ⇒ `{}`)، خاصیت `biometrics` در
 * جای خودش عوض یا به انتها افزوده، سپس `JSON.stringify` فشرده. JSON نامعتبر، `null` یا غیرشیء ⇒ null (هیچ نوشتنی، مثل
 * `try/catch` WebView؛ آرایه و مقدار ساده در WebView هم عملاً دست نمی‌خورند). کلیدهای دیگر و ترتیبشان می‌مانند.
 */
object SecurityPermissionsMapper {
    fun withBiometrics(raw: String?, biometrics: Boolean): String? {
        val obj = if (raw.isNullOrEmpty()) {
            JsonObject(emptyMap())
        } else {
            runCatching { LegacyJson.parseToJsonElement(raw) }.getOrNull() as? JsonObject ?: return null
        }
        val out = LinkedHashMap(obj)
        out["biometrics"] = JsonPrimitive(biometrics)
        return JsonObject(out).toString()
    }
}

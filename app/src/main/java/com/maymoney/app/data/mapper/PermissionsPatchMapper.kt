package com.maymoney.app.data.mapper

import com.maymoney.app.data.mapper.json.LegacyJson
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * `hesabno:permissions` پس از یک وصله (فاز C، C-8c). مثل `JSON.parse(r) || {}` درون `try/catch` در `db`: خالی، نامعتبر، `null` یا
 * غیرشیء ⇒ `{}` (WebView آرایه/رشته را حرف‌به‌حرف پخش می‌کند؛ Native آن را دور می‌ریزد). ترتیب ویژگی‌ها مثل spread جاوااسکریپت:
 * کلید موجود جای خود را نگه می‌دارد، کلید تازه به انتها می‌رود؛ مقدار هر کلید دیگر همان متن JSON ذخیره‌شده است.
 */
object PermissionsPatchMapper {
    /** [defaults] = true یعنی `{...vu, ...saved, ...patch}` (فقط «بازنشانی»)؛ وگرنه `{...saved, ...patch}` (B125). */
    fun merge(raw: String?, patch: List<Pair<String, Boolean>>, defaults: List<Pair<String, Boolean>>? = null): String {
        val out = LinkedHashMap<String, JsonElement>()
        defaults?.forEach { (k, v) -> out[k] = JsonPrimitive(v) }
        saved(raw).forEach { (k, v) -> out[k] = v }
        patch.forEach { (k, v) -> out[k] = JsonPrimitive(v) }
        return JsonObject(out).toString()
    }

    private fun saved(raw: String?): JsonObject {
        if (raw.isNullOrEmpty()) return JsonObject(emptyMap())
        return runCatching { LegacyJson.parseToJsonElement(raw) }.getOrNull() as? JsonObject ?: JsonObject(emptyMap())
    }
}

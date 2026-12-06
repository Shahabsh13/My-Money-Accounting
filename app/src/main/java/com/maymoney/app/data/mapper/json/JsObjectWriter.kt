package com.maymoney.app.data.mapper.json

import com.maymoney.app.domain.model.LegacyId
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/** سازندهٔ شیء JSON از فیلدهای مدل؛ مقدار null یعنی «کلید وجود نداشت» و نوشته نمی‌شود. */
class JsObjectWriter {
    private val out = LinkedHashMap<String, JsonElement>()

    fun string(key: String, value: String?) = apply { if (value != null) out[key] = JsonPrimitive(value) }

    fun long(key: String, value: Long?) = apply { if (value != null) out[key] = JsonPrimitive(value) }

    fun bool(key: String, value: Boolean?) = apply { if (value != null) out[key] = JsonPrimitive(value) }

    fun key(key: String, value: LegacyId?) = apply {
        if (value != null) {
            out[key] = if (value.isNumber) LegacyJson.parseToJsonElement(value.text) else JsonPrimitive(value.text)
        }
    }

    fun nested(key: String, json: String?) = apply { if (json != null) out[key] = LegacyJson.parseToJsonElement(json) }

    fun obj(key: String, value: JsonObject?) = apply { if (value != null) out[key] = value }

    /** افزودن کلیدهای extraJson؛ با فیلدهای تایپ‌دار هم‌پوشانی ندارند چون reader آن‌ها را برداشته است. */
    fun extra(json: String?) = apply {
        if (json.isNullOrBlank()) return@apply
        val parsed = LegacyJson.parseToJsonElement(json)
        if (parsed is JsonObject) parsed.forEach { (k, v) -> if (!out.containsKey(k)) out[k] = v }
    }

    fun build(): JsonObject = JsonObject(out)
}

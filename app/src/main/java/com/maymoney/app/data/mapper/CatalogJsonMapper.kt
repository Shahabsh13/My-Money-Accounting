package com.maymoney.app.data.mapper

import com.maymoney.app.data.mapper.json.JsObjectReader
import com.maymoney.app.data.mapper.json.JsObjectWriter
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.model.CatalogItem
import com.maymoney.app.domain.model.CatalogMeta
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * نگاشت بی‌اتلاف فهرست پروژه/اعضای خانواده (آرایهٔ نام) و نقشهٔ فرادادهٔ آن‌ها (`نام → {icon, description}`).
 */
object CatalogJsonMapper {
    /** خواندن آرایهٔ نام‌ها از یک کلید فهرست. */
    fun itemsFromJson(json: String, sourceKey: String): List<CatalogItem> {
        val parsed = LegacyJson.parseToJsonElement(json)
        require(parsed is JsonArray) { "expected a JSON array" }
        return parsed.mapIndexed { index, element ->
            val asString = (element as? JsonPrimitive)?.takeIf { it.isString }?.content
            CatalogItem(sourceKey, index, asString, if (asString == null) element.toString() else null)
        }
    }

    /** بازسازی آرایهٔ نام‌ها به ترتیب `position`. */
    fun itemsToJson(items: List<CatalogItem>): String = JsonArray(
        items.sortedBy { it.position }.map { item ->
            item.name?.let { JsonPrimitive(it) } ?: LegacyJson.parseToJsonElement(item.valueJson ?: "null")
        },
    ).toString()

    /** خواندن نقشهٔ فراداده از یک کلید متا. */
    fun metaFromJson(json: String, sourceKey: String): List<CatalogMeta> {
        val parsed = LegacyJson.parseToJsonElement(json)
        require(parsed is JsonObject) { "expected a JSON object" }
        return parsed.entries.mapIndexed { index, (name, value) ->
            if (value is JsonObject) {
                val r = JsObjectReader(value)
                CatalogMeta(sourceKey, index, name, r.string("icon"), r.string("description"), null, r.remainingJson())
            } else {
                CatalogMeta(sourceKey, index, name, null, null, value.toString(), null)
            }
        }
    }

    /** بازسازی نقشهٔ فراداده به ترتیب `position`. */
    fun metaToJson(meta: List<CatalogMeta>): String {
        val out = LinkedHashMap<String, JsonElement>()
        meta.sortedBy { it.position }.forEach { m ->
            out[m.name] = m.valueJson?.let { LegacyJson.parseToJsonElement(it) }
                ?: JsObjectWriter().string("icon", m.icon).string("description", m.description).extra(m.extraJson).build()
        }
        return JsonObject(out).toString()
    }
}

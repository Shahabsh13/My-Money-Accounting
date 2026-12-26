package com.maymoney.app.data.mapper

import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.model.HomeWidgetDraft
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * `hesabno:homeWidgets` ⇄ [HomeWidgetDraft] (فاز C، C-8b). خواندن مثل `JSON.parse` درون `try/catch` 067: خالی، نامعتبر یا غیرشیء ⇒
 * null. `order` آرایه ⇒ رشته‌هایش (عنصر غیررشته کنار می‌رود)، وگرنه متن خامش می‌ماند. نوشتن مثل `JSON.stringify` فشرده با همان
 * ترتیب ویژگی‌ها؛ مقدار هر کلید ناشناخته همان متن JSON ذخیره‌شده است.
 */
object HomeWidgetsMapper {
    fun parse(raw: String?): HomeWidgetDraft? {
        if (raw.isNullOrEmpty()) return null
        val obj = runCatching { LegacyJson.parseToJsonElement(raw) }.getOrNull() as? JsonObject ?: return null
        val values = LinkedHashMap<String, String>()
        var order: List<String>? = null
        obj.forEach { (k, v) ->
            if (k == "order" && v is JsonArray) {
                order = v.mapNotNull { (it as? JsonPrimitive)?.takeIf { p -> p.isString }?.content }
            } else {
                values[k] = v.toString()
            }
        }
        return HomeWidgetDraft(obj.keys.toList(), values, order)
    }

    fun write(d: HomeWidgetDraft): String {
        val out = LinkedHashMap<String, JsonElement>()
        d.keys.forEach { k ->
            when {
                k == "order" && d.order != null -> out[k] = JsonArray(d.order.map { JsonPrimitive(it) })
                d.values.containsKey(k) -> out[k] = LegacyJson.parseToJsonElement(d.values.getValue(k))
            }
        }
        return JsonObject(out).toString()
    }
}

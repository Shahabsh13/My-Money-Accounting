package com.maymoney.app.data.mapper.json

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/** خواندن آرایهٔ JSON ذخیره‌شده در یک کلید؛ اگر آرایه نباشد استثنا می‌دهد. */
fun <T> mapLegacyArray(json: String, map: (JsonObject, Int) -> T): MappedList<T> {
    val parsed = LegacyJson.parseToJsonElement(json)
    require(parsed is JsonArray) { "expected a JSON array" }
    val items = ArrayList<T>(parsed.size)
    val skipped = ArrayList<JsonElement>()
    parsed.forEachIndexed { index, element ->
        if (element is JsonObject) items += map(element, index) else skipped += element
    }
    return MappedList(items, skipped)
}

/** ساخت متن آرایهٔ JSON از اشیای بازسازی‌شده. */
fun toLegacyArrayJson(objects: List<JsonObject>): String = JsonArray(objects).toString()

package com.maymoney.app.data.mapper

import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.model.ExportedFileDraft
import com.maymoney.app.domain.model.ExportedFileSaveSource
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * نوشتن‌های `hesabno:exported_files` روی متن JSON خام، بی‌اتلاف برای کلیدهای ناشناخته:
 * - [prepend] = `Vo`: همهٔ قلم‌ها (و قلم تازه) با `l` = `{...a, tableData: آرایه ? slice(0, 25) : undefined, contentHtml: رشته و ≤ ۲۵۰۰۰
 *   ? همان : undefined}` (کلید با `undefined` در JSON نوشته نمی‌شود؛ گستردن مقدار غیرشیء مثل JS: null/عدد/بولی ⇒ `{}`، رشته ⇒ شیء نمایه‌ها)،
 *   قلم تازه اول، قلم‌های هم‌شناسه حذف، حداکثر ۲۵. مقدار نامعتبر/غیرآرایه ⇒ فهرست خالی (WebView برای غیرآرایه با `.map` می‌شکند و هیچ
 *   نمی‌نویسد؛ B141).
 * - [delete]: فقط عنصر جای [position] (B141: WebView `filter(a => a.id !== id)` همهٔ قلم‌های هم‌شناسه یا بی‌شناسه را پاک می‌کند).
 * - [saveSource]: `contentHtml`/`tableData` برای «ذخیره» (`j`).
 */
object ExportedFilesWriteMapper {
    const val TABLE_LIMIT = 25
    const val HTML_LIMIT = 25_000
    const val RECORD_LIMIT = 25

    private fun parse(raw: String?): JsonArray? =
        raw?.let { runCatching { LegacyJson.parseToJsonElement(it) }.getOrNull() as? JsonArray }

    fun toJson(d: ExportedFileDraft): JsonObject {
        val m = LinkedHashMap<String, JsonElement>()
        m["id"] = JsonPrimitive(d.id)
        m["title"] = JsonPrimitive(d.title)
        m["filename"] = JsonPrimitive(d.filename)
        m["fileType"] = JsonPrimitive(d.fileType)
        m["reportType"] = JsonPrimitive(d.reportType)
        m["createdAt"] = JsonPrimitive(d.createdAt)
        m["timestamp"] = JsonPrimitive(d.timestamp)
        m["sizeFormatted"] = JsonPrimitive(d.sizeFormatted)
        d.tableData?.let { rows ->
            m["tableData"] = JsonArray(rows.map { row -> JsonObject(LinkedHashMap<String, JsonElement>().also { o -> row.forEach { (k, v) -> if (v != null) o[k] = JsonPrimitive(v) else o.remove(k) } }) })
        }
        d.contentHtml?.let { m["contentHtml"] = JsonPrimitive(it) }
        m["summaryStats"] = JsonObject(LinkedHashMap<String, JsonElement>().also { o -> d.summaryStats.forEach { (k, v) -> o[k] = JsonPrimitive(v) } })
        m["itemCount"] = JsonPrimitive(d.itemCount)
        return JsonObject(m)
    }

    /** `{...a}` جاوااسکریپت برای عنصر آرایه. */
    private fun spread(e: JsonElement): LinkedHashMap<String, JsonElement> = when {
        e is JsonObject -> LinkedHashMap(e)
        e is JsonArray -> LinkedHashMap<String, JsonElement>().also { o -> e.forEachIndexed { i, x -> o[i.toString()] = x } }
        e is JsonPrimitive && e.isString -> LinkedHashMap<String, JsonElement>().also { o -> e.content.forEachIndexed { i, c -> o[i.toString()] = JsonPrimitive(c.toString()) } }
        else -> LinkedHashMap()
    }

    /** `l` در `Vo`. */
    private fun trim(e: JsonElement): JsonObject {
        val o = spread(e)
        val table = o["tableData"]
        if (table is JsonArray) o["tableData"] = JsonArray(table.take(TABLE_LIMIT)) else o.remove("tableData")
        val html = o["contentHtml"]
        if (!(html is JsonPrimitive && html.isString && html.content.length <= HTML_LIMIT)) o.remove("contentHtml")
        return JsonObject(o)
    }

    private fun idOf(e: JsonElement): JsonElement? = (e as? JsonObject)?.get("id")

    fun prepend(raw: String?, record: ExportedFileDraft): String {
        val existing = parse(raw) ?: JsonArray(emptyList())
        val fresh = trim(toJson(record))
        val id = JsonPrimitive(record.id)
        val rest = existing.filter { idOf(it) != id }.map(::trim)
        return JsonArray((listOf(fresh) + rest).take(RECORD_LIMIT)).toString()
    }

    /** متن تازه پس از حذف عنصر [position] یا null اگر چنین عنصری نیست. */
    fun delete(raw: String?, position: Int): String? {
        val existing = parse(raw) ?: return null
        if (position !in existing.indices) return null
        return JsonArray(existing.filterIndexed { i, _ -> i != position }).toString()
    }

    fun saveSource(raw: String?, position: Int): ExportedFileSaveSource? {
        val item = parse(raw)?.getOrNull(position) as? JsonObject ?: return null
        val html = (item["contentHtml"] as? JsonPrimitive)?.takeIf { it.isString }?.content
        val table = item["tableData"]?.takeIf(::truthy)
        return ExportedFileSaveSource(
            filename = jsString(item["filename"]),
            title = jsString(item["title"]),
            contentHtml = html,
            tableJson = table?.let(JsJsonPrettyPrinter::print),
        )
    }

    private fun truthy(e: JsonElement): Boolean = when (e) {
        is JsonNull -> false
        is JsonPrimitive -> if (e.isString) e.content.isNotEmpty() else e.content != "false" && e.content.toDoubleOrNull()?.let { it != 0.0 && !it.isNaN() } ?: true
        else -> true
    }

    /** `String(v)` جاوااسکریپت (نبود کلید ⇒ «undefined»). */
    private fun jsString(e: JsonElement?): String = when (e) {
        null -> "undefined"
        is JsonNull -> "null"
        is JsonPrimitive -> e.content
        is JsonArray -> e.joinToString(",") { if (it is JsonNull) "" else jsString(it) }
        is JsonObject -> "[object Object]"
    }
}

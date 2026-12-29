package com.maymoney.app.data.mapper

import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.model.ExportedFileRecord
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * خواندن `hesabno:exported_files` (آرایهٔ رکوردهای `Vo`/`o2` در 067). WebView مقدار JSON غیرآرایه را برمی‌گرداند و با
 * `a.filter` می‌شکند و قلم null با `S.fileType` صفحه را سفید می‌کند؛ Native مقدار نامعتبر/غیرآرایه را فهرست خالی و قلم
 * غیرشیء را نادیده می‌گیرد. هیچ چیز نوشته نمی‌شود.
 */
object ExportedFilesJsonMapper {
    fun fromJson(raw: String?): List<ExportedFileRecord> {
        if (raw.isNullOrEmpty()) return emptyList()
        val array = runCatching { LegacyJson.parseToJsonElement(raw) }.getOrNull() as? JsonArray ?: return emptyList()
        return array.mapIndexedNotNull { index, item -> (item as? JsonObject)?.let { record(it, index) } }
    }

    private fun record(o: JsonObject, index: Int): ExportedFileRecord {
        val table = (o["tableData"] as? JsonArray)?.filterIsInstance<JsonObject>().orEmpty()
        val html = text(o["contentHtml"])
        return ExportedFileRecord(
            id = o["id"]?.let(::jsString) ?: "#$index",
            title = text(o["title"]),
            filename = text(o["filename"]),
            fileType = text(o["fileType"]),
            reportType = text(o["reportType"]),
            createdAt = text(o["createdAt"]),
            sizeFormatted = o["sizeFormatted"]?.takeIf { it !is JsonNull }?.let(::jsString),
            itemCount = o["itemCount"]?.let(::jsString),
            summaryStats = (o["summaryStats"] as? JsonObject)?.map { (k, v) -> k to jsString(v) }.orEmpty(),
            tableHeaders = table.firstOrNull()?.keys?.toList().orEmpty(),
            tableRows = table.map { row -> row.values.map(::jsString) },
            hasContentHtml = !html.isNullOrEmpty(),
            report = ExportedHtmlReportMapper.parse(html),
            position = index,
        )
    }

    private fun text(e: JsonElement?): String? = (e as? JsonPrimitive)?.takeIf { it.isString }?.content

    /** `String(v)` جاوااسکریپت برای مقدار JSON. */
    private fun jsString(e: JsonElement): String = when (e) {
        is JsonNull -> "null"
        is JsonPrimitive -> e.content
        is JsonArray -> e.joinToString(",") { if (it is JsonNull) "" else jsString(it) }
        is JsonObject -> "[object Object]"
    }
}

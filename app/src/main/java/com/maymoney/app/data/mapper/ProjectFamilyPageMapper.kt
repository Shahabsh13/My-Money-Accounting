package com.maymoney.app.data.mapper

import com.maymoney.app.data.local.entity.CatalogItemEntity
import com.maymoney.app.data.local.entity.CatalogMetaEntity
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.model.ProjectFamilyEntry
import com.maymoney.app.domain.model.ProjectFamilyMetaRecord
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull

/**
 * نگاشت فقط-خواندنی سطرهای `catalog_items`/`catalog_meta` به رکوردهای صفحهٔ «مدیریت پروژه و خانواده» (بند ۴). قلم غیررشته‌ای
 * (`valueJson`) با `String(…)` جاوااسکریپت خوانده می‌شود؛ نام فقط برای عدد/بولی (null/شیء/آرایه نام معتبر ندارند). آیکون و
 * توضیح غیررشته‌ای فراداده (که نگاشت بی‌اتلاف در `extraJson` نگه داشته) مثل `meta.icon ||` در 077 با truthy و `String(…)`.
 */
object ProjectFamilyPageMapper {
    fun entry(entity: CatalogItemEntity): ProjectFamilyEntry {
        entity.name?.let { return ProjectFamilyEntry(entity.position, it, it) }
        val element = entity.valueJson?.let { runCatching { LegacyJson.parseToJsonElement(it) }.getOrNull() } ?: JsonNull
        val text = jsString(element)
        val valid = element is JsonPrimitive && element !is JsonNull
        return ProjectFamilyEntry(entity.position, if (valid) text else null, text)
    }

    fun meta(entity: CatalogMetaEntity): ProjectFamilyMetaRecord {
        val extra = entity.extraJson?.takeIf { it.isNotBlank() }
            ?.let { runCatching { LegacyJson.parseToJsonElement(it) }.getOrNull() as? JsonObject }
        fun field(value: String?, key: String): String? =
            value ?: extra?.get(key)?.takeIf(::truthy)?.let(::jsString)
        return if (entity.valueJson != null) {
            ProjectFamilyMetaRecord(entity.name, null, null)
        } else {
            ProjectFamilyMetaRecord(entity.name, field(entity.icon, "icon"), field(entity.description, "description"))
        }
    }

    /** `String(value)` جاوااسکریپت: عدد صحیح بی‌اعشار، آرایه با `join(",")` (null ⇒ خالی)، شیء «[object Object]». */
    fun jsString(e: JsonElement): String = when (e) {
        is JsonNull -> "null"
        is JsonPrimitive -> when {
            e.isString -> e.content
            e.booleanOrNull != null -> e.content
            else -> e.doubleOrNull?.takeIf { !it.isNaN() && !it.isInfinite() && it == Math.rint(it) && Math.abs(it) < 1e21 }
                ?.let { java.math.BigDecimal(it).toPlainString() } ?: e.content
        }
        is JsonArray -> e.joinToString(",") { if (it is JsonNull) "" else jsString(it) }
        is JsonObject -> "[object Object]"
    }

    private fun truthy(e: JsonElement): Boolean = when (e) {
        is JsonNull -> false
        is JsonPrimitive -> when {
            e.isString -> e.content.isNotEmpty()
            e.booleanOrNull != null -> e.booleanOrNull == true
            else -> e.doubleOrNull?.let { it != 0.0 && !it.isNaN() } ?: true
        }
        else -> true
    }
}

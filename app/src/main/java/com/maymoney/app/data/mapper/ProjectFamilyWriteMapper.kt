package com.maymoney.app.data.mapper

import com.maymoney.app.data.local.entity.CatalogItemEntity
import com.maymoney.app.data.local.entity.CatalogMetaEntity
import com.maymoney.app.data.mapper.json.LegacyJson
import com.maymoney.app.domain.model.CatalogItem
import com.maymoney.app.domain.model.CatalogMeta
import kotlinx.serialization.json.JsonObject

/**
 * نگاشت نوشتن «مدیریت پروژه و خانواده» (فاز C، C-7b) به سطرهای `catalog_items`/`catalog_meta` با همان شکل مهاجرت
 * ([CatalogJsonMapper]): نام رشته‌ای در `name`، قلم دیگر خام در `valueJson`؛ فراداده با `icon`/`description` رشته‌ای و بقیهٔ کلیدها
 * در `extraJson` (B111). کلیدهای `icon`/`description` غیررشته‌ای قدیمی از `extraJson` برداشته می‌شوند چون مقدار تازه جای آن‌هاست.
 */
object ProjectFamilyWriteMapper {
    fun item(item: CatalogItem, sourceKey: String, position: Int): CatalogItemEntity =
        CatalogItemEntity(sourceKey = sourceKey, position = position, name = item.name, valueJson = if (item.name != null) null else item.valueJson)

    fun meta(meta: CatalogMeta, sourceKey: String, position: Int): CatalogMetaEntity = CatalogMetaEntity(
        sourceKey = sourceKey,
        position = position,
        name = meta.name,
        icon = meta.icon,
        description = meta.description,
        valueJson = meta.valueJson,
        extraJson = if (meta.valueJson != null) null else extra(meta.extraJson, meta.icon != null, meta.description != null),
    )

    private fun extra(json: String?, dropIcon: Boolean, dropDescription: Boolean): String? {
        if (json.isNullOrBlank()) return null
        val parsed = runCatching { LegacyJson.parseToJsonElement(json) }.getOrNull() as? JsonObject ?: return json
        val kept = parsed.filterKeys { !(dropIcon && it == "icon") && !(dropDescription && it == "description") }
        return if (kept.isEmpty()) null else JsonObject(kept).toString()
    }
}

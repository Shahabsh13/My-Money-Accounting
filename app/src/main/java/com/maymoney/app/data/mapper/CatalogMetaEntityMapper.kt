package com.maymoney.app.data.mapper

import com.maymoney.app.data.local.entity.CatalogMetaEntity
import com.maymoney.app.domain.model.CatalogMeta

/** تبدیل سطر Room به مدل دامنه. */
fun CatalogMetaEntity.toDomain(): CatalogMeta =
    CatalogMeta(sourceKey, position, name, icon, description, valueJson, extraJson)

/** تبدیل مدل دامنه به سطر Room. */
fun CatalogMeta.toEntity(): CatalogMetaEntity = CatalogMetaEntity(
    sourceKey = sourceKey, position = position, name = name, icon = icon,
    description = description, valueJson = valueJson, extraJson = extraJson,
)

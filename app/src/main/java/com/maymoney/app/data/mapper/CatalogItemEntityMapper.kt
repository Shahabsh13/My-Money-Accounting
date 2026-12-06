package com.maymoney.app.data.mapper

import com.maymoney.app.data.local.entity.CatalogItemEntity
import com.maymoney.app.domain.model.CatalogItem

/** تبدیل سطر Room به مدل دامنه. */
fun CatalogItemEntity.toDomain(): CatalogItem = CatalogItem(sourceKey, position, name, valueJson)

/** تبدیل مدل دامنه به سطر Room. */
fun CatalogItem.toEntity(): CatalogItemEntity =
    CatalogItemEntity(sourceKey = sourceKey, position = position, name = name, valueJson = valueJson)

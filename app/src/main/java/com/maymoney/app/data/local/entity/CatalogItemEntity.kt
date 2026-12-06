package com.maymoney.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** سطر Room برای [com.maymoney.app.domain.model.CatalogItem]. */
@Entity(tableName = "catalog_items", indices = [Index("sourceKey", "position")])
data class CatalogItemEntity(
    @PrimaryKey(autoGenerate = true) val rowId: Long = 0,
    val sourceKey: String,
    val position: Int,
    val name: String?,
    val valueJson: String?,
)

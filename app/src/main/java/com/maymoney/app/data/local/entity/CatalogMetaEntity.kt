package com.maymoney.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** سطر Room برای [com.maymoney.app.domain.model.CatalogMeta]؛ هر نام در هر کلید متا یکتاست. */
@Entity(tableName = "catalog_meta", indices = [Index(value = ["sourceKey", "name"], unique = true)])
data class CatalogMetaEntity(
    @PrimaryKey(autoGenerate = true) val rowId: Long = 0,
    val sourceKey: String,
    val position: Int,
    val name: String,
    val icon: String?,
    val description: String?,
    val valueJson: String?,
    val extraJson: String?,
)

package com.maymoney.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** سطر Room برای [com.maymoney.app.domain.model.StoredValue]. */
@Entity(tableName = "stored_values")
data class StoredValueEntity(
    @PrimaryKey val storageKey: String,
    val rawValue: String,
)

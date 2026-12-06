package com.maymoney.app.data.mapper

import com.maymoney.app.data.local.entity.StoredValueEntity
import com.maymoney.app.domain.model.StoredValue

/** تبدیل سطر Room به مدل دامنه. */
fun StoredValueEntity.toDomain(): StoredValue = StoredValue(storageKey, rawValue)

/** تبدیل مدل دامنه به سطر Room. */
fun StoredValue.toEntity(): StoredValueEntity = StoredValueEntity(storageKey, rawValue)

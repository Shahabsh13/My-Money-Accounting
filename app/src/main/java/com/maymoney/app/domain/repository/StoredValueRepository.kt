package com.maymoney.app.domain.repository

import com.maymoney.app.domain.model.StoredValue

/** مخزن مقادیر خام کلیدهایی که مدل اختصاصی ندارند. */
interface StoredValueRepository {
    /** مقدار یک کلید یا null. */
    suspend fun get(storageKey: String): StoredValue?

    /** همهٔ مقادیر به ترتیب نام کلید. */
    suspend fun getAll(): List<StoredValue>

    /** ذخیره یا جایگزینی مقدار یک کلید. */
    suspend fun save(value: StoredValue)
}

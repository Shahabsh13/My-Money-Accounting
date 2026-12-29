package com.maymoney.app.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.maymoney.app.data.local.entity.StoredValueEntity

/** دسترسی Room به جدول `stored_values`. */
@Dao
interface StoredValueDao {
    @Upsert
    suspend fun upsert(value: StoredValueEntity)

    @Upsert
    suspend fun upsertAll(values: List<StoredValueEntity>)

    @Query("SELECT * FROM stored_values WHERE storageKey = :storageKey")
    suspend fun get(storageKey: String): StoredValueEntity?

    @Query("SELECT * FROM stored_values ORDER BY storageKey")
    suspend fun getAll(): List<StoredValueEntity>

    @Query("SELECT COUNT(*) FROM stored_values")
    suspend fun count(): Int

    @Query("DELETE FROM stored_values")
    suspend fun deleteAll()

    /** حذف یک کلید (فاز C، C-9b: «حذف همه»ی فایل‌های خروجی = `__safeRemove("hesabno:exported_files")`). */
    @Query("DELETE FROM stored_values WHERE storageKey = :storageKey")
    suspend fun delete(storageKey: String)
}

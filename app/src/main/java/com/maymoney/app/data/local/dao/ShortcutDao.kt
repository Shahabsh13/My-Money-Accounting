package com.maymoney.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.maymoney.app.data.local.entity.ShortcutEntity

/** دسترسی Room به جدول `shortcuts`؛ خروجی به ترتیب اصلی آرایهٔ JS است. */
@Dao
interface ShortcutDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(items: List<ShortcutEntity>)

    @Query("SELECT * FROM shortcuts ORDER BY position")
    suspend fun getAll(): List<ShortcutEntity>

    @Query("SELECT COUNT(*) FROM shortcuts")
    suspend fun count(): Int

    @Query("DELETE FROM shortcuts")
    suspend fun deleteAll()
}

package com.maymoney.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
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

    // فاز C (C-7): نوشتن در پایگاه پیش‌نمایش Native (هر تغییر چندسطری در یک تراکنش مخزن).
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(item: ShortcutEntity)

    @Update
    suspend fun update(item: ShortcutEntity)

    @Query("SELECT * FROM shortcuts WHERE position = :position LIMIT 1")
    suspend fun getAt(position: Int): ShortcutEntity?

    @Query("UPDATE shortcuts SET position = position + :delta WHERE position >= :from")
    suspend fun shiftPositions(from: Int, delta: Int)

    @Query("DELETE FROM shortcuts WHERE position = :position")
    suspend fun deleteAt(position: Int)
}

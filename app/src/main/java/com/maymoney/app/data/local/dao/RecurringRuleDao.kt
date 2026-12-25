package com.maymoney.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.maymoney.app.data.local.entity.RecurringRuleEntity

/** دسترسی Room به جدول `recurring_rules`؛ خروجی به ترتیب اصلی آرایهٔ JS است. */
@Dao
interface RecurringRuleDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(items: List<RecurringRuleEntity>)

    @Query("SELECT * FROM recurring_rules ORDER BY position")
    suspend fun getAll(): List<RecurringRuleEntity>

    @Query("SELECT COUNT(*) FROM recurring_rules")
    suspend fun count(): Int

    @Query("DELETE FROM recurring_rules")
    suspend fun deleteAll()

    // فاز C (C-7): نوشتن در پایگاه پیش‌نمایش Native (هر تغییر چندسطری در یک تراکنش مخزن).
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(item: RecurringRuleEntity)

    @Update
    suspend fun update(item: RecurringRuleEntity)

    @Query("SELECT * FROM recurring_rules WHERE position = :position LIMIT 1")
    suspend fun getAt(position: Int): RecurringRuleEntity?

    @Query("UPDATE recurring_rules SET position = position + :delta WHERE position >= :from")
    suspend fun shiftPositions(from: Int, delta: Int)

    @Query("DELETE FROM recurring_rules WHERE position = :position")
    suspend fun deleteAt(position: Int)
}

package com.maymoney.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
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
}

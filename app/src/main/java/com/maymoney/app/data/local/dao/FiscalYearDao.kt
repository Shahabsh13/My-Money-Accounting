package com.maymoney.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.maymoney.app.data.local.entity.FiscalYearEntity

/** دسترسی Room به جدول `fiscal_years`؛ خروجی به ترتیب اصلی آرایهٔ JS است. */
@Dao
interface FiscalYearDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(items: List<FiscalYearEntity>)

    @Query("SELECT * FROM fiscal_years ORDER BY position")
    suspend fun getAll(): List<FiscalYearEntity>

    @Query("SELECT COUNT(*) FROM fiscal_years")
    suspend fun count(): Int

    @Query("DELETE FROM fiscal_years")
    suspend fun deleteAll()
}

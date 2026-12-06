package com.maymoney.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.maymoney.app.data.local.entity.LoanEntity

/** دسترسی Room به جدول `loans`؛ خروجی به ترتیب اصلی آرایهٔ JS است. */
@Dao
interface LoanDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(items: List<LoanEntity>)

    @Query("SELECT * FROM loans ORDER BY position")
    suspend fun getAll(): List<LoanEntity>

    @Query("SELECT COUNT(*) FROM loans")
    suspend fun count(): Int

    @Query("DELETE FROM loans")
    suspend fun deleteAll()
}

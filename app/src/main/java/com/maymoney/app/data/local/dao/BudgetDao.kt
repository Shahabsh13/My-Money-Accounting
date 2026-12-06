package com.maymoney.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.maymoney.app.data.local.entity.BudgetEntity

/** دسترسی Room به جدول `budgets`؛ خروجی به ترتیب اصلی آرایهٔ JS است. */
@Dao
interface BudgetDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(items: List<BudgetEntity>)

    @Query("SELECT * FROM budgets ORDER BY position")
    suspend fun getAll(): List<BudgetEntity>

    @Query("SELECT COUNT(*) FROM budgets")
    suspend fun count(): Int

    @Query("DELETE FROM budgets")
    suspend fun deleteAll()
}

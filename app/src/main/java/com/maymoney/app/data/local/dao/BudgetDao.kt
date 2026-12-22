package com.maymoney.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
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

    // فاز C (C-6): نوشتن بودجه‌ها در پایگاه پیش‌نمایش Native (هر تغییر چندسطری در یک تراکنش مخزن).
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(item: BudgetEntity)

    @Update
    suspend fun update(item: BudgetEntity)

    @Query("SELECT * FROM budgets WHERE position = :position LIMIT 1")
    suspend fun getAt(position: Int): BudgetEntity?

    @Query("UPDATE budgets SET position = position + :delta WHERE position >= :from")
    suspend fun shiftPositions(from: Int, delta: Int)

    @Query("DELETE FROM budgets WHERE position = :position")
    suspend fun deleteAt(position: Int)

    /** جمع مبلغ اسناد درآمد برای مدل ۵۰-۳۰-۲۰ (`a.filter(type === "income")`)؛ مبلغ غیرعددی (`NULL`) صفر. */
    @Query("SELECT COALESCE(SUM(amount), 0) FROM transactions WHERE type = 'income'")
    suspend fun incomeTotal(): Long
}

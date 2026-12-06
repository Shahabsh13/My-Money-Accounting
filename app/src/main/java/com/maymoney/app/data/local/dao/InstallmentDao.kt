package com.maymoney.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.maymoney.app.data.local.entity.InstallmentEntity

/** دسترسی Room به جدول `installments`؛ خروجی به ترتیب اصلی آرایهٔ JS است. */
@Dao
interface InstallmentDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(items: List<InstallmentEntity>)

    @Query("SELECT * FROM installments ORDER BY position")
    suspend fun getAll(): List<InstallmentEntity>

    @Query("SELECT COUNT(*) FROM installments")
    suspend fun count(): Int

    @Query("DELETE FROM installments")
    suspend fun deleteAll()

    @Query("SELECT * FROM installments WHERE loanId = :loanId AND loanIdIsNumber = :loanIdIsNumber ORDER BY position")
    suspend fun getForLoan(loanId: String, loanIdIsNumber: Boolean): List<InstallmentEntity>
}

package com.maymoney.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.maymoney.app.data.local.entity.TransactionLegEntity

/** دسترسی Room به جدول `transaction_legs` (ردیف‌های سند مرکب). */
@Dao
interface TransactionLegDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(items: List<TransactionLegEntity>)

    @Query("SELECT * FROM transaction_legs ORDER BY transactionId, side, position")
    suspend fun getAll(): List<TransactionLegEntity>

    @Query("SELECT * FROM transaction_legs WHERE transactionId IN (:transactionIds) ORDER BY transactionId, side, position")
    suspend fun getForTransactions(transactionIds: List<Long>): List<TransactionLegEntity>

    @Query("SELECT COUNT(*) FROM transaction_legs")
    suspend fun count(): Int

    @Query("DELETE FROM transaction_legs")
    suspend fun deleteAll()

    /** ردیف‌های یک سند (فاز C، C-1b: حذف/لغو سند مرکب؛ مستقل از اجرای `ON DELETE CASCADE`). */
    @Query("DELETE FROM transaction_legs WHERE transactionId = :transactionId")
    suspend fun deleteForTransaction(transactionId: Long)
}

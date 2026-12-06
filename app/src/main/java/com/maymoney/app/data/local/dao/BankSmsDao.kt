package com.maymoney.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.maymoney.app.data.local.entity.BankSmsEntity

/** دسترسی Room به جدول `bank_sms`؛ خروجی به ترتیب اصلی آرایهٔ JS است. */
@Dao
interface BankSmsDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(items: List<BankSmsEntity>)

    @Query("SELECT * FROM bank_sms ORDER BY position")
    suspend fun getAll(): List<BankSmsEntity>

    @Query("SELECT COUNT(*) FROM bank_sms")
    suspend fun count(): Int

    @Query("DELETE FROM bank_sms")
    suspend fun deleteAll()
}

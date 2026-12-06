package com.maymoney.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.maymoney.app.data.local.entity.ChequeEntity

/** دسترسی Room به جدول `cheques`؛ خروجی به ترتیب اصلی آرایهٔ JS است. */
@Dao
interface ChequeDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(items: List<ChequeEntity>)

    @Query("SELECT * FROM cheques ORDER BY position")
    suspend fun getAll(): List<ChequeEntity>

    @Query("SELECT COUNT(*) FROM cheques")
    suspend fun count(): Int

    @Query("DELETE FROM cheques")
    suspend fun deleteAll()
}

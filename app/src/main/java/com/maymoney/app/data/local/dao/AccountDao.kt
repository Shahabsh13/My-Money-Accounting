package com.maymoney.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.maymoney.app.data.local.entity.AccountEntity

/** دسترسی Room به جدول `accounts`؛ خروجی به ترتیب اصلی آرایهٔ JS است. */
@Dao
interface AccountDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(items: List<AccountEntity>)

    @Query("SELECT * FROM accounts ORDER BY sourceKey, position")
    suspend fun getAll(): List<AccountEntity>

    @Query("SELECT COUNT(*) FROM accounts")
    suspend fun count(): Int

    @Query("DELETE FROM accounts")
    suspend fun deleteAll()

    @Query("SELECT * FROM accounts WHERE sourceKey = :sourceKey ORDER BY position")
    suspend fun getBySource(sourceKey: String): List<AccountEntity>
}

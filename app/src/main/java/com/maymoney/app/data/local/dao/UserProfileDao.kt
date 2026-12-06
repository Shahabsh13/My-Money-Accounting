package com.maymoney.app.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.maymoney.app.data.local.entity.UserProfileEntity

/** دسترسی Room به پروفایل یک‌سطری. */
@Dao
interface UserProfileDao {
    @Upsert
    suspend fun upsert(profile: UserProfileEntity)

    @Query("SELECT * FROM user_profile WHERE id = 1")
    suspend fun get(): UserProfileEntity?

    @Query("DELETE FROM user_profile")
    suspend fun deleteAll()

    @Query("SELECT COUNT(*) FROM user_profile")
    suspend fun count(): Int
}

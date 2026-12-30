package com.maymoney.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import com.maymoney.app.data.local.entity.DevicePreferenceEntity

/**
 * دسترسی Room به `device_preferences` (فاز D، D-1). متدها هم‌زمان‌اند و فقط از
 * [com.maymoney.app.data.repository.DevicePreferenceRepositoryImpl] روی Dispatcher پس‌زمینه صدا زده می‌شوند (هرگز روی ترد اصلی).
 */
@Dao
interface DevicePreferenceDao {
    @Query("SELECT * FROM device_preferences ORDER BY prefKey")
    fun getAll(): List<DevicePreferenceEntity>

    @Upsert
    fun upsertAll(values: List<DevicePreferenceEntity>)

    /** مهاجرت یک‌بارهٔ SharedPreferences: مقدار موجود Room (تازه‌تر) هرگز بازنویسی نمی‌شود. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    fun insertMissing(values: List<DevicePreferenceEntity>)

    @Query("DELETE FROM device_preferences WHERE prefKey IN (:keys)")
    fun delete(keys: List<String>)
}

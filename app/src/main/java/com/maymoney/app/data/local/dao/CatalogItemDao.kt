package com.maymoney.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.maymoney.app.data.local.entity.CatalogItemEntity

/** دسترسی Room به جدول `catalog_items` به تفکیک کلید منبع. */
@Dao
interface CatalogItemDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(items: List<CatalogItemEntity>)

    @Query("SELECT * FROM catalog_items WHERE sourceKey = :sourceKey ORDER BY position")
    suspend fun getBySource(sourceKey: String): List<CatalogItemEntity>

    @Query("DELETE FROM catalog_items WHERE sourceKey = :sourceKey")
    suspend fun deleteBySource(sourceKey: String)

    @Query("SELECT COUNT(*) FROM catalog_items")
    suspend fun count(): Int

    @Query("DELETE FROM catalog_items")
    suspend fun deleteAll()
}

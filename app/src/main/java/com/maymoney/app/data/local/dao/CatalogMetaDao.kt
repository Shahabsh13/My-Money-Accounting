package com.maymoney.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.maymoney.app.data.local.entity.CatalogMetaEntity

/** دسترسی Room به جدول `catalog_meta` به تفکیک کلید منبع. */
@Dao
interface CatalogMetaDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertAll(items: List<CatalogMetaEntity>)

    @Query("SELECT * FROM catalog_meta WHERE sourceKey = :sourceKey ORDER BY position")
    suspend fun getBySource(sourceKey: String): List<CatalogMetaEntity>

    @Query("DELETE FROM catalog_meta WHERE sourceKey = :sourceKey")
    suspend fun deleteBySource(sourceKey: String)

    @Query("SELECT COUNT(*) FROM catalog_meta")
    suspend fun count(): Int

    @Query("DELETE FROM catalog_meta")
    suspend fun deleteAll()
}

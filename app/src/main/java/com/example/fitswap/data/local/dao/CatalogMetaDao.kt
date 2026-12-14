package com.example.fitswap.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.example.fitswap.data.local.entity.CatalogMetaEntity

@Dao
interface CatalogMetaDao {
    @Query("SELECT value FROM catalog_meta WHERE `key` = :key")
    suspend fun get(key: String): String?

    @Upsert
    suspend fun put(entry: CatalogMetaEntity)
}

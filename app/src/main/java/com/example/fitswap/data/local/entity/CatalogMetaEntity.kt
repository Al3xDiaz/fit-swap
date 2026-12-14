package com.example.fitswap.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Pares clave/valor internos de la base (hoy solo la versión del catálogo ya sembrado). */
@Entity(tableName = "catalog_meta")
data class CatalogMetaEntity(
    @PrimaryKey val key: String,
    val value: String,
)

const val META_CATALOG_VERSION = "catalogVersion"

package com.example.fitswap.data.di

import android.content.Context
import androidx.room.Room
import com.example.fitswap.data.catalog.AssetCatalogSource
import com.example.fitswap.data.local.CatalogSeeder
import com.example.fitswap.data.local.MIGRATION_6_7
import com.example.fitswap.data.local.MIGRATION_7_8
import com.example.fitswap.data.local.FitSwapDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import kotlinx.coroutines.runBlocking

private const val DATABASE_NAME = "fitswap.db"

/**
 * Separado de [DaoModule] a propósito: es la única pieza que `androidTest` necesita reemplazar
 * (`TestDatabaseModule`, base en memoria en vez de en disco) — los `@Provides` de los DAOs no
 * cambian entre producción y test, así que viven en un módulo aparte que no hace falta duplicar.
 */
@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): FitSwapDatabase {
        val database = Room.databaseBuilder(context, FitSwapDatabase::class.java, DATABASE_NAME)
            // v5 → v6 (catálogo nuevo) es destructiva a propósito: el dueño de la app confirmó que
            // podía empezar de cero. Solo aplica desde la v5; cualquier cambio de esquema futuro
            // necesita una Migration explícita (el esquema de cada versión está en app/schemas/).
            .fallbackToDestructiveMigrationFrom(true, 5)
            .addMigrations(MIGRATION_6_7, MIGRATION_7_8)
            .build()
        // Siembra del catálogo: en arranques con el catálogo ya instalado solo lee un archivo de
        // 18 bytes y una fila (ver CatalogSeeder); el trabajo pesado ocurre una vez por versión.
        // Se bloquea acá a propósito para que ningún repositorio lea tablas vacías antes del seed.
        runBlocking { CatalogSeeder(database, AssetCatalogSource(context.assets)).seedIfNeeded() }
        return database
    }
}

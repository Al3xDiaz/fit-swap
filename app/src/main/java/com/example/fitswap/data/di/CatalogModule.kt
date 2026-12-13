package com.example.fitswap.data.di

import android.content.Context
import com.example.fitswap.data.catalog.AssetCatalogSource
import com.example.fitswap.data.catalog.CatalogSource
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object CatalogModule {
    @Provides
    @Singleton
    fun provideCatalogSource(@ApplicationContext context: Context): CatalogSource =
        AssetCatalogSource(context.assets)
}

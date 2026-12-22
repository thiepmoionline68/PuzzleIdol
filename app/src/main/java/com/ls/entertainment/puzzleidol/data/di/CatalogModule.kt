package com.ls.entertainment.puzzleidol.data.di

import com.ls.entertainment.puzzleidol.data.catalog.AssetCatalogSource
import com.ls.entertainment.puzzleidol.data.catalog.CatalogRepository
import com.ls.entertainment.puzzleidol.data.catalog.DefaultCatalogRepository
import com.ls.entertainment.puzzleidol.data.catalog.DefaultCatalogSource
import com.ls.entertainment.puzzleidol.data.catalog.NoRemoteCatalogSource
import com.ls.entertainment.puzzleidol.data.catalog.RemoteCatalogSource
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
interface CatalogModule {
    @Binds fun repository(impl: DefaultCatalogRepository): CatalogRepository
    @Binds fun remote(impl: NoRemoteCatalogSource): RemoteCatalogSource
    @Binds fun defaultSource(impl: AssetCatalogSource): DefaultCatalogSource
}

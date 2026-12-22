package com.ls.entertainment.puzzleidol.data.di

import com.ls.entertainment.puzzleidol.data.image.CoilImageRepository
import com.ls.entertainment.puzzleidol.data.image.ImageRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
interface ImageModule {
    @Binds fun repository(impl: CoilImageRepository): ImageRepository
}

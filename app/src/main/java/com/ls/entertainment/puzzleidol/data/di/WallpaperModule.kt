package com.ls.entertainment.puzzleidol.data.di

import com.ls.entertainment.puzzleidol.data.wallpaper.SystemWallpapers
import com.ls.entertainment.puzzleidol.data.wallpaper.Wallpapers
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
interface WallpaperModule {
    @Binds fun wallpapers(impl: SystemWallpapers): Wallpapers
}

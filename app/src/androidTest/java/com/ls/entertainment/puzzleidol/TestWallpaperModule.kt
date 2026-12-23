package com.ls.entertainment.puzzleidol

import android.graphics.Bitmap
import com.ls.entertainment.puzzleidol.data.di.WallpaperModule
import com.ls.entertainment.puzzleidol.data.image.CropRect
import com.ls.entertainment.puzzleidol.data.wallpaper.WallpaperTarget
import com.ls.entertainment.puzzleidol.data.wallpaper.Wallpapers
import dagger.Module
import dagger.Provides
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn

/** Records instead of changing the wallpaper of the device under test. */
object FakeWallpapers : Wallpapers {
    override var allowed = true
    override var lockScreenCovered = false
    val calls = mutableListOf<Pair<CropRect, WallpaperTarget>>()

    override suspend fun set(image: Bitmap, crop: CropRect, width: Int, height: Int, target: WallpaperTarget): Boolean {
        calls += crop to target
        return true
    }

    fun reset() {
        allowed = true
        lockScreenCovered = false
        calls.clear()
    }
}

@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [WallpaperModule::class])
object TestWallpaperModule {
    @Provides
    fun wallpapers(): Wallpapers = FakeWallpapers
}

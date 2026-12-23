package com.ls.entertainment.puzzleidol

import com.ls.entertainment.puzzleidol.data.custom.ImageSize
import com.ls.entertainment.puzzleidol.data.custom.ImageProbe
import android.graphics.Bitmap
import com.ls.entertainment.puzzleidol.data.custom.ImageFetcher
import com.ls.entertainment.puzzleidol.data.di.FetcherModule
import dagger.Module
import dagger.Provides
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import java.io.ByteArrayOutputStream

/** UI tests import pictures without a network. */
@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [FetcherModule::class])
object TestFetcherModule {
    @Provides
    fun probe(): ImageProbe = ImageProbe { url, _ ->
        if (url.endsWith("/small")) ImageSize(100, 100) else ImageSize(600, 800)
    }

    @Provides
    fun fetcher(): ImageFetcher = ImageFetcher { _, _ ->
        ByteArrayOutputStream().also {
            Bitmap.createBitmap(600, 800, Bitmap.Config.ARGB_8888)
                .apply { eraseColor(-0xbbcc) }
                .compress(Bitmap.CompressFormat.PNG, 100, it)
        }.toByteArray()
    }
}

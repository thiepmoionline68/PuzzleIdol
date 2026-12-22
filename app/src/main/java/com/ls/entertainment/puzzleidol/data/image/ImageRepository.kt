package com.ls.entertainment.puzzleidol.data.image

import android.content.Context
import android.graphics.Bitmap
import coil3.SingletonImageLoader
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.size.Precision
import coil3.size.Scale
import coil3.toBitmap
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

interface ImageRepository {
    /** A 3:4 bitmap decoded for a board of the given size, or null when it cannot be loaded. */
    suspend fun load(url: String, maxWidth: Int, maxHeight: Int): Bitmap?

    /** Downloads a remote picture into the disk cache ahead of time; failures are ignored. */
    suspend fun prefetch(url: String)
}

class CoilImageRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) : ImageRepository {
    override suspend fun prefetch(url: String) {
        if (!url.startsWith("https://")) return
        val request = ImageRequest.Builder(context)
            .data(url)
            .memoryCachePolicy(CachePolicy.DISABLED)
            // The disk cache keeps the full file; decoding it small saves memory.
            .size(64)
            .build()
        SingletonImageLoader.get(context).execute(request)
    }

    override suspend fun load(url: String, maxWidth: Int, maxHeight: Int): Bitmap? {
        val request = ImageRequest.Builder(context)
            .data(url)
            .size(maxWidth, maxHeight)
            .scale(Scale.FILL)
            .precision(Precision.INEXACT)
            // Pieces are cut out of this bitmap, so it must be readable.
            .allowHardware(false)
            .build()
        val result = SingletonImageLoader.get(context).execute(request) as? SuccessResult
            ?: return null
        return withContext(Dispatchers.Default) {
            val source = result.image.toBitmap()
            val crop = centerCrop(source.width, source.height)
            Bitmap.createBitmap(source, crop.x, crop.y, crop.width, crop.height)
        }
    }
}

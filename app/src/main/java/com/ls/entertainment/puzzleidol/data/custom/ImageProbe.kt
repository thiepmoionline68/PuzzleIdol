package com.ls.entertainment.puzzleidol.data.custom

import android.graphics.BitmapFactory
import java.io.InputStream

data class ImageSize(val width: Int, val height: Int) {
    val shortSide: Int get() = minOf(width, height)
}

/** Width and height of a remote picture without downloading it all; null when unknown. */
fun interface ImageProbe {
    suspend fun size(url: String, pageUrl: String): ImageSize?
}

/** Reads only as far as the size needs. Null for anything the importer would not take. */
fun sizeOf(stream: InputStream): ImageSize? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeStream(stream, null, bounds)
    return ImageSize(bounds.outWidth, bounds.outHeight)
        .takeIf { bounds.outMimeType in IMAGE_TYPES && it.shortSide > 0 }
}

val IMAGE_TYPES = setOf("image/jpeg", "image/png", "image/webp")

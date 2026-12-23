package com.ls.entertainment.puzzleidol.data.custom

import android.graphics.BitmapFactory
import java.io.FilterInputStream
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
    // The WebP decoder reads its whole input even for the size, so it only gets the start.
    BitmapFactory.decodeStream(Head(stream, HEAD_BYTES), null, bounds)
    return ImageSize(bounds.outWidth, bounds.outHeight)
        .takeIf { bounds.outMimeType in IMAGE_TYPES && it.shortSide > 0 }
}

val IMAGE_TYPES = setOf("image/jpeg", "image/png", "image/webp")

// Room for the large EXIF and colour profile blocks some JPEG files start with.
private const val HEAD_BYTES = 256 * 1024

/** The first [left] bytes of a stream, then end of file. */
private class Head(stream: InputStream, private var left: Int) : FilterInputStream(stream) {
    override fun read(): Int = if (left <= 0) -1 else super.read().also { if (it >= 0) left-- }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
        if (left <= 0) return -1
        return super.read(buffer, offset, minOf(length, left)).also { if (it > 0) left -= it }
    }

    override fun skip(count: Long): Long = super.skip(minOf(count, left.toLong())).also { left -= it.toInt() }

    override fun available(): Int = minOf(super.available(), left)

    // Rewinding would hand out the budget twice.
    override fun markSupported() = false
}

package com.ls.entertainment.puzzleidol.data.custom

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import com.ls.entertainment.puzzleidol.data.image.centerCrop
import java.io.File
import java.util.UUID
import kotlin.math.max
import kotlin.math.min
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/** Downloads one file, or null when that fails or it is larger than [MAX_BYTES]. */
fun interface ImageFetcher {
    suspend fun fetch(url: String, pageUrl: String): ByteArray?
}

/** [skipped] counts addresses that were not a large enough picture or could not be downloaded. */
data class ImportResult(val pictures: List<ImportedPicture>, val skipped: Int)

class ImageImporter(private val fetcher: ImageFetcher, private val directory: File) {
    /** Saves up to [max] pictures; [onProgress] gets the number of addresses handled. */
    suspend fun import(
        urls: List<String>,
        pageUrl: String,
        max: Int,
        onProgress: (Int) -> Unit,
    ): ImportResult = withContext(Dispatchers.IO) {
        val saved = mutableListOf<ImportedPicture>()
        var skipped = 0
        try {
            for ((index, url) in urls.withIndex()) {
                if (saved.size >= max) break
                ensureActive()
                val file = fetcher.fetch(url, pageUrl)?.let(::store)
                if (file == null) skipped++ else saved += ImportedPicture(url, file)
                onProgress(index + 1)
            }
        } catch (e: Exception) {
            // Cancelled, or the disk is full: nothing will refer to these files.
            saved.forEach { it.file.delete() }
            throw e
        }
        ImportResult(saved, skipped)
    }

    /** Null when the bytes are not a usable picture. A full disk throws. */
    private fun store(bytes: ByteArray): File? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outMimeType !in TYPES || min(bounds.outWidth, bounds.outHeight) < MIN_SIDE) return null
        val options = BitmapFactory.Options()
        // Halve while decoding, so a huge photo does not run out of memory.
        options.inSampleSize = 1
        val shown = centerCrop(bounds.outWidth, bounds.outHeight)
        while (max(shown.width, shown.height) / (options.inSampleSize * 2) >= MAX_SIDE) {
            options.inSampleSize *= 2
        }
        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options) ?: return null
        val turn = Matrix().apply { postRotate(rotation(bytes)) }
        val upright = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, turn, true)
        // Cut to the board's 3:4 first, so shrinking a wide picture does not waste its pixels.
        val crop = centerCrop(upright.width, upright.height)
        val scale = min(1f, MAX_SIDE.toFloat() / max(crop.width, crop.height))
        val shrink = Matrix().apply { setScale(scale, scale) }
        val result = Bitmap.createBitmap(upright, crop.x, crop.y, crop.width, crop.height, shrink, true)
        directory.mkdirs()
        val file = File(directory, "${UUID.randomUUID()}.jpg")
        try {
            file.outputStream().use { check(result.compress(Bitmap.CompressFormat.JPEG, 90, it)) }
        } catch (e: Exception) {
            file.delete()
            throw e
        }
        return file
    }

    // Re-encoding drops the EXIF tag, so a sideways photo has to be turned now.
    private fun rotation(bytes: ByteArray): Float = try {
        when (ExifInterface(bytes.inputStream()).getAttributeInt(ExifInterface.TAG_ORIENTATION, 0)) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
    } catch (_: Exception) {
        0f
    }

    private companion object {
        val TYPES = setOf("image/jpeg", "image/png", "image/webp")
    }
}

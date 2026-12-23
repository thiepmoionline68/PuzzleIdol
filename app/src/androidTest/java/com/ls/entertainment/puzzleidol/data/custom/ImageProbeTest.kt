package com.ls.entertainment.puzzleidol.data.custom

import android.graphics.Bitmap
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.ByteArrayOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ImageProbeTest {
    private fun image(format: Bitmap.CompressFormat) = ByteArrayOutputStream().also {
        Bitmap.createBitmap(640, 960, Bitmap.Config.ARGB_8888).compress(format, 90, it)
    }.toByteArray()

    @Test
    fun readsTheSize_fromTheStartOfTheFile() {
        for (format in listOf(Bitmap.CompressFormat.JPEG, Bitmap.CompressFormat.PNG, Bitmap.CompressFormat.WEBP)) {
            val bytes = image(format)
            val head = bytes.copyOf(bytes.size / 2)
            assertEquals(format.name, ImageSize(640, 960), sizeOf(head.inputStream()))
        }
    }

    @Test
    fun aLargeFile_isNotReadToTheEnd() {
        val noise = java.util.Random(1)
        val bitmap = Bitmap.createBitmap(
            IntArray(1500 * 1500) { noise.nextInt() or -0x1000000 }, 1500, 1500, Bitmap.Config.ARGB_8888,
        )
        for (format in listOf(Bitmap.CompressFormat.JPEG, Bitmap.CompressFormat.PNG, Bitmap.CompressFormat.WEBP)) {
            val bytes = ByteArrayOutputStream().also { bitmap.compress(format, 100, it) }.toByteArray()
            val source = bytes.inputStream()
            assertEquals(format.name, ImageSize(1500, 1500), sizeOf(source))
            val read = bytes.size - source.available()
            assertTrue("${format.name} read $read of ${bytes.size}", read <= 300 * 1024)
        }
    }

    @Test
    fun garbageAndUnusableFormats_haveNoSize() {
        assertNull(sizeOf("<html></html>".byteInputStream()))
        assertNull(sizeOf(ByteArray(0).inputStream()))
        // a 1x1 GIF: the importer does not take GIF, so it has no size either
        val gif = byteArrayOf(71, 73, 70, 56, 57, 97, 1, 0, 1, 0, 0, 0, 0, 59)
        assertNull(sizeOf(gif.inputStream()))
    }
}

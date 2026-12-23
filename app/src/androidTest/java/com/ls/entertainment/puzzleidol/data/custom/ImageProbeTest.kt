package com.ls.entertainment.puzzleidol.data.custom

import android.graphics.Bitmap
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.ByteArrayOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
    fun garbageAndUnusableFormats_haveNoSize() {
        assertNull(sizeOf("<html></html>".byteInputStream()))
        assertNull(sizeOf(ByteArray(0).inputStream()))
        // a 1x1 GIF: the importer does not take GIF, so it has no size either
        val gif = byteArrayOf(71, 73, 70, 56, 57, 97, 1, 0, 1, 0, 0, 0, 0, 59)
        assertNull(sizeOf(gif.inputStream()))
    }
}

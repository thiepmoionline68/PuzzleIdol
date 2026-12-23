package com.ls.entertainment.puzzleidol.data.custom

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.ByteArrayOutputStream
import java.io.File
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ImageImporterTest {
    private val directory = File(ApplicationProvider.getApplicationContext<Context>().cacheDir, "import-test")

    private fun png(width: Int, height: Int) = ByteArrayOutputStream().also {
        Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.PNG, 100, it)
    }.toByteArray()

    private val pages = mapOf(
        "https://x/big" to png(2000, 3000),
        "https://x/ok" to png(600, 800),
        "https://x/icon" to png(64, 64),
        "https://x/text" to "<html>".toByteArray(),
    )
    private val importer = ImageImporter({ url, _ -> pages[url] }, directory)

    @After
    fun clean() {
        directory.deleteRecursively()
    }

    private fun files() = directory.listFiles().orEmpty()

    @Test
    fun keepsLargePictures_shrunk_andCountsTheRest() = runBlocking {
        val progress = mutableListOf<Int>()
        val result = importer.import(
            listOf("https://x/big", "https://x/icon", "https://x/gone", "https://x/text", "https://x/ok"),
            "https://x/page", max = 30,
        ) { progress += it }

        assertEquals(listOf("https://x/big", "https://x/ok"), result.pictures.map { it.sourceUrl })
        assertEquals(3, result.skipped)
        assertEquals(listOf(1, 2, 3, 4, 5), progress)
        val sizes = result.pictures.map { BitmapFactory.decodeFile(it.file.path).run { width to height } }
        assertEquals(listOf(1080 to 1440, 600 to 800), sizes)
    }

    @Test
    fun widePicture_isCroppedBeforeShrinking_soItStaysSharp() = runBlocking {
        val wide = ImageImporter({ _, _ -> png(4000, 1000) }, directory)
        val file = wide.import(listOf("https://x/banner"), "https://x/", 1) {}.pictures.single().file
        assertEquals(750 to 1000, BitmapFactory.decodeFile(file.path).run { width to height })
    }

    @Test
    fun stopsAtTheLimit() = runBlocking {
        val result = importer.import(listOf("https://x/ok", "https://x/big"), "https://x/", max = 1) {}
        assertEquals(1, result.pictures.size)
        assertEquals(1, files().size)
    }

    @Test
    fun cancelling_leavesNoFiles() = runBlocking {
        val waiting = CompletableDeferred<Unit>()
        val slow = ImageImporter(
            { url, _ -> if (url.endsWith("ok")) pages[url] else awaitCancellation().also { waiting.complete(Unit) } },
            directory,
        )
        val job = launch { slow.import(listOf("https://x/ok", "https://x/never"), "https://x/", 30) {} }
        while (files().isEmpty()) kotlinx.coroutines.delay(20)

        job.cancelAndJoin()

        assertEquals(0, files().size)
    }
}

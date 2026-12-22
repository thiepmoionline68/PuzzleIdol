package com.ls.entertainment.puzzleidol.data.image

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CoilImageRepositoryTest {
    private val repository = CoilImageRepository(ApplicationProvider.getApplicationContext())

    @Test
    fun bundledPicture_isCroppedTo3by4() = runBlocking {
        val bitmap = repository.load("file:///android_asset/images/aodai_01.webp", 300, 400)
        assertNotNull(bitmap)
        assertEquals(bitmap!!.width * 4, bitmap.height * 3)
    }

    @Test
    fun unreachableUrl_isNull() = runBlocking {
        assertNull(repository.load("https://unreachable.invalid/a.png", 300, 400))
    }
}

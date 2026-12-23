package com.ls.entertainment.puzzleidol.data.custom

import android.content.Context
import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ls.entertainment.puzzleidol.data.model.Difficulty
import com.ls.entertainment.puzzleidol.data.model.SavedGame
import com.ls.entertainment.puzzleidol.data.player.PlayerDatabase
import com.ls.entertainment.puzzleidol.data.player.RoomPlayerRepository
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CustomCollectionRepositoryTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val database = Room
        .inMemoryDatabaseBuilder(context, PlayerDatabase::class.java)
        .setDriver(BundledSQLiteDriver())
        .build()
    private val repository = RoomCustomCollectionRepository(database.customDao())
    private val player = RoomPlayerRepository(database.playerDao())

    @After
    fun close() = database.close()

    private fun picture(source: String) = ImportedPicture(
        source, File(context.cacheDir, "own-${System.nanoTime()}.jpg").apply { writeText("x") },
    )

    private suspend fun all() = repository.collections.first()

    @Test
    fun add_thenAddWithTheSameName_growsOneCollection() = runBlocking {
        val id = repository.add("Mèo", listOf(picture("https://x/1")))
        assertEquals(id, repository.add("mèo ", listOf(picture("https://x/2"))))
        val collection = all().single()
        assertEquals("Mèo", collection.title)
        assertEquals(listOf("Mèo 1", "Mèo 2"), collection.pictures.map { it.title })
        assertEquals(true, collection.custom)
        assertEquals(0, collection.unlockPrice)
        assertEquals(setOf("https://x/1", "https://x/2"), repository.sourceUrls("MÈO"))
    }

    @Test
    fun missingFiles_areHidden() = runBlocking {
        val gone = picture("https://x/1")
        repository.add("a", listOf(gone, picture("https://x/2")))
        repository.add("b", listOf(picture("https://x/3").also { it.file.delete() }))
        gone.file.delete()
        assertEquals(listOf(1), all().map { it.pictures.size })
        // A lost file can be downloaded again instead of counting as already there.
        assertEquals(setOf("https://x/2"), repository.sourceUrls("a"))
        assertEquals(emptySet<String>(), repository.sourceUrls("b"))
    }

    @Test
    fun delete_removesFilesStarsAndSavedGames() = runBlocking {
        val picture = picture("https://x/1")
        val id = repository.add("a", listOf(picture))
        val pictureId = all().single().pictures.single().id
        player.recordWin(pictureId, Difficulty.EASY, false, 1)
        player.saveGame(pictureId, Difficulty.MEDIUM, SavedGame("0", 1))

        repository.delete(id)

        assertEquals(emptyList<Any>(), all())
        assertFalse(picture.file.exists())
        assertEquals(emptyMap<String, Any>(), player.player.first().stars)
        assertNull(player.savedGame(pictureId, Difficulty.MEDIUM))
    }
}

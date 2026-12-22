package com.ls.entertainment.puzzleidol.data.player

import android.content.Context
import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ls.entertainment.puzzleidol.data.model.Difficulty
import com.ls.entertainment.puzzleidol.data.model.PlayerState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PlayerRepositoryTest {
    private val database = Room
        .inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), PlayerDatabase::class.java)
        .setDriver(BundledSQLiteDriver())
        .build()
    private val repository = RoomPlayerRepository(database.playerDao())

    @After
    fun close() = database.close()

    @Test
    fun newPlayer_isAllZero() = runBlocking {
        assertEquals(PlayerState(), repository.player.first())
    }

    @Test
    fun tutorialSeen_persists() = runBlocking {
        repository.setTutorialSeen()
        repository.setTutorialSeen()
        assertTrue(repository.player.first().tutorialSeen)
    }

    @Test
    fun sameCompletionTwice_oneStar() = runBlocking {
        repository.recordCompletion("a", Difficulty.EASY)
        repository.recordCompletion("a", Difficulty.EASY)
        assertEquals(mapOf("a" to setOf(Difficulty.EASY)), repository.player.first().stars)
    }

    @Test
    fun hardUnlocks_atFifthDistinctPicture() = runBlocking {
        for (id in listOf("a", "b", "c", "d")) repository.recordCompletion(id, Difficulty.EASY)
        repository.recordCompletion("a", Difficulty.MEDIUM)
        assertFalse(repository.player.first().hardUnlocked)
        repository.recordCompletion("e", Difficulty.EASY)
        assertTrue(repository.player.first().hardUnlocked)
    }
}

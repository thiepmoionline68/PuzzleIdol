package com.ls.entertainment.puzzleidol.ui.game

import android.graphics.Bitmap
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ls.entertainment.puzzleidol.data.catalog.CatalogRepository
import com.ls.entertainment.puzzleidol.data.image.ImageRepository
import com.ls.entertainment.puzzleidol.data.model.Catalog
import com.ls.entertainment.puzzleidol.data.model.Difficulty
import com.ls.entertainment.puzzleidol.data.model.Picture
import com.ls.entertainment.puzzleidol.data.model.PuzzleCollection
import com.ls.entertainment.puzzleidol.data.model.SavedGame
import com.ls.entertainment.puzzleidol.data.player.PlayerDatabase
import com.ls.entertainment.puzzleidol.data.player.RoomPlayerRepository
import com.ls.entertainment.puzzleidol.ui.common.UiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.job
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GameViewModelTest {
    private val picture = Picture("a", "A", "", "https://x/a.png", "https://x/a.png")
    private val catalog = object : CatalogRepository {
        override val catalog = flowOf(
            Catalog(1, listOf(PuzzleCollection("c", "C", "", 0, listOf(picture))))
        )
        override suspend fun refresh() = Unit
    }

    private class FakeImages(var result: Bitmap?) : ImageRepository {
        var calls = 0
        override suspend fun prefetch(url: String) = Unit
        override suspend fun load(url: String, maxWidth: Int, maxHeight: Int): Bitmap? {
            calls++
            return result
        }
    }

    private val database = Room
        .inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext(), PlayerDatabase::class.java)
        .setDriver(BundledSQLiteDriver())
        .build()
    private val player = RoomPlayerRepository(database.playerDao())
    private val images = FakeImages(Bitmap.createBitmap(30, 40, Bitmap.Config.ARGB_8888))

    // EASY is 3x4; only the first two pieces are swapped.
    private val almostSolved = SavedGame("1,0,2,3,4,5,6,7,8,9,10,11", 7)

    private val viewModels = mutableListOf<GameViewModel>()

    @After
    fun close() {
        // They observe the database until cancelled, and crash if it closes first.
        runBlocking { viewModels.forEach { it.viewModelScope.coroutineContext.job.cancelAndJoin() } }
        database.close()
    }

    private fun viewModel(id: String = "a") = GameViewModel(
        SavedStateHandle(mapOf("pictureId" to id, "difficulty" to Difficulty.EASY)),
        catalog, images, player,
    ).also { viewModels += it }

    private suspend fun onMain(block: () -> Unit) = withContext(Dispatchers.Main) { block() }

    private suspend fun GameViewModel.await(until: (UiState<GameState>) -> Boolean) =
        withTimeout(5_000) { uiState.first(until) }

    private suspend fun GameViewModel.loaded(): GameState {
        onMain { load(300, 400) }
        return (await { it !is UiState.Loading } as UiState.Success).data
    }

    private suspend fun eventually(check: suspend () -> Boolean) =
        withTimeout(5_000) { while (!check()) kotlinx.coroutines.delay(20) }

    @Test
    fun loadFails_isError_thenRetrySucceeds() = runBlocking {
        val bitmap = images.result
        images.result = null
        val viewModel = viewModel()
        onMain { viewModel.load(300, 400) }
        assertEquals(UiState.Error, viewModel.await { it !is UiState.Loading })
        images.result = bitmap
        onMain { viewModel.retry() }
        viewModel.await { it is UiState.Success }
        onMain { viewModel.load(400, 300) }
        assertEquals("a loaded picture is not fetched again", 2, images.calls)
    }

    @Test
    fun unknownPictureId_isError() = runBlocking {
        val viewModel = viewModel("gone")
        onMain { viewModel.load(300, 400) }
        assertEquals(UiState.Error, viewModel.await { it !is UiState.Loading })
    }

    @Test
    fun resumesTheSavedBoard_andSavesEveryMove() = runBlocking {
        val reversed = SavedGame("11,10,9,8,7,6,5,4,3,2,1,0", 7)
        player.saveGame("a", Difficulty.EASY, reversed)
        val viewModel = viewModel()
        val state = viewModel.loaded()
        assertEquals(reversed.tiles, state.board.save())
        assertEquals(7, state.moves)

        onMain { viewModel.move(0, 2) }

        eventually { player.savedGame("a", Difficulty.EASY)?.moves == 8 }
        assertEquals("9,10,11,8,7,6,5,4,3,2,1,0", player.savedGame("a", Difficulty.EASY)!!.tiles)
    }

    @Test
    fun solving_paysOnce_andClearsTheSave() = runBlocking {
        player.saveGame("a", Difficulty.EASY, almostSolved)
        val viewModel = viewModel()
        viewModel.loaded()

        onMain {
            viewModel.move(0, 1)
            viewModel.move(0, 1) // ignored: the game is over
        }

        val done = viewModel.await { (it as? UiState.Success)?.data?.earned != null }
        // only picture in the catalog, so it is also the daily one
        assertEquals(40, (done as UiState.Success).data.earned)
        assertEquals(40, player.player.first().coins)
        assertNull(player.savedGame("a", Difficulty.EASY))
    }

    @Test
    fun solvedSave_leftByACrash_isStillPaid() = runBlocking {
        player.saveGame("a", Difficulty.EASY, SavedGame("0,1,2,3,4,5,6,7,8,9,10,11", 9))
        val viewModel = viewModel()
        viewModel.loaded()
        viewModel.await { (it as? UiState.Success)?.data?.earned != null }
        assertEquals(40, player.player.first().coins)
    }

    @Test
    fun hint_withoutCoins_changesNothing() = runBlocking {
        player.saveGame("a", Difficulty.EASY, almostSolved)
        val viewModel = viewModel()
        val state = viewModel.loaded()
        assertEquals(false, state.canHint)
        assertEquals(30, state.missingCoins)
        onMain { viewModel.hint() }
        kotlinx.coroutines.delay(200)
        assertEquals(almostSolved, player.savedGame("a", Difficulty.EASY))
    }

    @Test
    fun clock_counts_isSaved_resumes_andStopsWhenSolved() = runBlocking {
        player.saveGame("a", Difficulty.EASY, SavedGame(almostSolved.tiles, 7, 60))
        val viewModel = viewModel()
        assertEquals(60, viewModel.loaded().seconds)

        onMain { repeat(3) { viewModel.tick() } }
        onMain { viewModel.pause() }
        eventually { player.savedGame("a", Difficulty.EASY)?.seconds == 63 }

        onMain { viewModel.move(0, 1) }
        onMain { viewModel.tick() }
        val done = viewModel.await { (it as? UiState.Success)?.data?.earned != null }
        assertEquals(63, (done as UiState.Success).data.seconds)
    }
}

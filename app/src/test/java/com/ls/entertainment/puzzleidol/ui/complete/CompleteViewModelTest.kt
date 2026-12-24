package com.ls.entertainment.puzzleidol.ui.complete

import androidx.lifecycle.SavedStateHandle
import com.ls.entertainment.puzzleidol.FakeCatalogRepository
import com.ls.entertainment.puzzleidol.FakePlayerRepository
import com.ls.entertainment.puzzleidol.MainDispatcherRule
import com.ls.entertainment.puzzleidol.catalogOf
import com.ls.entertainment.puzzleidol.collection
import com.ls.entertainment.puzzleidol.data.model.Difficulty
import com.ls.entertainment.puzzleidol.data.model.PlayerState
import com.ls.entertainment.puzzleidol.ui.common.UiState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class CompleteViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private suspend fun data(pictureId: String, done: List<String>): CompleteData {
        val viewModel = CompleteViewModel(
            SavedStateHandle(mapOf("pictureId" to pictureId)),
            FakeCatalogRepository(catalogOf(collection("c", 0, "a", "b", "c1"))),
            FakePlayerRepository(PlayerState(stars = done.associateWith { setOf(Difficulty.EASY) })),
        )
        return (viewModel.uiState.first { it !is UiState.Loading } as UiState.Success).data
    }

    @Test
    fun next_isTheFollowingUnfinishedPicture_wrappingAround() = runTest {
        assertEquals("c1", data("b", listOf("b")).nextPictureId)
        assertEquals("b", data("c1", listOf("c1", "a")).nextPictureId)
    }

    @Test
    fun next_isNull_whenTheCollectionIsFinished() = runTest {
        val data = data("a", listOf("a", "b", "c1"))
        assertNull(data.nextPictureId)
        assertEquals("c", data.collectionId)
    }

    @Test
    fun coinsAreDoubled_onlyOnce() = runTest {
        val player = FakePlayerRepository()
        val viewModel = CompleteViewModel(
            SavedStateHandle(mapOf("pictureId" to "a")),
            FakeCatalogRepository(catalogOf(collection("c", 0, "a"))),
            player,
        )
        viewModel.doubleCoins(10)
        viewModel.doubleCoins(10)
        assertEquals(10, player.player.value.coins)
        assertEquals(true, viewModel.doubled)
    }
}

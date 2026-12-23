package com.ls.entertainment.puzzleidol.ui.collection

import com.ls.entertainment.puzzleidol.FakeCustomCollections
import androidx.lifecycle.SavedStateHandle
import com.ls.entertainment.puzzleidol.FakeCatalogRepository
import com.ls.entertainment.puzzleidol.FakeImageRepository
import com.ls.entertainment.puzzleidol.FakePlayerRepository
import com.ls.entertainment.puzzleidol.MainDispatcherRule
import com.ls.entertainment.puzzleidol.catalogOf
import com.ls.entertainment.puzzleidol.collection
import com.ls.entertainment.puzzleidol.data.model.Difficulty
import com.ls.entertainment.puzzleidol.data.model.PlayerState
import com.ls.entertainment.puzzleidol.ui.common.UiState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class CollectionViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val catalog = FakeCatalogRepository(catalogOf(collection("c", 0, "a", "b")))
    private val player = FakePlayerRepository(
        PlayerState(stars = mapOf("a" to setOf(Difficulty.EASY, Difficulty.HARD)))
    )

    private val images = FakeImageRepository()
    private val own = FakeCustomCollections()

    private fun viewModel(id: String) =
        CollectionViewModel(SavedStateHandle(mapOf("collectionId" to id)), catalog, player, images, own)

    @Test
    fun unknownId_isError() = runTest {
        assertEquals(UiState.Error, viewModel("gone").uiState.first { it !is UiState.Loading })
    }

    @Test
    fun openingACollection_prefetchesItsPictures() = runTest {
        viewModel("c")
        assertEquals(listOf("https://x/a.png", "https://x/b.png"), images.prefetched)
    }

    @Test
    fun prefetch_runsOneAtATime() = runTest {
        images.network = CompletableDeferred()
        viewModel("c")
        assertEquals(listOf("https://x/a.png"), images.prefetched)
        images.network.complete(Unit)
        assertEquals(2, images.prefetched.size)
    }

    @Test
    fun chest_opensOnlyForAFinishedCollection_andOnce() = runTest {
        val viewModel = viewModel("c")
        suspend fun chest() = (viewModel.uiState.first { it !is UiState.Loading } as UiState.Success).data.chest

        assertEquals(ChestState.LOCKED, chest())
        viewModel.openChest()
        assertEquals(emptySet<String>(), player.player.value.openedChests)

        player.player.value = player.player.value.copy(
            stars = mapOf("a" to setOf(Difficulty.EASY), "b" to setOf(Difficulty.EASY))
        )
        assertEquals(ChestState.READY, chest())
        viewModel.openChest()
        assertEquals(ChestState.OPENED, chest())
    }

    @Test
    fun starsPerPicture() = runTest {
        val data = (viewModel("c").uiState.first { it !is UiState.Loading } as UiState.Success).data

        assertEquals("title c", data.title)
        assertEquals(1, data.done)
        assertEquals(listOf("a" to 2, "b" to 0), data.pictures.map { it.id to it.stars })
    }

    @Test
    fun ownCollection_hasNoChest_andCanBeDeleted() = runTest {
        own.collections.value = listOf(collection("c", 0, "a"))
        catalog.catalog.value = catalogOf(collection("c", 0, "a").copy(custom = true))
        val viewModel = viewModel("c")
        val data = (viewModel.uiState.first { it !is UiState.Loading } as UiState.Success).data
        assertEquals(ChestState.NONE, data.chest)

        viewModel.delete()

        assertEquals(emptyList<Any>(), own.collections.value)
    }
}

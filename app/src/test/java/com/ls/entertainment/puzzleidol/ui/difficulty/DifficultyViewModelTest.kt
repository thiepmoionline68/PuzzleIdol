package com.ls.entertainment.puzzleidol.ui.difficulty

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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class DifficultyViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val catalog = FakeCatalogRepository(catalogOf(collection("c", 0, "a")))

    private fun viewModel(id: String, completed: List<String>) = DifficultyViewModel(
        SavedStateHandle(mapOf("pictureId" to id)),
        catalog,
        FakePlayerRepository(PlayerState(stars = completed.associateWith { setOf(Difficulty.EASY) })),
    )

    private suspend fun DifficultyViewModel.settled() = uiState.first { it !is UiState.Loading }

    @Test
    fun hardDisabled_below5Completed() = runTest {
        val data = (viewModel("a", listOf("a", "b", "c", "d")).settled() as UiState.Success).data
        assertFalse(data.hardUnlocked)
        assertEquals(1, data.picturesToHard)
        assertEquals(setOf(Difficulty.EASY), data.done)
    }

    @Test
    fun hardEnabled_at5Completed() = runTest {
        val data = (viewModel("a", listOf("a", "b", "c", "d", "e")).settled() as UiState.Success).data
        assertTrue(data.hardUnlocked)
        assertEquals(0, data.picturesToHard)
    }

    @Test
    fun unknownPicture_isError() = runTest {
        assertEquals(UiState.Error, viewModel("gone", emptyList()).settled())
    }

    @Test
    fun ownPicture_isMarkedSoNoCoinsArePromised() = runTest {
        catalog.catalog.value = catalogOf(collection("c", 0, "a").copy(custom = true))
        val data = (viewModel("a", emptyList()).settled() as UiState.Success).data
        assertTrue(data.custom)
    }
}

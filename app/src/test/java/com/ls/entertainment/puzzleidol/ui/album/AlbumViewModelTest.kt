package com.ls.entertainment.puzzleidol.ui.album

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
import org.junit.Rule
import org.junit.Test

class AlbumViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    @Test
    fun showsFinishedPictures_andABadgePerFinishedCollection() = runTest {
        val easy = setOf(Difficulty.EASY)
        val viewModel = AlbumViewModel(
            FakeCatalogRepository(catalogOf(collection("c1", 0, "a", "b"), collection("c2", 0, "c", "d"))),
            // "old" is no longer in the catalog
            FakePlayerRepository(PlayerState(stars = mapOf("a" to easy, "b" to easy, "d" to easy, "old" to easy))),
        )

        val data = (viewModel.uiState.first { it !is UiState.Loading } as UiState.Success).data

        assertEquals(listOf("a", "b", "d"), data.pictures.map { it.id })
        assertEquals(listOf(true, false), data.badges.map { it.earned })
        assertEquals(1, data.earnedBadges)
    }
}

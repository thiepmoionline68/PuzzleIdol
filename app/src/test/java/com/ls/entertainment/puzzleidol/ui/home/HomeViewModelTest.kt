package com.ls.entertainment.puzzleidol.ui.home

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

class HomeViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    @Test
    fun mergesCatalogAndProgress() = runTest {
        val viewModel = HomeViewModel(
            FakeCatalogRepository(catalogOf(collection("c", 0, "a", "b"))),
            FakePlayerRepository(
                PlayerState(coins = 7, streakDays = 2, stars = mapOf("a" to setOf(Difficulty.EASY)))
            ),
        )

        val data = (viewModel.uiState.first { it !is UiState.Loading } as UiState.Success).data

        assertEquals(7, data.coins)
        assertEquals(2, data.streakDays)
        assertEquals(listOf(CollectionCard("c", "title c", "https://x/c.png", 1, 2, 0)), data.collections)
    }
}

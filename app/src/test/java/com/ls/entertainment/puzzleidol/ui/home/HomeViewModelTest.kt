package com.ls.entertainment.puzzleidol.ui.home

import com.ls.entertainment.puzzleidol.FakeCatalogRepository
import com.ls.entertainment.puzzleidol.FakePlayerRepository
import com.ls.entertainment.puzzleidol.MainDispatcherRule
import com.ls.entertainment.puzzleidol.catalogOf
import com.ls.entertainment.puzzleidol.collection
import com.ls.entertainment.puzzleidol.data.model.Difficulty
import com.ls.entertainment.puzzleidol.data.model.PlayerState
import com.ls.entertainment.puzzleidol.data.model.epochDay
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
    fun brokenStreakShowsZero_andClaimedBonusIsHidden() = runTest {
        val viewModel = HomeViewModel(
            FakeCatalogRepository(catalogOf(collection("c", 0, "a"))),
            FakePlayerRepository(
                PlayerState(streakDays = 9, lastWinDay = epochDay() - 2, lastDailyDay = epochDay())
            ),
        )

        val data = (viewModel.uiState.first { it !is UiState.Loading } as UiState.Success).data

        assertEquals(0, data.streakDays)
        assertEquals(false, data.dailyBonus)
    }

    @Test
    fun unlock_spendsCoinsAndOpensTheCard() = runTest {
        val player = FakePlayerRepository(PlayerState(coins = 310))
        val viewModel = HomeViewModel(
            FakeCatalogRepository(catalogOf(collection("paid", 300, "a"))), player,
        )
        suspend fun data() = viewModel.uiState.first { it !is UiState.Loading }
        assertEquals(true, (data() as UiState.Success).data.collections.single().locked)

        viewModel.unlock("paid", 300)

        assertEquals(false, (data() as UiState.Success).data.collections.single().locked)
        assertEquals(10, player.player.value.coins)
    }

    @Test
    fun mergesCatalogAndProgress() = runTest {
        val viewModel = HomeViewModel(
            FakeCatalogRepository(catalogOf(collection("c", 0, "a", "b"))),
            FakePlayerRepository(
                PlayerState(coins = 7, streakDays = 2, lastWinDay = epochDay(), stars = mapOf("a" to setOf(Difficulty.EASY)))
            ),
        )

        val data = (viewModel.uiState.first { it !is UiState.Loading } as UiState.Success).data

        assertEquals(7, data.coins)
        assertEquals(2, data.streakDays)
        assertEquals(true, data.dailyBonus)
        assertEquals(listOf(CollectionCard("c", "title c", "https://x/c.png", 1, 2, 0, locked = false)), data.collections)
    }
}

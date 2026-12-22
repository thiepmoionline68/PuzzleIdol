package com.ls.entertainment.puzzleidol.ui.streak

import com.ls.entertainment.puzzleidol.FakePlayerRepository
import com.ls.entertainment.puzzleidol.MainDispatcherRule
import com.ls.entertainment.puzzleidol.data.model.PlayerState
import com.ls.entertainment.puzzleidol.data.model.epochDay
import com.ls.entertainment.puzzleidol.ui.common.UiState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class StreakViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private suspend fun data(state: PlayerState) =
        (StreakViewModel(FakePlayerRepository(state)).uiState.first { it !is UiState.Loading }
            as UiState.Success).data

    private fun List<StreakDay>.states() = map { it.state }

    @Test
    fun fifthDay_matchesTheDesign() = runTest {
        val today = epochDay()
        val data = data(PlayerState(streakDays = 5, lastWinDay = today, lastClaimDay = today - 1))
        assertEquals(5, data.streak)
        assertEquals(30, data.claimable)
        assertEquals(
            List(4) { DayState.CLAIMED } + DayState.READY + List(2) { DayState.FUTURE },
            data.days.states(),
        )
    }

    @Test
    fun eighthDay_startsANewWeek() = runTest {
        val today = epochDay()
        val data = data(PlayerState(streakDays = 8, lastWinDay = today, lastClaimDay = today - 1))
        assertEquals(10, data.claimable)
        assertEquals(listOf(DayState.READY) + List(6) { DayState.FUTURE }, data.days.states())
    }

    @Test
    fun seventhDay_claimed_keepsTheFullWeek() = runTest {
        val today = epochDay()
        val data = data(PlayerState(streakDays = 7, lastWinDay = today, lastClaimDay = today))
        assertEquals(0, data.claimable)
        assertEquals(true, data.wonToday)
        assertEquals(List(7) { DayState.CLAIMED }, data.days.states())
    }

    @Test
    fun noStreak_isAllFuture() = runTest {
        val data = data(PlayerState())
        assertEquals(0, data.streak)
        assertEquals(false, data.wonToday)
        assertEquals(List(7) { DayState.FUTURE }, data.days.states())
    }
}

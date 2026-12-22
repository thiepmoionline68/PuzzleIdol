package com.ls.entertainment.puzzleidol.ui.streak

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ls.entertainment.puzzleidol.data.model.epochDay
import com.ls.entertainment.puzzleidol.data.model.streakOn
import com.ls.entertainment.puzzleidol.data.model.streakReward
import com.ls.entertainment.puzzleidol.data.model.unclaimedStreak
import com.ls.entertainment.puzzleidol.data.player.PlayerRepository
import com.ls.entertainment.puzzleidol.ui.common.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class DayState { CLAIMED, READY, FUTURE }

data class StreakDay(val reward: Int, val state: DayState)

data class StreakData(
    val streak: Int,
    /** The seven days of the week the streak is in. */
    val days: List<StreakDay>,
    val claimable: Int,
    val wonToday: Boolean,
)

@HiltViewModel
class StreakViewModel @Inject constructor(private val player: PlayerRepository) : ViewModel() {
    val uiState: StateFlow<UiState<StreakData>> = player.player
        .map { state ->
            val today = epochDay()
            val streak = state.streakOn(today)
            val unclaimed = state.unclaimedStreak(today)
            val weekStart = (streak - 1).coerceAtLeast(0) / 7 * 7
            val data = StreakData(
                streak = streak,
                days = (weekStart + 1..weekStart + 7).map { day ->
                    StreakDay(
                        reward = streakReward(day),
                        state = when {
                            day > streak -> DayState.FUTURE
                            day in unclaimed -> DayState.READY
                            else -> DayState.CLAIMED
                        },
                    )
                },
                claimable = unclaimed.sumOf(::streakReward),
                wonToday = state.lastWinDay == today,
            )
            UiState.Success(data) as UiState<StreakData>
        }
        .catch { emit(UiState.Error) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    fun claim() {
        // The popup closes right away; the coins must still arrive.
        viewModelScope.launch(NonCancellable) { player.claimStreak(epochDay()) }
    }
}

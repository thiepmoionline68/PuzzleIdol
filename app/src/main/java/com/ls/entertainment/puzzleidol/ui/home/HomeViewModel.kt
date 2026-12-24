package com.ls.entertainment.puzzleidol.ui.home

import kotlinx.coroutines.NonCancellable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ls.entertainment.puzzleidol.data.catalog.CatalogRepository
import com.ls.entertainment.puzzleidol.data.model.Picture
import com.ls.entertainment.puzzleidol.data.model.epochDay
import com.ls.entertainment.puzzleidol.data.model.streakOn
import com.ls.entertainment.puzzleidol.data.player.PlayerRepository
import com.ls.entertainment.puzzleidol.ui.common.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class HomeData(
    val coins: Int,
    val streakDays: Int,
    val daily: Picture?,
    /** True while today's bonus has not been collected. */
    val dailyBonus: Boolean,
    /** Rewarded ads already paid today. */
    val adRewards: Int,
    val collections: List<CollectionCard>,
)

data class CollectionCard(
    val id: String,
    val title: String,
    val coverUrl: String,
    val done: Int,
    val total: Int,
    val unlockPrice: Int,
    val locked: Boolean,
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    catalog: CatalogRepository,
    private val player: PlayerRepository,
) : ViewModel() {
    val uiState: StateFlow<UiState<HomeData>> =
        combine(catalog.catalog, player.player) { current, state ->
            val today = epochDay()
            val data = HomeData(
                coins = state.coins,
                streakDays = state.streakOn(today),
                daily = dailyPicture(current, today),
                dailyBonus = state.lastDailyDay != today,
                adRewards = state.adRewardsOn(today),
                collections = current.collections.map { c ->
                    CollectionCard(
                        id = c.id,
                        title = c.title,
                        coverUrl = c.coverUrl,
                        done = c.pictures.count { it.id in state.stars },
                        total = c.pictures.size,
                        unlockPrice = c.unlockPrice,
                        locked = c.unlockPrice > 0 && c.id !in state.unlocked,
                    )
                },
            )
            UiState.Success(data) as UiState<HomeData>
        }
            .catch { emit(UiState.Error) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    /** The ad was watched to the end. */
    fun adWatched(perDay: Int) {
        viewModelScope.launch(NonCancellable) { player.claimAdReward(epochDay(), perDay) }
    }

    fun unlock(collectionId: String, price: Int) {
        viewModelScope.launch { player.unlock(collectionId, price) }
    }
}

package com.ls.entertainment.puzzleidol.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ls.entertainment.puzzleidol.data.catalog.CatalogRepository
import com.ls.entertainment.puzzleidol.data.model.Picture
import com.ls.entertainment.puzzleidol.data.player.PlayerRepository
import com.ls.entertainment.puzzleidol.ui.common.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.TimeZone
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class HomeData(
    val coins: Int,
    val streakDays: Int,
    val daily: Picture?,
    val collections: List<CollectionCard>,
)

data class CollectionCard(
    val id: String,
    val title: String,
    val coverUrl: String,
    val done: Int,
    val total: Int,
    val unlockPrice: Int,
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    catalog: CatalogRepository,
    player: PlayerRepository,
) : ViewModel() {
    val uiState: StateFlow<UiState<HomeData>> =
        combine(catalog.catalog, player.player) { current, state ->
            val data = HomeData(
                coins = state.coins,
                streakDays = state.streakDays,
                daily = dailyPicture(current, today()),
                collections = current.collections.map { c ->
                    CollectionCard(
                        id = c.id,
                        title = c.title,
                        coverUrl = c.coverUrl,
                        done = c.pictures.count { it.id in state.stars },
                        total = c.pictures.size,
                        unlockPrice = c.unlockPrice,
                    )
                },
            )
            UiState.Success(data) as UiState<HomeData>
        }
            .catch { emit(UiState.Error) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    // java.time needs API 26; minSdk is 24.
    private fun today(): Long {
        val now = System.currentTimeMillis()
        return (now + TimeZone.getDefault().getOffset(now)) / 86_400_000
    }
}

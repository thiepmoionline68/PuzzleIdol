package com.ls.entertainment.puzzleidol.ui.album

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ls.entertainment.puzzleidol.data.catalog.CatalogRepository
import com.ls.entertainment.puzzleidol.data.player.PlayerRepository
import com.ls.entertainment.puzzleidol.ui.collection.PictureItem
import com.ls.entertainment.puzzleidol.ui.common.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class AlbumData(val pictures: List<PictureItem>, val badges: List<Badge>) {
    val earnedBadges: Int get() = badges.count { it.earned }
}

/** Earned by finishing every picture of a collection. */
data class Badge(val title: String, val coverUrl: String, val done: Int, val total: Int) {
    val earned: Boolean get() = done == total
}

@HiltViewModel
class AlbumViewModel @Inject constructor(
    catalog: CatalogRepository,
    player: PlayerRepository,
) : ViewModel() {
    val uiState: StateFlow<UiState<AlbumData>> =
        combine(catalog.catalog, player.player) { current, state ->
            val data = AlbumData(
                pictures = current.collections.flatMap { it.pictures }
                    .filter { it.id in state.stars }
                    .map { PictureItem(it.id, it.title, it.thumbUrl, state.stars[it.id]?.size ?: 0) },
                badges = current.collections.map { c ->
                    Badge(c.title, c.coverUrl, c.pictures.count { it.id in state.stars }, c.pictures.size)
                },
            )
            UiState.Success(data) as UiState<AlbumData>
        }
            .catch { emit(UiState.Error) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)
}

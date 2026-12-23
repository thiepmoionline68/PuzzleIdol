package com.ls.entertainment.puzzleidol.ui.difficulty

import com.ls.entertainment.puzzleidol.data.model.isCustom
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ls.entertainment.puzzleidol.data.catalog.CatalogRepository
import com.ls.entertainment.puzzleidol.data.model.Difficulty
import com.ls.entertainment.puzzleidol.data.player.PlayerRepository
import com.ls.entertainment.puzzleidol.ui.common.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class DifficultyData(
    val imageUrl: String,
    val done: Set<Difficulty>,
    val picturesToHard: Int,
    /** An own picture pays no coins. */
    val custom: Boolean,
) {
    val hardUnlocked: Boolean get() = picturesToHard == 0
}

@HiltViewModel
class DifficultyViewModel @Inject constructor(
    savedState: SavedStateHandle,
    catalog: CatalogRepository,
    player: PlayerRepository,
) : ViewModel() {
    private val pictureId: String = checkNotNull(savedState["pictureId"])

    val uiState: StateFlow<UiState<DifficultyData>> =
        combine(catalog.catalog, player.player) { current, state ->
            val picture = current.picture(pictureId) ?: return@combine UiState.Error
            UiState.Success(
                DifficultyData(
                    imageUrl = picture.imageUrl,
                    done = state.stars[pictureId].orEmpty(),
                    picturesToHard = state.picturesToHard,
                    custom = isCustom(pictureId) || current.collections.any { c ->
                        c.custom && c.pictures.any { it.id == pictureId }
                    },
                )
            )
        }
            .catch { emit(UiState.Error) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)
}

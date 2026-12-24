package com.ls.entertainment.puzzleidol.ui.complete

import kotlinx.coroutines.launch
import kotlinx.coroutines.NonCancellable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ls.entertainment.puzzleidol.data.catalog.CatalogRepository
import com.ls.entertainment.puzzleidol.data.player.PlayerRepository
import com.ls.entertainment.puzzleidol.ui.common.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

data class CompleteData(
    val imageUrl: String,
    val title: String,
    val story: String,
    val stars: Int,
    val collectionId: String,
    /** Null when every other picture of the collection is finished. */
    val nextPictureId: String?,
)

@HiltViewModel
class CompleteViewModel @Inject constructor(
    private val savedState: SavedStateHandle,
    catalog: CatalogRepository,
    private val player: PlayerRepository,
) : ViewModel() {
    private val pictureId: String = checkNotNull(savedState["pictureId"])

    val uiState: StateFlow<UiState<CompleteData>> =
        combine(catalog.catalog, player.player) { current, state ->
            val collection = current.collections.find { c -> c.pictures.any { it.id == pictureId } }
                ?: return@combine UiState.Error
            val index = collection.pictures.indexOfFirst { it.id == pictureId }
            val picture = collection.pictures[index]
            val others = collection.pictures.drop(index + 1) + collection.pictures.take(index)
            UiState.Success(
                CompleteData(
                    imageUrl = picture.imageUrl,
                    title = picture.title,
                    story = picture.story,
                    stars = state.stars[pictureId]?.size ?: 0,
                    collectionId = collection.id,
                    nextPictureId = others.firstOrNull { it.id !in state.stars }?.id,
                )
            )
        }
            .catch { emit(UiState.Error) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    /** Kept in saved state, so a recreated screen cannot offer it twice. */
    val doubled: Boolean get() = savedState.get<Boolean>(DOUBLED) == true

    fun doubleCoins(amount: Int) {
        if (doubled) return
        savedState[DOUBLED] = true
        viewModelScope.launch(NonCancellable) { player.addCoins(amount) }
    }

    private companion object {
        const val DOUBLED = "doubled"
    }
}

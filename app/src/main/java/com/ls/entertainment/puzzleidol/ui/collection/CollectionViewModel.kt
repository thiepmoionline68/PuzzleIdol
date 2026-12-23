package com.ls.entertainment.puzzleidol.ui.collection

import com.ls.entertainment.puzzleidol.data.custom.CustomCollectionRepository
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ls.entertainment.puzzleidol.data.catalog.CatalogRepository
import com.ls.entertainment.puzzleidol.data.image.ImageRepository
import com.ls.entertainment.puzzleidol.data.player.PlayerRepository
import com.ls.entertainment.puzzleidol.ui.common.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** NONE: an own collection, which has no chest and can be deleted. */
enum class ChestState { NONE, LOCKED, READY, OPENED }

data class CollectionData(
    val title: String,
    val done: Int,
    val pictures: List<PictureItem>,
    val chest: ChestState,
)

data class PictureItem(val id: String, val title: String, val imageUrl: String, val stars: Int)

@HiltViewModel
class CollectionViewModel @Inject constructor(
    savedState: SavedStateHandle,
    catalog: CatalogRepository,
    private val player: PlayerRepository,
    images: ImageRepository,
    private val own: CustomCollectionRepository,
) : ViewModel() {
    private val collectionId: String = checkNotNull(savedState["collectionId"])

    init {
        viewModelScope.launch {
            val pictures = catalog.catalog.first().collection(collectionId)?.pictures.orEmpty()
            // One at a time, so thumbnails and a tapped picture are not stuck behind these.
            pictures.forEach { images.prefetch(it.imageUrl) }
        }
    }

    val uiState: StateFlow<UiState<CollectionData>> =
        combine(catalog.catalog, player.player) { current, state ->
            val collection = current.collection(collectionId)
                ?: return@combine UiState.Error
            val done = collection.pictures.count { it.id in state.stars }
            UiState.Success(
                CollectionData(
                    title = collection.title,
                    done = done,
                    chest = when {
                        collection.custom -> ChestState.NONE
                        collectionId in state.openedChests -> ChestState.OPENED
                        done == collection.pictures.size -> ChestState.READY
                        else -> ChestState.LOCKED
                    },
                    pictures = collection.pictures.map {
                        PictureItem(it.id, it.title, it.thumbUrl, state.stars[it.id]?.size ?: 0)
                    },
                )
            )
        }
            .catch { emit(UiState.Error) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState.Loading)

    fun delete() {
        viewModelScope.launch(NonCancellable) { own.delete(collectionId) }
    }

    fun openChest() {
        viewModelScope.launch(NonCancellable) {
            val data = (uiState.value as? UiState.Success)?.data
            if (data?.chest == ChestState.READY) player.openChest(collectionId)
        }
    }
}

package com.ls.entertainment.puzzleidol.ui.game

import android.graphics.Bitmap
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ls.entertainment.puzzleidol.data.catalog.CatalogRepository
import com.ls.entertainment.puzzleidol.data.image.ImageRepository
import com.ls.entertainment.puzzleidol.ui.common.UiState
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@HiltViewModel
class GameViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val catalog: CatalogRepository,
    private val images: ImageRepository,
) : ViewModel() {
    private val pictureId: String = checkNotNull(savedState["pictureId"])
    private val state = MutableStateFlow<UiState<Bitmap>>(UiState.Loading)
    val uiState: StateFlow<UiState<Bitmap>> = state.asStateFlow()

    private var job: Job? = null
    private var boardWidth = 0
    private var boardHeight = 0

    fun load(maxWidth: Int, maxHeight: Int) {
        boardWidth = maxWidth
        boardHeight = maxHeight
        if (state.value is UiState.Success || job?.isActive == true) return
        state.value = UiState.Loading
        job = viewModelScope.launch {
            state.value = try {
                val picture = catalog.catalog.first().picture(pictureId)
                val bitmap = picture?.let { images.load(it.imageUrl, boardWidth, boardHeight) }
                if (bitmap == null) UiState.Error else UiState.Success(bitmap)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                UiState.Error
            }
        }
    }

    fun retry() = load(boardWidth, boardHeight)
}

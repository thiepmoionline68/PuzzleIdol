package com.ls.entertainment.puzzleidol.ui.picture

import android.graphics.Bitmap
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ls.entertainment.puzzleidol.data.catalog.CatalogRepository
import com.ls.entertainment.puzzleidol.data.image.ImageRepository
import com.ls.entertainment.puzzleidol.data.image.wallpaperCrop
import com.ls.entertainment.puzzleidol.data.wallpaper.WallpaperTarget
import com.ls.entertainment.puzzleidol.data.wallpaper.Wallpapers
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PictureState(
    val allowed: Boolean,
    val image: Bitmap? = null,
    val failed: Boolean = false,
    val setting: Boolean = false,
    /** Outcome to tell the player once; null when there is nothing to say. */
    val done: Boolean? = null,
    /** It was set, but the player will not see it on the lock screen. */
    val covered: Boolean = false,
)

@HiltViewModel
class PictureViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val catalog: CatalogRepository,
    private val images: ImageRepository,
    private val wallpapers: Wallpapers,
) : ViewModel() {
    private val pictureId: String = checkNotNull(savedState["pictureId"])

    private val state = MutableStateFlow(PictureState(wallpapers.allowed))
    val uiState: StateFlow<PictureState> = state.asStateFlow()

    /** Which part of the picture to keep; the view writes it while dragging. */
    var position = 0.5f

    init {
        load()
    }

    fun load() {
        state.update { it.copy(failed = false) }
        viewModelScope.launch {
            val picture = catalog.catalog.first().picture(pictureId)
            val image = picture?.let { images.load(it.imageUrl, MAX_WIDTH, MAX_HEIGHT) }
            state.update { it.copy(image = image, failed = image == null) }
        }
    }

    fun set(target: WallpaperTarget, screenWidth: Int, screenHeight: Int) {
        val image = state.value.image ?: return
        if (state.value.setting) return
        state.update { it.copy(setting = true) }
        viewModelScope.launch {
            val crop = wallpaperCrop(image.width, image.height, screenWidth, screenHeight, position)
            val done = wallpapers.set(image, crop, screenWidth, screenHeight, target)
            val covered = done && target != WallpaperTarget.HOME && wallpapers.lockScreenCovered
            state.update { it.copy(setting = false, done = done, covered = covered) }
        }
    }

    fun doneShown() = state.update { it.copy(done = null) }

    private companion object {
        const val MAX_WIDTH = 1440
        const val MAX_HEIGHT = 1920
    }
}

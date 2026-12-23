package com.ls.entertainment.puzzleidol.ui.tutorial

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ls.entertainment.puzzleidol.data.image.ImageRepository
import com.ls.entertainment.puzzleidol.data.player.PlayerRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Bundled, so the first launch works offline. */
private const val DEMO_PICTURE = "file:///android_asset/images/aodai_01.webp"

@HiltViewModel
class TutorialViewModel @Inject constructor(
    private val player: PlayerRepository,
    images: ImageRepository,
) : ViewModel() {
    val picture: StateFlow<Bitmap?> = flow { emit(images.load(DEMO_PICTURE, 900, 1200)) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun finish() {
        // The screen closes right away; the write must still land.
        viewModelScope.launch(NonCancellable) { player.setTutorialSeen() }
    }
}

package com.ls.entertainment.puzzleidol.ui.tutorial

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ls.entertainment.puzzleidol.data.player.PlayerRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch

@HiltViewModel
class TutorialViewModel @Inject constructor(private val player: PlayerRepository) : ViewModel() {
    fun finish() {
        // The screen closes right away; the write must still land.
        viewModelScope.launch(NonCancellable) { player.setTutorialSeen() }
    }
}

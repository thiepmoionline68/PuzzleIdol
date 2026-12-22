package com.ls.entertainment.puzzleidol

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ls.entertainment.puzzleidol.data.player.PlayerRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class MainViewModel @Inject constructor(player: PlayerRepository) : ViewModel() {
    /** Null until the database has been read. Read once: it only picks the first screen. */
    val tutorialSeen: StateFlow<Boolean?> = flow<Boolean?> { emit(player.player.first().tutorialSeen) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)
}

package com.ls.entertainment.puzzleidol.ui.common

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data object Error : UiState<Nothing>
}

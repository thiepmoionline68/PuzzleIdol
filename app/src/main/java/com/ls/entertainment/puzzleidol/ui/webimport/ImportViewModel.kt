package com.ls.entertainment.puzzleidol.ui.webimport

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ls.entertainment.puzzleidol.data.custom.CustomCollectionRepository
import com.ls.entertainment.puzzleidol.data.custom.ImageImporter
import com.ls.entertainment.puzzleidol.data.custom.MAX_PICTURES
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface ImportOutcome {
    data class Done(val collectionId: String, val added: Int, val skipped: Int) : ImportOutcome
    /** No address was a usable picture. */
    data object Nothing : ImportOutcome
    /** Saving failed, most likely because the storage is full. */
    data object Failed : ImportOutcome
}

data class PickState(
    /** Found on the page and not in the collection yet. */
    val urls: List<String> = emptyList(),
    val selected: Set<String> = emptySet(),
    /** How many more pictures the collection takes. */
    val room: Int = 0,
    /** Addresses downloaded so far; null while not importing. */
    val progress: Int? = null,
    val outcome: ImportOutcome? = null,
)

@HiltViewModel
class ImportViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val own: CustomCollectionRepository,
    private val importer: ImageImporter,
) : ViewModel() {
    private val name: String = checkNotNull(savedState["name"])
    private val pageUrl: String = checkNotNull(savedState["pageUrl"])
    private val found: Array<String> = checkNotNull(savedState["urls"])

    private val state = MutableStateFlow(PickState())
    val uiState: StateFlow<PickState> = state.asStateFlow()
    private var job: Job? = null

    init {
        viewModelScope.launch {
            val existing = own.sourceUrls(name)
            val urls = found.filterNot { it in existing }
            val room = (MAX_PICTURES - existing.size).coerceAtLeast(0)
            state.value = PickState(urls, urls.take(room).toSet(), room)
        }
    }

    /** False when the collection is full. */
    fun toggle(url: String): Boolean {
        val current = state.value
        if (current.progress != null) return true // frozen while downloading
        val next = when {
            url in current.selected -> current.selected - url
            current.selected.size < current.room -> current.selected + url
            else -> return false
        }
        state.value = current.copy(selected = next)
        return true
    }

    fun import() {
        val current = state.value
        if (job?.isActive == true || current.selected.isEmpty()) return
        state.value = current.copy(progress = 0)
        job = viewModelScope.launch {
            val outcome = try {
                val urls = current.urls.filter { it in current.selected }
                val result = importer.import(urls, pageUrl, current.room) { done ->
                    state.update { it.copy(progress = done) }
                }
                if (result.pictures.isEmpty()) {
                    ImportOutcome.Nothing
                } else {
                    // The files are there; a cancel now must not leave them without rows.
                    val id = withContext(NonCancellable) { own.add(name, result.pictures) }
                    ImportOutcome.Done(id, result.pictures.size, result.skipped)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                ImportOutcome.Failed
            }
            state.update { it.copy(progress = null, outcome = outcome) }
        }
    }

    fun cancel() {
        job?.cancel()
        state.update { it.copy(progress = null) }
    }

    fun outcomeShown() = state.update { it.copy(outcome = null) }
}

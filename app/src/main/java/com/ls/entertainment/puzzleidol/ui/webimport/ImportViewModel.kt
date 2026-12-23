package com.ls.entertainment.puzzleidol.ui.webimport

import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.sync.Semaphore
import com.ls.entertainment.puzzleidol.data.custom.MIN_SIDE
import com.ls.entertainment.puzzleidol.data.custom.ImageSize
import com.ls.entertainment.puzzleidol.data.custom.ImageProbe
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

/** The short side, so portrait and landscape count alike. */
enum class SizeFilter(val minSide: Int) { FIT(MIN_SIDE), LARGE(1000), HUGE(1440), ALL(0) }

data class PickState(
    /** Found on the page and not in the collection yet. */
    val urls: List<String> = emptyList(),
    val selected: Set<String> = emptySet(),
    /** How many more pictures the collection takes. */
    val room: Int = 0,
    /** Addresses downloaded so far; null while not importing. */
    val progress: Int? = null,
    val outcome: ImportOutcome? = null,
    /** Measured addresses; the value is null when the size could not be read. */
    val sizes: Map<String, ImageSize?> = emptyMap(),
    val filter: SizeFilter = SizeFilter.FIT,
) {
    val measuring: Boolean get() = sizes.size < urls.size

    /** Nothing is hidden until all are measured, so pictures do not move under a finger. */
    fun shows(url: String): Boolean = filter == SizeFilter.ALL || measuring ||
        (sizes[url]?.shortSide ?: 0) >= filter.minSide

    /** Too small to be imported is visible under ALL but cannot be chosen. */
    fun selectable(url: String): Boolean = shows(url) && sizes[url]?.let { it.shortSide >= MIN_SIDE } != false

    val visible: List<String> get() = urls.filter(::shows)
}

@HiltViewModel
class ImportViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val own: CustomCollectionRepository,
    private val importer: ImageImporter,
    private val probe: ImageProbe,
) : ViewModel() {
    private val name: String = checkNotNull(savedState["name"])
    private val pageUrl: String = checkNotNull(savedState["pageUrl"])
    private val found: Array<String> = checkNotNull(savedState["urls"])

    private val state = MutableStateFlow(PickState())
    val uiState: StateFlow<PickState> = state.asStateFlow()
    private var job: Job? = null

    /** What the player chose or refused by hand; kept across filter changes. */
    private val picked = mutableSetOf<String>()
    private val refused = mutableSetOf<String>()

    init {
        viewModelScope.launch {
            val existing = own.sourceUrls(name)
            val urls = found.filterNot { it in existing }
            val room = (MAX_PICTURES - existing.size).coerceAtLeast(0)
            state.value = PickState(urls, urls.take(room).toSet(), room)
            measure(urls)
        }
    }

    private fun measure(urls: List<String>) = viewModelScope.launch {
        val atOnce = Semaphore(4)
        urls.forEach { url ->
            launch {
                val size = atOnce.withPermit {
                    try {
                        probe.size(url, pageUrl)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        null
                    }
                }
                state.update { measured(it, url, size) }
            }
        }
    }

    // The app never picks an unmeasured address by itself: most turn out not to be pictures.
    private fun choosable(state: PickState, url: String) =
        state.selectable(url) && (state.measuring || state.sizes[url] != null || url in picked)

    // Once all are known, chosen pictures that are hidden or too small make room for others.
    private fun measured(current: PickState, url: String, size: ImageSize?): PickState {
        val next = current.copy(sizes = current.sizes + (url to size))
        if (next.measuring) return next
        val kept = next.selected.filter { choosable(next, it) }
        val others = next.urls.filter { it !in kept && it !in refused && choosable(next, it) }
        return next.copy(selected = (kept + others.take(next.selected.size - kept.size)).toSet())
    }

    fun setFilter(filter: SizeFilter) {
        state.update { current ->
            if (current.progress != null || current.filter == filter) return@update current
            val next = current.copy(filter = filter)
            val candidates = next.urls.filter { it !in refused && choosable(next, it) }
            val chosen = candidates.sortedByDescending { it in picked }.take(next.room).toSet()
            next.copy(selected = chosen)
        }
    }

    /** False when the collection is full. */
    fun toggle(url: String): Boolean {
        val current = state.value
        if (current.progress != null) return true // frozen while downloading
        val next = when {
            url in current.selected -> {
                refused += url
                picked -= url
                current.selected - url
            }
            !current.selectable(url) -> return true
            current.selected.size < current.room -> {
                picked += url
                refused -= url
                current.selected + url
            }
            else -> return false
        }
        state.value = current.copy(selected = next)
        return true
    }

    fun import() {
        val current = state.value
        if (job?.isActive == true || current.measuring || current.selected.isEmpty()) return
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

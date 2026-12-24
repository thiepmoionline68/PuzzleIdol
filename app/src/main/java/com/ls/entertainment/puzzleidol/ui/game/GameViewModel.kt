package com.ls.entertainment.puzzleidol.ui.game

import android.graphics.Bitmap
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ls.entertainment.puzzleidol.data.catalog.CatalogRepository
import com.ls.entertainment.puzzleidol.data.image.ImageRepository
import com.ls.entertainment.puzzleidol.data.model.Catalog
import com.ls.entertainment.puzzleidol.data.model.Difficulty
import com.ls.entertainment.puzzleidol.data.model.HINT_PRICE
import com.ls.entertainment.puzzleidol.data.model.SavedGame
import com.ls.entertainment.puzzleidol.data.model.epochDay
import com.ls.entertainment.puzzleidol.data.player.PlayerRepository
import com.ls.entertainment.puzzleidol.game.PuzzleBoard
import com.ls.entertainment.puzzleidol.ui.common.UiState
import com.ls.entertainment.puzzleidol.ui.home.dailyPicture
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class GameState(
    val image: Bitmap,
    val board: PuzzleBoard,
    val moves: Int,
    val canHint: Boolean,
    /** Coins still needed for a hint. */
    val missingCoins: Int,
    /** Rewarded ads already paid today. */
    val adRewards: Int,
    /** Set once the puzzle is solved and the reward is stored. */
    val earned: Int?,
)

private data class Session(
    val image: Bitmap,
    val board: PuzzleBoard,
    val moves: Int,
    val catalog: Catalog,
    val buyingHint: Boolean = false,
    val earned: Int? = null,
)

@HiltViewModel
class GameViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val catalog: CatalogRepository,
    private val images: ImageRepository,
    private val player: PlayerRepository,
) : ViewModel() {
    private val pictureId: String = checkNotNull(savedState["pictureId"])
    private val difficulty: Difficulty = checkNotNull(savedState["difficulty"])
    private val session = MutableStateFlow<UiState<Session>>(UiState.Loading)

    val uiState: StateFlow<UiState<GameState>> =
        combine(session, player.player) { current, state ->
            when (current) {
                UiState.Loading -> UiState.Loading
                UiState.Error -> UiState.Error
                is UiState.Success -> with(current.data) {
                    UiState.Success(
                        GameState(
                            image, board, moves,
                            canHint = !board.isSolved && !buyingHint && state.coins >= HINT_PRICE,
                            missingCoins = (HINT_PRICE - state.coins).coerceAtLeast(0),
                            adRewards = state.adRewardsOn(epochDay()),
                            earned = earned,
                        )
                    )
                }
            }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, UiState.Loading)

    /** Keeps writes in the order the moves were made. */
    private val writes = Mutex()
    private var job: Job? = null
    private var boardWidth = 0
    private var boardHeight = 0

    fun load(maxWidth: Int, maxHeight: Int) {
        if (maxWidth <= 0 || maxHeight <= 0) return
        boardWidth = maxWidth
        boardHeight = maxHeight
        if (session.value is UiState.Success || job?.isActive == true) return
        session.value = UiState.Loading
        job = viewModelScope.launch {
            session.value = try {
                start()?.let { UiState.Success(it) } ?: UiState.Error
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                UiState.Error
            }
            // Only a crash between paying for the last hint and the reward leaves a solved save.
            val loaded = (session.value as? UiState.Success)?.data
            if (loaded?.board?.isSolved == true) write { finish(loaded) }
        }
    }

    private suspend fun start(): Session? {
        val current = catalog.catalog.first()
        val picture = current.picture(pictureId) ?: return null
        val image = images.load(picture.imageUrl, boardWidth, boardHeight) ?: return null
        val saved = player.savedGame(pictureId, difficulty)
        val restored = saved?.let { PuzzleBoard.restore(difficulty.columns, difficulty.rows, it.tiles) }
        return Session(
            image = image,
            board = restored ?: PuzzleBoard.shuffled(difficulty.columns, difficulty.rows),
            moves = if (restored != null) saved.moves else 0,
            catalog = current,
        )
    }

    fun retry() = load(boardWidth, boardHeight)

    private fun playing(): Session? =
        (session.value as? UiState.Success)?.data?.takeUnless { it.board.isSolved || it.buyingHint }

    fun move(from: Int, to: Int) {
        val current = playing() ?: return
        val next = current.board.move(from, to) ?: return
        val updated = current.copy(board = next, moves = current.moves + 1)
        session.value = UiState.Success(updated)
        write {
            if (next.isSolved) finish(updated)
            else player.saveGame(pictureId, difficulty, SavedGame(next.save(), updated.moves))
        }
    }

    /** The ad was watched to the end. */
    fun adWatched(perDay: Int) = write { player.claimAdReward(epochDay(), perDay) }

    fun hint() {
        val current = playing() ?: return
        val next = current.board.hint() ?: return
        session.value = UiState.Success(current.copy(buyingHint = true))
        write {
            val paid = player.buyHint(pictureId, difficulty, SavedGame(next.save(), current.moves))
            val updated = current.copy(board = if (paid) next else current.board)
            session.value = UiState.Success(updated)
            if (paid && next.isSolved) finish(updated)
        }
    }

    private suspend fun finish(solved: Session) {
        val today = epochDay()
        val daily = dailyPicture(solved.catalog, today)?.id == pictureId
        val earned = player.recordWin(pictureId, difficulty, daily, today)
        session.update { UiState.Success(solved.copy(earned = earned)) }
    }

    // Leaving the screen must not lose a move or a reward that is already on screen.
    private fun write(block: suspend () -> Unit) {
        viewModelScope.launch(NonCancellable) { writes.withLock { block() } }
    }
}

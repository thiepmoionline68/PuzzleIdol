package com.ls.entertainment.puzzleidol.ui.game

import android.content.Context
import android.graphics.Bitmap
import android.os.SystemClock
import android.view.MotionEvent
import android.widget.FrameLayout
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.ls.entertainment.puzzleidol.game.PuzzleBoard
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/** A 300x400 view with a 3x4 board, so every cell is 100x100. */
@RunWith(AndroidJUnit4::class)
class PuzzleBoardViewTest {
    private val moves = mutableListOf<Pair<Int, Int>>()

    private fun onBoard(vararg tiles: Int, block: PuzzleBoardView.() -> Unit) =
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            val context = ApplicationProvider.getApplicationContext<Context>()
            val view = PuzzleBoardView(context)
            FrameLayout(context).addView(view)
            view.layout(0, 0, 300, 400)
            view.onMove = { from, to -> moves += from to to }
            view.show(
                Bitmap.createBitmap(300, 400, Bitmap.Config.ARGB_8888),
                PuzzleBoard(3, 4, tiles.toList()),
            )
            view.block()
        }

    private fun PuzzleBoardView.touch(action: Int, vararg points: Pair<Float, Float>) {
        val now = SystemClock.uptimeMillis()
        val properties = Array(points.size) { i ->
            MotionEvent.PointerProperties().apply { id = i; toolType = MotionEvent.TOOL_TYPE_FINGER }
        }
        val coordinates = Array(points.size) { i ->
            MotionEvent.PointerCoords().apply { x = points[i].first; y = points[i].second; pressure = 1f; size = 1f }
        }
        val event = MotionEvent.obtain(
            now, now, action, points.size, properties, coordinates, 0, 0, 1f, 1f, 0, 0, 0, 0,
        )
        dispatchTouchEvent(event)
        event.recycle()
    }

    private fun PuzzleBoardView.tap(x: Float, y: Float) {
        touch(MotionEvent.ACTION_DOWN, x to y)
        touch(MotionEvent.ACTION_UP, x to y)
    }

    private val reversed = intArrayOf(11, 10, 9, 8, 7, 6, 5, 4, 3, 2, 1, 0)

    @Test
    fun drag_movesThePieceToTheCellUnderIt() {
        onBoard(*reversed) {
            touch(MotionEvent.ACTION_DOWN, 50f to 50f)
            touch(MotionEvent.ACTION_MOVE, 240f to 60f)
            touch(MotionEvent.ACTION_UP, 240f to 60f)
        }
        assertEquals(listOf(0 to 2), moves)
    }

    @Test
    fun liftingTheFirstFinger_cancelsTheDrag_insteadOfJumpingToTheSecond() {
        onBoard(*reversed) {
            touch(MotionEvent.ACTION_DOWN, 50f to 50f)
            touch(MotionEvent.ACTION_MOVE, 90f to 50f)
            touch(MotionEvent.ACTION_POINTER_DOWN or (1 shl MotionEvent.ACTION_POINTER_INDEX_SHIFT), 90f to 50f, 250f to 350f)
            touch(MotionEvent.ACTION_POINTER_UP, 90f to 50f, 250f to 350f)
            touch(MotionEvent.ACTION_MOVE, 250f to 350f)
            touch(MotionEvent.ACTION_UP, 250f to 350f)
        }
        assertEquals(emptyList<Pair<Int, Int>>(), moves)
    }

    @Test
    fun tappingTwoPiecesOfOneCluster_onlyChangesTheSelection() {
        // pieces 0 and 1 are joined in the top left corner
        onBoard(0, 1, 9, 8, 7, 6, 5, 4, 3, 2, 11, 10) {
            tap(50f, 50f)
            tap(150f, 50f)
            tap(250f, 350f)
        }
        assertEquals(listOf(1 to 11), moves)
    }

    @Test
    fun whenSettled_waitsForTheSlide() {
        var settled = false
        lateinit var view: PuzzleBoardView
        onBoard(1, 0, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11) {
            view = this
            val image = Bitmap.createBitmap(300, 400, Bitmap.Config.ARGB_8888)
            show(image, PuzzleBoard(3, 4, (0..11).toList()))
            whenSettled { settled = true }
        }
        val deadline = SystemClock.uptimeMillis() + 5_000
        while (!settled && SystemClock.uptimeMillis() < deadline) SystemClock.sleep(20)
        assertEquals(true, settled)
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            settled = false
            view.whenSettled { settled = true }
        }
        assertEquals("nothing is moving any more, so it runs at once", true, settled)
    }
}

package com.ls.entertainment.puzzleidol.ui.game

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import androidx.core.view.ViewCompat
import com.ls.entertainment.puzzleidol.game.PuzzleBoard
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Draws the pieces and turns gestures into moves: drag a piece (its cluster follows), or tap
 * one piece and then another. The rules live in [PuzzleBoard].
 */
class PuzzleBoardView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) :
    View(context, attrs) {

    var onMove: (from: Int, to: Int) -> Unit = { _, _ -> }

    private var image: Bitmap? = null
    private var board: PuzzleBoard? = null

    private val paint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val selection = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = Color.WHITE
        strokeWidth = 4 * resources.displayMetrics.density
    }
    private val gap = 1.5f * resources.displayMetrics.density
    private val slop = ViewConfiguration.get(context).scaledTouchSlop
    private val source = Rect()
    private val target = RectF()

    private var grabbed: Int? = null
    private var selected: Int? = null
    private var dragged = emptySet<Int>()
    private var downX = 0f
    private var downY = 0f
    private var dragX = 0f
    private var dragY = 0f
    private var dragging = false

    fun show(image: Bitmap?, board: PuzzleBoard?) {
        if (board?.tiles != this.board?.tiles) reset()
        this.image = image
        this.board = board
        invalidate()
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        // Dragging a piece from the outer columns must not trigger the system back gesture.
        ViewCompat.setSystemGestureExclusionRects(this, listOf(Rect(0, 0, width, height)))
    }

    override fun onDraw(canvas: Canvas) {
        val board = board ?: return
        val image = image ?: return
        for (position in board.tiles.indices) {
            if (position !in dragged) drawPiece(canvas, board, image, position, 0f, 0f)
        }
        // The dragged cluster goes on top.
        for (position in dragged) drawPiece(canvas, board, image, position, dragX, dragY)
        selected?.let { position ->
            val width = width.toFloat() / board.columns
            val height = height.toFloat() / board.rows
            val left = position % board.columns * width
            val top = position / board.columns * height
            canvas.drawRect(left + gap, top + gap, left + width - gap, top + height - gap, selection)
        }
    }

    private fun drawPiece(canvas: Canvas, board: PuzzleBoard, image: Bitmap, position: Int, dx: Float, dy: Float) {
        val piece = board.tiles[position]
        val cellWidth = width.toFloat() / board.columns
        val cellHeight = height.toFloat() / board.rows
        val column = position % board.columns
        val row = position / board.columns

        // A gap on every side that is not joined, so clusters read as one shape.
        val left = if (column > 0 && board.joined(position, position - 1)) 0f else gap
        val right = if (column < board.columns - 1 && board.joined(position, position + 1)) 0f else gap
        val top = if (board.joined(position, position - board.columns)) 0f else gap
        val bottom = if (board.joined(position, position + board.columns)) 0f else gap

        val pieceWidth = image.width.toFloat() / board.columns
        val pieceHeight = image.height.toFloat() / board.rows
        val sourceX = piece % board.columns * pieceWidth
        val sourceY = piece / board.columns * pieceHeight
        source.set(
            (sourceX + left / cellWidth * pieceWidth).roundToInt(),
            (sourceY + top / cellHeight * pieceHeight).roundToInt(),
            (sourceX + pieceWidth - right / cellWidth * pieceWidth).roundToInt(),
            (sourceY + pieceHeight - bottom / cellHeight * pieceHeight).roundToInt(),
        )
        target.set(
            column * cellWidth + left + dx,
            row * cellHeight + top + dy,
            (column + 1) * cellWidth - right + dx,
            (row + 1) * cellHeight - bottom + dy,
        )
        canvas.drawBitmap(image, source, target, paint)
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        val board = board ?: return false
        if (!isEnabled) return false
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                grabbed = positionAt(board, event.x, event.y) ?: return false
                downX = event.x
                downY = event.y
                parent.requestDisallowInterceptTouchEvent(true)
            }
            MotionEvent.ACTION_MOVE -> {
                val from = grabbed ?: return false
                dragX = event.x - downX
                dragY = event.y - downY
                if (!dragging && (abs(dragX) > slop || abs(dragY) > slop)) {
                    dragging = true
                    selected = null
                    dragged = board.group(from)
                }
                if (dragging) invalidate()
            }
            MotionEvent.ACTION_UP -> {
                val from = grabbed ?: return false
                if (dragging) {
                    val to = board.offset(
                        from,
                        (dragX / (width.toFloat() / board.columns)).roundToInt(),
                        (dragY / (height.toFloat() / board.rows)).roundToInt(),
                    )
                    reset()
                    if (to != null && to != from) onMove(from, to)
                } else {
                    tap(from)
                }
                invalidate()
            }
            // Coordinates follow the first finger; once it lifts they would jump to another one.
            MotionEvent.ACTION_POINTER_UP -> if (event.actionIndex == 0) {
                reset()
                invalidate()
            }
            MotionEvent.ACTION_CANCEL -> {
                reset()
                invalidate()
            }
        }
        return true
    }

    private fun tap(position: Int) {
        val first = selected
        reset()
        when {
            first == position -> Unit
            first == null || board?.group(first)?.contains(position) == true -> selected = position
            else -> onMove(first, position)
        }
        performClick()
    }

    private fun reset() {
        grabbed = null
        selected = null
        dragged = emptySet()
        dragging = false
        dragX = 0f
        dragY = 0f
    }

    private fun positionAt(board: PuzzleBoard, x: Float, y: Float): Int? {
        if (x < 0 || y < 0 || x >= width || y >= height) return null
        val column = (x / width * board.columns).toInt()
        val row = (y / height * board.rows).toInt()
        return row * board.columns + column
    }
}

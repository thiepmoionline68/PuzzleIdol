package com.ls.entertainment.puzzleidol.ui.game

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PointF
import android.graphics.Rect
import android.graphics.RectF
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.animation.DecelerateInterpolator
import androidx.core.animation.doOnEnd
import androidx.core.graphics.withScale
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

    /** How long pieces take to reach their new cells. */
    var slideMillis = 220L

    /** Where each position is drawn, relative to its cell, at the start of the slide. */
    private var slideFrom = emptyMap<Int, PointF>()
    private var slideLeft = 0f
    private val slide = ValueAnimator.ofFloat(1f, 0f).apply {
        interpolator = DecelerateInterpolator()
        addUpdateListener {
            slideLeft = it.animatedValue as Float
            invalidate()
        }
        doOnEnd {
            slideFrom = emptyMap()
            if (joined.isEmpty()) settle() else pop.start()
        }
    }

    /** Clusters that just grew; they pop once the pieces have arrived. */
    private var joined = emptyList<Set<Int>>()
    private var popScale = 1f
    private val pop = ValueAnimator.ofFloat(1f, 1.06f, 1f).apply {
        duration = 200
        addUpdateListener {
            popScale = it.animatedValue as Float
            invalidate()
        }
        doOnEnd {
            joined = emptyList()
            settle()
        }
    }
    private var onSettled: (() -> Unit)? = null

    fun show(image: Bitmap?, board: PuzzleBoard?) {
        val previous = this.board
        this.image = image
        this.board = board
        if (board?.tiles != previous?.tiles) {
            val from = if (board != null && previous != null && previous.tiles.size == board.tiles.size) {
                board.tiles.indices.associateWith { position ->
                    val before = previous.tiles.indexOf(board.tiles[position])
                    val offset = offsetOf(before)
                    PointF(
                        (before % board.columns - position % board.columns) * cellWidth(board) + offset.x,
                        (before / board.columns - position / board.columns) * cellHeight(board) + offset.y,
                    )
                }
            } else {
                emptyMap()
            }
            reset()
            slideFrom(from, if (from.isEmpty()) emptyList() else board!!.newlyJoined(previous!!))
        }
        invalidate()
    }

    /** Runs [action] when no piece is moving: now, or after the current animation. */
    fun whenSettled(action: () -> Unit) {
        if (slide.isRunning || pop.isRunning) onSettled = action else action()
    }

    private fun settle() {
        onSettled?.also { onSettled = null }?.invoke()
    }

    private fun slideFrom(offsets: Map<Int, PointF>, joinedAfter: List<Set<Int>>) {
        joined = emptyList()
        slide.cancel()
        pop.cancel()
        joined = joinedAfter
        slideFrom = offsets.filterValues { it.x != 0f || it.y != 0f }
        slideLeft = 1f
        slide.duration = slideMillis
        if (slideFrom.isNotEmpty()) slide.start()
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        onSettled = null
        joined = emptyList()
        slide.cancel()
        pop.cancel()
    }

    private fun cellWidth(board: PuzzleBoard) = width.toFloat() / board.columns
    private fun cellHeight(board: PuzzleBoard) = height.toFloat() / board.rows

    private fun offsetOf(position: Int): PointF {
        val offset = PointF()
        slideFrom[position]?.let { offset.set(it.x * slideLeft, it.y * slideLeft) }
        if (position in dragged) offset.offset(dragX, dragY)
        return offset
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        // Dragging a piece from the outer columns must not trigger the system back gesture.
        ViewCompat.setSystemGestureExclusionRects(this, listOf(Rect(0, 0, width, height)))
    }

    override fun onDraw(canvas: Canvas) {
        val board = board ?: return
        val image = image ?: return
        val popping = if (pop.isRunning) joined else emptyList()
        // Pieces that move are drawn over the ones that stay.
        val (moving, still) = board.tiles.indices.partition { it in dragged || it in slideFrom }
        for (position in still) {
            if (popping.none { position in it }) drawPiece(canvas, board, image, position, 0f, 0f)
        }
        for (position in moving) {
            val offset = offsetOf(position)
            drawPiece(canvas, board, image, position, offset.x, offset.y)
        }
        for (cluster in popping) {
            canvas.withScale(
                popScale, popScale,
                cluster.map { it % board.columns + 0.5f }.average().toFloat() * cellWidth(board),
                cluster.map { it / board.columns + 0.5f }.average().toFloat() * cellHeight(board),
            ) {
                for (position in cluster) drawPiece(canvas, board, image, position, 0f, 0f)
            }
        }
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
                if (slide.isRunning) slide.end()
                if (pop.isRunning) pop.end()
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
                    // Glide home from here; an accepted move redirects the glide to the new cells.
                    val released = dragged.associateWith(::offsetOf)
                    reset()
                    slideFrom(released, emptyList())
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

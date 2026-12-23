package com.ls.entertainment.puzzleidol.ui.picture

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Outline
import android.graphics.Paint
import android.graphics.Rect
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import android.view.ViewOutlineProvider
import androidx.core.view.ViewCompat
import com.ls.entertainment.puzzleidol.R
import com.ls.entertainment.puzzleidol.data.image.wallpaperCrop

/** Shows exactly what the wallpaper will be; give it the screen's aspect ratio. Drag to move. */
class CropView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) :
    View(context, attrs) {

    var onMoved: (Float) -> Unit = {}
    private var image: Bitmap? = null
    private var position = 0.5f
    private val paint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val source = Rect()
    private val target = Rect()
    private var lastX = 0f
    private var lastY = 0f

    init {
        val radius = 20 * resources.displayMetrics.density
        outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(view: View, outline: Outline) =
                outline.setRoundRect(0, 0, view.width, view.height, radius)
        }
        clipToOutline = true
        // Dragging is not possible with TalkBack, so offer the same as actions.
        ViewCompat.addAccessibilityAction(this, context.getString(R.string.crop_back)) { _, _ ->
            moveTo(position - STEP)
            true
        }
        ViewCompat.addAccessibilityAction(this, context.getString(R.string.crop_forward)) { _, _ ->
            moveTo(position + STEP)
            true
        }
    }

    fun show(image: Bitmap?, position: Float) {
        this.image = image
        this.position = position
        invalidate()
    }

    private fun moveTo(value: Float) {
        position = value.coerceIn(0f, 1f)
        onMoved(position)
        invalidate()
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        // A sideways drag from the edge must not trigger the back gesture.
        ViewCompat.setSystemGestureExclusionRects(this, listOf(Rect(0, 0, width, height)))
    }

    override fun onDraw(canvas: Canvas) {
        val image = image ?: return
        val crop = wallpaperCrop(image.width, image.height, width, height, position)
        source.set(crop.x, crop.y, crop.x + crop.width, crop.y + crop.height)
        target.set(0, 0, width, height)
        canvas.drawBitmap(image, source, target, paint)
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        val image = image ?: return false
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> parent.requestDisallowInterceptTouchEvent(true)
            MotionEvent.ACTION_MOVE -> {
                val crop = wallpaperCrop(image.width, image.height, width, height, position)
                val spareX = image.width - crop.width
                val spareY = image.height - crop.height
                // The picture follows the finger.
                if (spareX > 0) {
                    moveTo(position - (event.x - lastX) * crop.width / width / spareX)
                } else if (spareY > 0) {
                    moveTo(position - (event.y - lastY) * crop.height / height / spareY)
                }
            }
        }
        lastX = event.x
        lastY = event.y
        return true
    }

    private companion object {
        const val STEP = 0.2f
    }
}

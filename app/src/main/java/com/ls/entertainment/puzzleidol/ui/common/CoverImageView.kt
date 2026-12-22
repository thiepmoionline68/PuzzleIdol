package com.ls.entertainment.puzzleidol.ui.common

import android.content.Context
import android.graphics.drawable.Drawable
import android.util.AttributeSet
import com.google.android.material.imageview.ShapeableImageView

/** Fills its bounds like centerCrop but keeps the upper part, where faces are in a portrait. */
class CoverImageView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) :
    ShapeableImageView(context, attrs) {

    init {
        scaleType = ScaleType.MATRIX
    }

    override fun setImageDrawable(drawable: Drawable?) {
        super.setImageDrawable(drawable)
        crop()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        crop()
    }

    private fun crop() {
        val drawable = drawable ?: return
        if (width == 0 || height == 0) return
        if (drawable.intrinsicWidth <= 0 || drawable.intrinsicHeight <= 0) {
            // A plain colour has no size of its own.
            drawable.setBounds(0, 0, width, height)
            imageMatrix = null
            return
        }
        val scale = maxOf(
            width.toFloat() / drawable.intrinsicWidth,
            height.toFloat() / drawable.intrinsicHeight,
        )
        val extraX = drawable.intrinsicWidth * scale - width
        val extraY = drawable.intrinsicHeight * scale - height
        imageMatrix = android.graphics.Matrix().apply {
            setScale(scale, scale)
            postTranslate(-extraX / 2, -extraY * TOP_BIAS)
        }
    }

    private companion object {
        const val TOP_BIAS = 0.15f
    }
}

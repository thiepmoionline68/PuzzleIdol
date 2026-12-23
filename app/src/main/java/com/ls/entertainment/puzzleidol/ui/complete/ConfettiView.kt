package com.ls.entertainment.puzzleidol.ui.complete

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import android.view.animation.LinearInterpolator
import kotlin.random.Random

/** Paper falling once from the top. Draws nothing before [burst] and after it ends. */
class ConfettiView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) :
    View(context, attrs) {

    private class Paper(val x: Float, val start: Float, val speed: Float, val size: Float, val spin: Float, val color: Int)

    private val papers = List(60) {
        Paper(
            x = Random.nextFloat(),
            start = Random.nextFloat() * 0.6f,
            speed = 1.2f + Random.nextFloat(),
            size = (7 + Random.nextInt(7)) * resources.displayMetrics.density,
            spin = Random.nextFloat() * 1080 - 540,
            color = COLORS.random(),
        )
    }
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val fall = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 2600
        interpolator = LinearInterpolator()
        addUpdateListener { invalidate() }
    }

    fun burst() = fall.start()

    override fun onDraw(canvas: Canvas) {
        if (!fall.isRunning) return
        val time = fall.animatedValue as Float
        for (paper in papers) {
            // Every paper leaves the bottom edge before the animation ends.
            val y = (time * (1.6f + paper.speed) - paper.start - 0.1f) * height
            canvas.save()
            canvas.translate(paper.x * width, y)
            canvas.rotate(paper.spin * time)
            paint.color = paper.color
            canvas.drawRect(-paper.size / 2, -paper.size / 3, paper.size / 2, paper.size / 3, paint)
            canvas.restore()
        }
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        fall.cancel()
    }

    private companion object {
        val COLORS = listOf("#FFD43B", "#7CE04A", "#5CC8FF", "#FF6B9D", "#FFFFFF", "#FF8A3D").map(Color::parseColor)
    }
}

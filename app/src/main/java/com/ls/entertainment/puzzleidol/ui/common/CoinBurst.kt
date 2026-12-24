package com.ls.entertainment.puzzleidol.ui.common

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Color
import android.graphics.PointF
import android.provider.Settings
import android.view.View
import android.view.View.MeasureSpec
import android.view.ViewGroup
import android.view.animation.AccelerateDecelerateInterpolator
import android.view.animation.LinearInterpolator
import android.widget.ImageView
import android.widget.TextView
import androidx.core.animation.doOnEnd
import androidx.core.content.res.ResourcesCompat
import com.ls.entertainment.puzzleidol.R
import kotlin.math.cos
import kotlin.math.sin

private const val COINS = 10
private const val FLIGHT_MILLIS = 900L
private const val STAGGER_MILLIS = 55L

/** Part of the flight spent bursting out of the middle before heading for the chip. */
private const val BURST = 0.28f

private fun Context.animationsOff() =
    Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f

/**
 * [amount] coins burst from the middle of [root] and fly to [chip], whose number counts up as
 * each lands, ending with a "+amount" badge. With animations off only the number changes.
 */
fun flyCoins(root: ViewGroup, chip: View, counter: CoinCounter, amount: Int) {
    chip.announceForAccessibility(root.resources.getQuantityString(R.plurals.ad_rewarded, amount, amount))
    if (root.context.animationsOff() || root.width == 0) {
        counter.thaw()
        return
    }
    val density = root.resources.displayMetrics.density
    val size = (30 * density).toInt()
    val rootAt = IntArray(2).also(root::getLocationInWindow)
    val chipAt = IntArray(2).also(chip::getLocationInWindow)
    // Over the coin icon, at the start of the chip: the right in right to left languages.
    val iconX = if (chip.layoutDirection == View.LAYOUT_DIRECTION_RTL) chip.width - size - 8 * density else 8 * density
    val end = PointF(chipAt[0] - rootAt[0] + iconX, chipAt[1] - rootAt[1] + (chip.height - size) / 2f)
    val start = PointF((root.width - size) / 2f, (root.height - size) / 2f)

    var landed = 0
    repeat(COINS) { index ->
        val coin = ImageView(root.context).apply {
            setImageResource(R.drawable.ic_coin)
            val exact = MeasureSpec.makeMeasureSpec(size, MeasureSpec.EXACTLY)
            measure(exact, exact)
            layout(0, 0, size, size)
            scaleX = 0f
            scaleY = 0f
        }
        root.overlay.add(coin)
        val angle = index * 2 * Math.PI / COINS
        val ring = PointF(
            start.x + (cos(angle) * 55 * density).toFloat(),
            start.y + (sin(angle) * 55 * density).toFloat(),
        )
        // The bend of the path: a curve reads as coins thrown, a straight line as sliding.
        val bend = PointF((ring.x + end.x) / 2 + 60 * density, (ring.y + end.y) / 2)
        ValueAnimator.ofFloat(0f, 1f).apply {
            duration = FLIGHT_MILLIS
            startDelay = index * STAGGER_MILLIS
            interpolator = AccelerateDecelerateInterpolator()
            addUpdateListener {
                val t = it.animatedValue as Float
                val scale: Float
                if (t < BURST) {
                    val part = t / BURST
                    coin.translationX = start.x + (ring.x - start.x) * part
                    coin.translationY = start.y + (ring.y - start.y) * part
                    scale = 1.25f * part
                } else {
                    val part = (t - BURST) / (1 - BURST)
                    val left = 1 - part
                    coin.translationX = left * left * ring.x + 2 * left * part * bend.x + part * part * end.x
                    coin.translationY = left * left * ring.y + 2 * left * part * bend.y + part * part * end.y
                    scale = 1.25f - 0.45f * part
                }
                coin.scaleX = scale
                coin.scaleY = scale
                coin.rotation = 360 * t
            }
            doOnEnd {
                root.overlay.remove(coin)
                landed++
                // The last coin makes up whatever the division left over.
                counter.add(if (landed == COINS) amount - amount / COINS * (COINS - 1) else amount / COINS)
                bump(chip)
                if (landed == COINS) {
                    counter.thaw()
                    chip.setBackgroundResource(R.drawable.bg_chip)
                    badge(root, chip, "+$amount")
                } else {
                    chip.setBackgroundResource(R.drawable.bg_chip_glow)
                }
            }
            start()
        }
    }
}

private fun bump(chip: View) {
    chip.animate().cancel()
    chip.scaleX = 1.2f
    chip.scaleY = 1.2f
    chip.animate().scaleX(1f).scaleY(1f).setDuration(220).setInterpolator(LinearInterpolator())
}

private fun badge(root: ViewGroup, chip: View, text: String) {
    val label = TextView(root.context).apply {
        this.text = text
        textSize = 30f
        typeface = ResourcesCompat.getFont(context, R.font.baloo2_extrabold)
        setTextColor(Color.parseColor("#FFE45C"))
        setShadowLayer(14f, 0f, 3f, Color.parseColor("#A86B00"))
        val free = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
        measure(free, free)
        layout(0, 0, measuredWidth, measuredHeight)
    }
    val rootAt = IntArray(2).also(root::getLocationInWindow)
    val chipAt = IntArray(2).also(chip::getLocationInWindow)
    val x = (chipAt[0] - rootAt[0] + (chip.width - label.width) / 2f)
        .coerceIn(0f, (root.width - label.width).toFloat())
    val y = (chipAt[1] - rootAt[1] + chip.height).toFloat()
    root.overlay.add(label)
    ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 1100
        addUpdateListener {
            val t = it.animatedValue as Float
            label.translationX = x
            label.translationY = y + (1 - t) * 30 - t * 30
            label.alpha = if (t < 0.25f) t * 4 else if (t > 0.7f) (1 - t) / 0.3f else 1f
            val pop = if (t < 0.25f) 0.6f + t * 2.2f else 1f
            label.scaleX = pop
            label.scaleY = pop
        }
        doOnEnd { root.overlay.remove(label) }
        start()
    }
}

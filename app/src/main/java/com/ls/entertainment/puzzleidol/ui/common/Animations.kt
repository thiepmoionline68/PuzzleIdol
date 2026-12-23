package com.ls.entertainment.puzzleidol.ui.common

import android.animation.Animator
import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.animation.ValueAnimator
import android.view.View
import android.view.animation.OvershootInterpolator
import kotlinx.coroutines.awaitCancellation

/** Appears by growing from [from] to full size with a small bounce. */
fun View.popIn(from: Float, delay: Long) {
    scaleX = from
    scaleY = from
    animate().scaleX(1f).scaleY(1f).setStartDelay(delay).setDuration(350)
        .setInterpolator(OvershootInterpolator())
}

/** Breathes between full size and [scale] forever; run it with [runUntilCancelled]. */
fun View.pulse(scale: Float): Animator = ObjectAnimator.ofPropertyValuesHolder(
    this,
    PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, scale),
    PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, scale),
).apply {
    duration = 700
    repeatCount = ValueAnimator.INFINITE
    repeatMode = ValueAnimator.REVERSE
}

suspend fun Animator.runUntilCancelled() {
    start()
    try {
        awaitCancellation()
    } finally {
        cancel()
    }
}

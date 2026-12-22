package com.ls.entertainment.puzzleidol.ui.common

import android.view.ViewGroup
import androidx.core.view.doOnPreDraw
import androidx.fragment.app.Fragment
import java.util.concurrent.TimeUnit

/**
 * Holds the opening animation until [contentReady], so the screen does not fill in while it is
 * moving. Slow content never blocks navigation for longer than the timeout.
 */
fun Fragment.waitForContent() = postponeEnterTransition(250, TimeUnit.MILLISECONDS)

fun Fragment.contentReady() {
    val container = view?.parent as? ViewGroup ?: return
    container.doOnPreDraw { startPostponedEnterTransition() }
    container.invalidate() // nothing else may be asking for a frame
}

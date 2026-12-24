package com.ls.entertainment.puzzleidol.ui.common

import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.withResumed
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Call from the reward callback, before the coins are stored: the chip keeps the old number
 * until the screen is back in front, then the coins fly into it.
 */
fun Fragment.rewardCoins(root: ViewGroup, chip: View, counter: CoinCounter, amount: Int) {
    if (view == null) return
    counter.freeze()
    val owner = viewLifecycleOwner
    owner.lifecycleScope.launch {
        owner.lifecycle.withResumed { }
        delay(250) // the ad's closing animation
        flyCoins(root, chip, counter, amount)
    }
}

package com.ls.entertainment.puzzleidol.ads

/** What can be tuned from Firebase Remote Config without a release. */
data class AdLimits(
    val enabled: Boolean = true,
    /** An interstitial takes every n-th natural break. */
    val interstitialEvery: Int = 3,
    val interstitialGapSeconds: Long = 90,
    val rewardedPerDay: Int = 5,
    val appOpenGapSeconds: Long = 240,
)

/** When a full screen ad may appear. Not thread safe: used from the main thread. */
class AdPolicy(private val limits: () -> AdLimits, private val now: () -> Long) {
    private var breaks = 0
    private var lastFullScreen: Long? = null

    private fun passed(seconds: Long) = lastFullScreen.let { it == null || now() - it >= seconds * 1000 }

    /** Call once at each natural break; true when an interstitial belongs there. */
    fun interstitialDue(): Boolean {
        val current = limits()
        if (!current.enabled) return false
        breaks++
        return breaks >= current.interstitialEvery && passed(current.interstitialGapSeconds)
    }

    fun appOpenDue(): Boolean = limits().let { it.enabled && passed(it.appOpenGapSeconds) }

    fun interstitialShown() {
        breaks = 0
        fullScreenShown()
    }

    fun fullScreenShown() {
        lastFullScreen = now()
    }
}

/** Decides which screen resume is the player coming back to the app. */
class ReturnTracker {
    private var launched = false
    private var returned = false
    private var skip = false

    /** The app came to the foreground; the first time is the launch itself. */
    fun foreground() {
        returned = launched && !skip
        launched = true
        skip = false
    }

    fun skipNext() {
        skip = true
    }

    /**
     * True when this resume should be greeted. Coming back to an ad that was already showing
     * uses the return up, so closing it is not met by a second one.
     */
    fun resumed(ownScreen: Boolean): Boolean {
        val greet = returned && ownScreen
        returned = false
        return greet
    }
}

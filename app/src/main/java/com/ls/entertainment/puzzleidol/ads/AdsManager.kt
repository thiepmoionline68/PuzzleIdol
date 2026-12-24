package com.ls.entertainment.puzzleidol.ads

import android.app.Activity
import android.view.ViewGroup
import androidx.lifecycle.LifecycleOwner
import kotlinx.coroutines.flow.StateFlow

/**
 * The only door to advertising. Every call is safe when ads are off, not loaded yet or
 * offline: the screen behaves as if there were no ad. Call from the main thread.
 */
interface AdsManager {
    /** Asks for consent, then starts the SDK. Call on every launch. */
    fun start(activity: Activity)

    /** An anchored banner in [container], gone when [owner] is destroyed. */
    fun banner(container: ViewGroup, owner: LifecycleOwner)

    /** A native ad card in [container], gone when [owner] is destroyed. */
    fun native(container: ViewGroup, owner: LifecycleOwner)

    /** A natural break. [onClosed] always runs once, whether or not an ad was shown. */
    fun interstitial(activity: Activity, onClosed: () -> Unit)

    fun hasRewarded(): Boolean

    /** Waits for a rewarded ad to be loaded; false when none arrives in time. */
    suspend fun awaitRewarded(): Boolean

    fun rewarded(activity: Activity, onReward: () -> Unit)

    fun hasRewardedInterstitial(): Boolean

    /** The caller must first announce the reward and offer to skip. */
    fun rewardedInterstitial(activity: Activity, onReward: () -> Unit)

    /** App open ads show by themselves on return; this says whether the current screen takes them. */
    var appOpenAllowed: () -> Boolean

    /** Call before sending the player to another app, so coming back is not met by an ad. */
    fun skipNextAppOpen()

    val limits: AdLimits

    val privacyOptionsRequired: StateFlow<Boolean>
    fun showPrivacyOptions(activity: Activity)
}

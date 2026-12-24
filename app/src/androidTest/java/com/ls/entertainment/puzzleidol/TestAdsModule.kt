package com.ls.entertainment.puzzleidol

import android.app.Activity
import android.view.ViewGroup
import androidx.lifecycle.LifecycleOwner
import com.ls.entertainment.puzzleidol.ads.AdLimits
import com.ls.entertainment.puzzleidol.ads.AdsManager
import com.ls.entertainment.puzzleidol.data.di.AdsModule
import dagger.Module
import dagger.Provides
import dagger.hilt.components.SingletonComponent
import dagger.hilt.testing.TestInstallIn
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.MutableStateFlow

/** UI tests never touch the network or show a real ad. */
object FakeAds : AdsManager {
    var rewardedReady = false
    var interstitialBreaks = 0

    /** Set to make the next wait for a rewarded ad stay open until the test answers it. */
    var rewardedLoad: CompletableDeferred<Boolean>? = null

    fun reset() {
        rewardedReady = false
        interstitialBreaks = 0
        rewardedLoad = null
    }

    override val limits get() = AdLimits()
    override val privacyOptionsRequired = MutableStateFlow(false)
    override var appOpenAllowed: () -> Boolean = { true }
    override fun start(activity: Activity) = Unit
    override fun banner(container: ViewGroup, owner: LifecycleOwner) = Unit
    override fun native(container: ViewGroup, owner: LifecycleOwner) = Unit
    override fun interstitial(activity: Activity, onClosed: () -> Unit) {
        interstitialBreaks++
        onClosed()
    }
    override fun hasRewarded() = rewardedReady
    override suspend fun awaitRewarded() = rewardedLoad?.await() ?: rewardedReady
    override fun rewarded(activity: Activity, onReward: () -> Unit) = onReward()
    override fun hasRewardedInterstitial() = rewardedReady
    override fun rewardedInterstitial(activity: Activity, onReward: () -> Unit) = onReward()
    override fun skipNextAppOpen() = Unit
    override fun showPrivacyOptions(activity: Activity) = Unit
}

@Module
@TestInstallIn(components = [SingletonComponent::class], replaces = [AdsModule::class])
object TestAdsModule {
    @Provides
    fun ads(): AdsManager = FakeAds
}

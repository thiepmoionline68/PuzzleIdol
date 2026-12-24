package com.ls.entertainment.puzzleidol.ads

import android.app.Activity
import android.os.Handler
import android.os.Looper
import com.google.android.libraries.ads.mobile.sdk.appopen.AppOpenAdPreloader
import com.google.android.libraries.ads.mobile.sdk.common.AdRequest
import com.google.android.libraries.ads.mobile.sdk.common.FullScreenContentError
import com.google.android.libraries.ads.mobile.sdk.common.PreloadConfiguration
import com.google.android.libraries.ads.mobile.sdk.interstitial.InterstitialAdEventCallback
import com.google.android.libraries.ads.mobile.sdk.interstitial.InterstitialAdPreloader
import com.google.android.libraries.ads.mobile.sdk.rewarded.OnUserEarnedRewardListener
import com.google.android.libraries.ads.mobile.sdk.rewarded.RewardItem
import com.google.android.libraries.ads.mobile.sdk.rewarded.RewardedAdPreloader
import com.google.android.libraries.ads.mobile.sdk.rewardedinterstitial.RewardedInterstitialAdPreloader

/**
 * The four full screen formats. The SDK's preloaders keep one ad of each ready and refill
 * themselves. Every function assumes the SDK has started; its callbacks may come from a
 * background thread.
 */
internal class FullScreenAds(private val policy: AdPolicy) {
    private val main = Handler(Looper.getMainLooper())

    fun preload() {
        fun configuration(unit: String) = PreloadConfiguration(AdRequest.Builder(unit).build())
        AdUnits.INTERSTITIAL.ifUsed { InterstitialAdPreloader.start(it, configuration(it)) }
        AdUnits.REWARDED.ifUsed { RewardedAdPreloader.start(it, configuration(it)) }
        AdUnits.REWARDED_INTERSTITIAL.ifUsed { RewardedInterstitialAdPreloader.start(it, configuration(it)) }
        AdUnits.APP_OPEN.ifUsed { AppOpenAdPreloader.start(it, configuration(it)) }
    }

    fun hasRewarded() = AdUnits.REWARDED.isNotEmpty() && RewardedAdPreloader.isAdAvailable(AdUnits.REWARDED)

    fun hasRewardedInterstitial() = AdUnits.REWARDED_INTERSTITIAL.isNotEmpty() &&
        RewardedInterstitialAdPreloader.isAdAvailable(AdUnits.REWARDED_INTERSTITIAL)

    fun interstitial(activity: Activity, onClosed: () -> Unit) {
        var open = true
        val close = {
            main.post {
                if (open) {
                    open = false
                    onClosed()
                }
            }
            Unit
        }
        if (!policy.interstitialDue() || AdUnits.INTERSTITIAL.isEmpty()) return close()
        val ad = InterstitialAdPreloader.pollAd(AdUnits.INTERSTITIAL) ?: return close()
        ad.adEventCallback = object : InterstitialAdEventCallback {
            override fun onAdDismissedFullScreenContent() = close()
            override fun onAdFailedToShowFullScreenContent(fullScreenContentError: FullScreenContentError) = close()
        }
        policy.interstitialShown()
        ad.show(activity)
    }

    fun rewarded(activity: Activity, onReward: () -> Unit) {
        val ad = RewardedAdPreloader.pollAd(AdUnits.REWARDED) ?: return
        policy.fullScreenShown()
        ad.show(activity, rewardOnMain(onReward))
    }

    fun rewardedInterstitial(activity: Activity, onReward: () -> Unit) {
        val ad = RewardedInterstitialAdPreloader.pollAd(AdUnits.REWARDED_INTERSTITIAL) ?: return
        policy.fullScreenShown()
        ad.show(activity, rewardOnMain(onReward))
    }

    fun appOpen(activity: Activity) {
        if (AdUnits.APP_OPEN.isEmpty() || !policy.appOpenDue()) return
        val ad = AppOpenAdPreloader.pollAd(AdUnits.APP_OPEN) ?: return
        policy.fullScreenShown()
        ad.show(activity)
    }

    private fun rewardOnMain(onReward: () -> Unit) = object : OnUserEarnedRewardListener {
        override fun onUserEarnedReward(rewardItem: RewardItem) {
            main.post(onReward)
        }
    }

    private inline fun String.ifUsed(block: (String) -> Unit) {
        if (isNotEmpty()) block(this)
    }
}

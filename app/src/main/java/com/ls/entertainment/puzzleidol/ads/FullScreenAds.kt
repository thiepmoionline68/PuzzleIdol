package com.ls.entertainment.puzzleidol.ads

import com.google.android.libraries.ads.mobile.sdk.rewardedinterstitial.RewardedInterstitialAdEventCallback
import com.google.android.libraries.ads.mobile.sdk.rewarded.RewardedAdEventCallback
import com.google.android.libraries.ads.mobile.sdk.appopen.AppOpenAdEventCallback
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError
import com.google.android.libraries.ads.mobile.sdk.common.ResponseInfo
import com.google.android.libraries.ads.mobile.sdk.common.PreloadCallback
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
        AdUnits.INTERSTITIAL.ifUsed("interstitial") {
            InterstitialAdPreloader.start(it, configuration(it), watch("interstitial"))
        }
        AdUnits.REWARDED.ifUsed("rewarded") {
            RewardedAdPreloader.start(it, configuration(it), watch("rewarded"))
        }
        AdUnits.REWARDED_INTERSTITIAL.ifUsed("rewarded interstitial") {
            RewardedInterstitialAdPreloader.start(it, configuration(it), watch("rewarded interstitial"))
        }
        AdUnits.APP_OPEN.ifUsed("app open") {
            AppOpenAdPreloader.start(it, configuration(it), watch("app open"))
        }
    }

    // Only logging here: the SDK forbids calling a preloader from inside these.
    private fun watch(format: String) = object : PreloadCallback {
        override fun onAdPreloaded(preloadId: String, responseInfo: ResponseInfo) =
            adLog("$format: loaded")

        override fun onAdFailedToPreload(preloadId: String, adError: LoadAdError) =
            adWarn("$format: load failed ${adError.code} ${adError.message}")

        override fun onAdsExhausted(preloadId: String) = adLog("$format: none left, loading the next")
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
        if (!policy.interstitialDue() || AdUnits.INTERSTITIAL.isEmpty()) {
            adLog("interstitial: skipped, not due yet (break count or time gap)")
            return close()
        }
        val ad = InterstitialAdPreloader.pollAd(AdUnits.INTERSTITIAL) ?: run {
            adLog("interstitial: skipped, none loaded")
            return close()
        }
        ad.adEventCallback = object : InterstitialAdEventCallback {
            override fun onAdShowedFullScreenContent() = adLog("interstitial: shown")

            override fun onAdDismissedFullScreenContent() {
                adLog("interstitial: closed")
                close()
            }

            override fun onAdFailedToShowFullScreenContent(fullScreenContentError: FullScreenContentError) {
                adWarn("interstitial: show failed ${fullScreenContentError.message}")
                close()
            }
        }
        adLog("interstitial: show")
        policy.interstitialShown()
        ad.show(activity)
    }

    fun rewarded(activity: Activity, onReward: () -> Unit) {
        val ad = RewardedAdPreloader.pollAd(AdUnits.REWARDED) ?: return adLog("rewarded: skipped, none loaded")
        ad.adEventCallback = object : RewardedAdEventCallback {
            override fun onAdShowedFullScreenContent() = adLog("rewarded: shown")
            override fun onAdDismissedFullScreenContent() = adLog("rewarded: closed")
            override fun onAdFailedToShowFullScreenContent(fullScreenContentError: FullScreenContentError) =
                adWarn("rewarded: show failed ${fullScreenContentError.message}")
        }
        adLog("rewarded: show")
        policy.fullScreenShown()
        ad.show(activity, rewardOnMain("rewarded", onReward))
    }

    fun rewardedInterstitial(activity: Activity, onReward: () -> Unit) {
        val ad = RewardedInterstitialAdPreloader.pollAd(AdUnits.REWARDED_INTERSTITIAL)
            ?: return adLog("rewarded interstitial: skipped, none loaded")
        ad.adEventCallback = object : RewardedInterstitialAdEventCallback {
            override fun onAdShowedFullScreenContent() = adLog("rewarded interstitial: shown")
            override fun onAdDismissedFullScreenContent() = adLog("rewarded interstitial: closed")
            override fun onAdFailedToShowFullScreenContent(fullScreenContentError: FullScreenContentError) =
                adWarn("rewarded interstitial: show failed ${fullScreenContentError.message}")
        }
        adLog("rewarded interstitial: show")
        policy.fullScreenShown()
        ad.show(activity, rewardOnMain("rewarded interstitial", onReward))
    }

    fun appOpen(activity: Activity) {
        if (AdUnits.APP_OPEN.isEmpty() || !policy.appOpenDue()) {
            return adLog("app open: skipped, not due yet (time gap)")
        }
        val ad = AppOpenAdPreloader.pollAd(AdUnits.APP_OPEN) ?: return adLog("app open: skipped, none loaded")
        ad.adEventCallback = object : AppOpenAdEventCallback {
            override fun onAdShowedFullScreenContent() = adLog("app open: shown")
            override fun onAdDismissedFullScreenContent() = adLog("app open: closed")
            override fun onAdFailedToShowFullScreenContent(fullScreenContentError: FullScreenContentError) =
                adWarn("app open: show failed ${fullScreenContentError.message}")
        }
        adLog("app open: show")
        policy.fullScreenShown()
        ad.show(activity)
    }

    private fun rewardOnMain(format: String, onReward: () -> Unit) = object : OnUserEarnedRewardListener {
        override fun onUserEarnedReward(rewardItem: RewardItem) {
            adLog("$format: reward earned ${rewardItem.amount} ${rewardItem.type}")
            main.post(onReward)
        }
    }

    private inline fun String.ifUsed(format: String, block: (String) -> Unit) {
        if (isEmpty()) {
            adLog("$format: off, no ad unit")
        } else {
            adLog("$format: load $this")
            block(this)
        }
    }
}

package com.ls.entertainment.puzzleidol.ads

import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.delay
import com.google.android.libraries.ads.mobile.sdk.banner.BannerAdRefreshCallback
import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.ContextWrapper
import android.os.Bundle
import android.os.SystemClock
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.google.android.libraries.ads.mobile.sdk.MobileAds
import com.google.android.libraries.ads.mobile.sdk.banner.AdSize
import com.google.android.libraries.ads.mobile.sdk.banner.AdView
import com.google.android.libraries.ads.mobile.sdk.banner.BannerAd
import com.google.android.libraries.ads.mobile.sdk.banner.BannerAdEventCallback
import com.google.android.libraries.ads.mobile.sdk.banner.BannerAdRequest
import com.google.android.libraries.ads.mobile.sdk.common.AdLoadCallback
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError
import com.google.android.libraries.ads.mobile.sdk.common.RequestConfiguration
import com.google.android.libraries.ads.mobile.sdk.initialization.InitializationConfig
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAd
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdEventCallback
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdLoader
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdLoaderCallback
import com.google.android.libraries.ads.mobile.sdk.nativead.NativeAdRequest
import com.ls.entertainment.puzzleidol.BuildConfig
import com.ls.entertainment.puzzleidol.databinding.ViewNativeAdBinding
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** AdMob through the GMA Next-Gen SDK. */
@Singleton
class AdMobAdsManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val consent: AdConsent,
    private val remote: RemoteAdLimits,
) : AdsManager, Application.ActivityLifecycleCallbacks, DefaultLifecycleObserver {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val ready = MutableStateFlow(false)
    private var starting = false
    private val policy = AdPolicy({ limits }, SystemClock::elapsedRealtime)
    private val fullScreen = FullScreenAds(policy)

    private val returns = ReturnTracker()

    private val privacy = MutableStateFlow(false)
    override val privacyOptionsRequired = privacy.asStateFlow()
    override var appOpenAllowed: () -> Boolean = { false }
    override val limits: AdLimits get() = remote.current()

    init {
        (context as Application).registerActivityLifecycleCallbacks(this)
        ProcessLifecycleOwner.get().lifecycle.addObserver(this)
    }

    override fun start(activity: Activity) {
        if (!limits.enabled) {
            adLog("sdk: ads are switched off (ads_enabled=false)")
            return
        }
        adLog("sdk: start, $limits")
        consent.gather(activity) {
            privacy.value = consent.privacyOptionsRequired
            if (consent.canRequestAds) initialize()
        }
    }

    private fun initialize() {
        if (starting) return
        starting = true
        adLog("sdk: initializing ${BuildConfig.ADMOB_APP_ID}")
        val startedAt = SystemClock.elapsedRealtime()
        scope.launch {
            // Off the main thread, as the SDK requires.
            withContext(Dispatchers.IO) {
                val config = InitializationConfig.Builder(BuildConfig.ADMOB_APP_ID)
                    .setRequestConfiguration(
                        RequestConfiguration.Builder()
                            .setMaxAdContentRating(RequestConfiguration.MaxAdContentRating.MAX_AD_CONTENT_RATING_T)
                            .build()
                    )
                    .build()
                MobileAds.initialize(context, config) { status ->
                    adLog("sdk: initialized in ${SystemClock.elapsedRealtime() - startedAt} ms")
                    status.adapterStatusMap.forEach { (name, adapter) ->
                        adLog("sdk: adapter $name ${adapter.initializationState} ${adapter.description}")
                    }
                    scope.launch {
                        fullScreen.preload()
                        ready.value = true
                    }
                }
            }
        }
    }

    override fun banner(container: ViewGroup, owner: LifecycleOwner) {
        if (AdUnits.BANNER.isEmpty()) return
        owner.lifecycleScope.launch {
            ready.first { it }
            val activity = container.context.activity() ?: return@launch
            val metrics = container.resources.displayMetrics
            val width = container.width.takeIf { it > 0 } ?: metrics.widthPixels
            val size = AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(
                activity, (width / metrics.density).toInt(),
            )
            val view = AdView(activity)
            // Keep the room from the start: content that jumps is how accidental clicks happen.
            container.minimumHeight = size.getHeightInPixels(activity)
            container.addView(view)
            try {
                adLog("banner: load ${AdUnits.BANNER} ${size.width}x${size.height}dp")
                view.loadAd(
                    BannerAdRequest.Builder(AdUnits.BANNER, size).build(),
                    object : AdLoadCallback<BannerAd> {
                        override fun onAdLoaded(ad: BannerAd) {
                            adLog("banner: loaded")
                            ad.adEventCallback = object : BannerAdEventCallback {
                                override fun onAdImpression() = adLog("banner: shown (impression)")
                                override fun onAdClicked() {
                                    adLog("banner: clicked")
                                    skipNextAppOpen()
                                }
                            }
                            ad.bannerAdRefreshCallback = object : BannerAdRefreshCallback {
                                override fun onAdRefreshed() = adLog("banner: refreshed")
                                override fun onAdFailedToRefresh(adError: LoadAdError) =
                                    adWarn("banner: refresh failed ${adError.code} ${adError.message}")
                            }
                        }

                        override fun onAdFailedToLoad(adError: LoadAdError) =
                            adWarn("banner: load failed ${adError.code} ${adError.message}")
                    },
                )
                awaitCancellation()
            } finally {
                adLog("banner: destroyed with its screen")
                view.destroy()
                container.removeView(view)
            }
        }
    }

    override fun native(container: ViewGroup, owner: LifecycleOwner) {
        if (AdUnits.NATIVE.isEmpty()) return
        owner.lifecycleScope.launch {
            ready.first { it }
            val loaded = CompletableDeferred<NativeAd?>()
            adLog("native: load ${AdUnits.NATIVE}")
            NativeAdLoader.load(
                NativeAdRequest.Builder(AdUnits.NATIVE, listOf(NativeAd.NativeAdType.NATIVE)).build(),
                object : NativeAdLoaderCallback {
                    override fun onNativeAdLoaded(nativeAd: NativeAd) {
                        adLog("native: loaded")
                        // Too late: the screen is gone and nobody else will free it.
                        if (!loaded.complete(nativeAd)) nativeAd.destroy()
                    }

                    override fun onAdFailedToLoad(adError: LoadAdError) {
                        adWarn("native: load failed ${adError.code} ${adError.message}")
                        loaded.complete(null)
                    }
                },
            )
            val ad = try {
                loaded.await()
            } finally {
                loaded.cancel()
            } ?: return@launch
            val binding = ViewNativeAdBinding.inflate(LayoutInflater.from(container.context), container, false)
            try {
                fill(binding, ad)
                container.addView(binding.root)
                adLog("native: added to the screen")
                awaitCancellation()
            } finally {
                adLog("native: destroyed with its screen")
                container.removeView(binding.root)
                binding.root.destroy()
                ad.destroy()
            }
        }
    }

    private fun fill(binding: ViewNativeAdBinding, ad: NativeAd) = with(binding) {
        headline.text = ad.headline
        body.text = ad.body
        body.isVisible = !ad.body.isNullOrEmpty()
        action.text = ad.callToAction
        action.isVisible = !ad.callToAction.isNullOrEmpty()
        icon.setImageDrawable(ad.icon?.drawable)
        icon.isVisible = ad.icon != null
        root.headlineView = headline
        root.bodyView = body
        root.callToActionView = action
        root.iconView = icon
        ad.adEventCallback = object : NativeAdEventCallback {
            override fun onAdImpression() = adLog("native: shown (impression)")
            override fun onAdClicked() {
                adLog("native: clicked")
                skipNextAppOpen()
            }
        }
        root.registerNativeAd(ad, media)
    }

    override fun interstitial(activity: Activity, onClosed: () -> Unit) {
        if (ready.value) {
            fullScreen.interstitial(activity, onClosed)
        } else {
            adLog("interstitial: skipped, SDK not ready")
            onClosed()
        }
    }

    override fun hasRewarded() =
        ready.value && limits.enabled && fullScreen.hasRewarded()

    override suspend fun awaitRewarded(): Boolean {
        if (hasRewarded()) return true
        // Without consent or with ads off the SDK is never started: there is nothing to wait for.
        if (!starting || !limits.enabled) {
            adLog("rewarded: not available, SDK not started")
            return false
        }
        adLog("rewarded: waiting for one to load")
        // The preloader is already loading and retrying; it has no "loaded" signal to await.
        val arrived = withTimeoutOrNull(REWARDED_WAIT_MILLIS) {
            while (!hasRewarded()) delay(300)
        } != null
        if (!arrived) adWarn("rewarded: gave up after ${REWARDED_WAIT_MILLIS / 1000} s")
        return arrived
    }

    override fun rewarded(activity: Activity, onReward: () -> Unit) {
        if (ready.value) fullScreen.rewarded(activity, onReward) else adLog("rewarded: skipped, SDK not ready")
    }

    override fun hasRewardedInterstitial() =
        ready.value && limits.enabled && fullScreen.hasRewardedInterstitial()

    override fun rewardedInterstitial(activity: Activity, onReward: () -> Unit) {
        if (ready.value) {
            fullScreen.rewardedInterstitial(activity, onReward)
        } else {
            adLog("rewarded interstitial: skipped, SDK not ready")
        }
    }

    override fun skipNextAppOpen() = returns.skipNext()

    override fun showPrivacyOptions(activity: Activity) = consent.showPrivacyOptions(activity) {
        privacy.value = consent.privacyOptionsRequired
    }

    override fun onStart(owner: LifecycleOwner) = returns.foreground()

    override fun onActivityResumed(activity: Activity) {
        // Only over the app's own screen, never over another ad.
        val own = activity.javaClass.name.startsWith(context.packageName)
        if (!returns.resumed(own)) return
        when {
            !ready.value -> adLog("app open: skipped, SDK not ready")
            !appOpenAllowed() -> adLog("app open: skipped, not on this screen")
            else -> fullScreen.appOpen(activity)
        }
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
    override fun onActivityStarted(activity: Activity) = Unit
    override fun onActivityPaused(activity: Activity) = Unit
    override fun onActivityStopped(activity: Activity) = Unit
    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
    override fun onActivityDestroyed(activity: Activity) = Unit

    private companion object {
        const val REWARDED_WAIT_MILLIS = 15_000L
    }

    private tailrec fun Context.activity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.activity()
        else -> null
    }
}

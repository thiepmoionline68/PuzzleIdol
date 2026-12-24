package com.ls.entertainment.puzzleidol.ads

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
        if (!limits.enabled) return
        consent.gather(activity) {
            privacy.value = consent.privacyOptionsRequired
            if (consent.canRequestAds) initialize()
        }
    }

    private fun initialize() {
        if (starting) return
        starting = true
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
                MobileAds.initialize(context, config) {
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
                view.loadAd(
                    BannerAdRequest.Builder(AdUnits.BANNER, size).build(),
                    object : AdLoadCallback<BannerAd> {
                        override fun onAdLoaded(ad: BannerAd) {
                            ad.adEventCallback = object : BannerAdEventCallback {
                                override fun onAdClicked() = skipNextAppOpen()
                            }
                        }
                    },
                )
                awaitCancellation()
            } finally {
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
            NativeAdLoader.load(
                NativeAdRequest.Builder(AdUnits.NATIVE, listOf(NativeAd.NativeAdType.NATIVE)).build(),
                object : NativeAdLoaderCallback {
                    override fun onNativeAdLoaded(nativeAd: NativeAd) {
                        // Too late: the screen is gone and nobody else will free it.
                        if (!loaded.complete(nativeAd)) nativeAd.destroy()
                    }

                    override fun onAdFailedToLoad(adError: LoadAdError) {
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
                awaitCancellation()
            } finally {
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
            override fun onAdClicked() = skipNextAppOpen()
        }
        root.registerNativeAd(ad, media)
    }

    override fun interstitial(activity: Activity, onClosed: () -> Unit) {
        if (ready.value) fullScreen.interstitial(activity, onClosed) else onClosed()
    }

    override fun hasRewarded() =
        ready.value && limits.enabled && fullScreen.hasRewarded()

    override fun rewarded(activity: Activity, onReward: () -> Unit) {
        if (ready.value) fullScreen.rewarded(activity, onReward)
    }

    override fun hasRewardedInterstitial() =
        ready.value && limits.enabled && fullScreen.hasRewardedInterstitial()

    override fun rewardedInterstitial(activity: Activity, onReward: () -> Unit) {
        if (ready.value) fullScreen.rewardedInterstitial(activity, onReward)
    }

    override fun skipNextAppOpen() = returns.skipNext()

    override fun showPrivacyOptions(activity: Activity) = consent.showPrivacyOptions(activity) {
        privacy.value = consent.privacyOptionsRequired
    }

    override fun onStart(owner: LifecycleOwner) = returns.foreground()

    override fun onActivityResumed(activity: Activity) {
        // Only over the app's own screen, never over another ad.
        val own = activity.javaClass.name.startsWith(context.packageName)
        if (returns.resumed(own) && ready.value && appOpenAllowed()) fullScreen.appOpen(activity)
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
    override fun onActivityStarted(activity: Activity) = Unit
    override fun onActivityPaused(activity: Activity) = Unit
    override fun onActivityStopped(activity: Activity) = Unit
    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
    override fun onActivityDestroyed(activity: Activity) = Unit

    private tailrec fun Context.activity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.activity()
        else -> null
    }
}

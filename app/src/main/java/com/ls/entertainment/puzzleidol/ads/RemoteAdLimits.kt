package com.ls.entertainment.puzzleidol.ads

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.google.firebase.remoteconfig.FirebaseRemoteConfigValue
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** Reads what the catalog refresh already fetched; a missing or mistyped value keeps the default. */
class RemoteAdLimits @Inject constructor(@ApplicationContext private val context: Context) {
    fun current(): AdLimits {
        val default = AdLimits()
        if (FirebaseApp.getApps(context).isEmpty()) return default
        val config = FirebaseRemoteConfig.getInstance()
        fun <T> read(key: String, fallback: T, parse: (FirebaseRemoteConfigValue) -> T): T {
            val value = config.getValue(key)
            if (value.source == FirebaseRemoteConfig.VALUE_SOURCE_STATIC) return fallback
            return runCatching { parse(value) }.getOrDefault(fallback)
        }
        return AdLimits(
            enabled = read("ads_enabled", default.enabled) { it.asBoolean() },
            interstitialEvery = read("ads_interstitial_every", default.interstitialEvery) { it.asLong().toInt() },
            interstitialGapSeconds = read("ads_interstitial_gap_seconds", default.interstitialGapSeconds) { it.asLong() },
            rewardedPerDay = read("ads_rewarded_per_day", default.rewardedPerDay) { it.asLong().toInt() },
            appOpenGapSeconds = read("ads_app_open_gap_seconds", default.appOpenGapSeconds) { it.asLong() },
        )
    }
}

package com.ls.entertainment.puzzleidol.ads

import com.ls.entertainment.puzzleidol.BuildConfig

/** Test units in debug, the account's own units in release; empty turns a format off. */
object AdUnits {
    const val BANNER = BuildConfig.AD_BANNER
    const val NATIVE = BuildConfig.AD_NATIVE
    const val APP_OPEN = BuildConfig.AD_APP_OPEN
    const val INTERSTITIAL = BuildConfig.AD_INTERSTITIAL
    const val REWARDED = BuildConfig.AD_REWARDED
    const val REWARDED_INTERSTITIAL = BuildConfig.AD_REWARDED_INTERSTITIAL
}

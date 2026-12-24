package com.ls.entertainment.puzzleidol.ads

import android.util.Log

private const val TAG = "AppAds"

/** Everything advertising does, under one tag: `adb logcat -s AppAds`. */
internal fun adLog(message: String) {
    Log.i(TAG, message)
}

internal fun adWarn(message: String) {
    Log.w(TAG, message)
}

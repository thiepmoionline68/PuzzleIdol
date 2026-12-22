package com.ls.entertainment.puzzleidol.ui.common

import android.widget.ImageView
import coil3.load
import coil3.request.error
import coil3.request.placeholder
import com.ls.entertainment.puzzleidol.R

fun ImageView.loadPicture(url: String, onFinished: () -> Unit = {}) {
    load(url) {
        placeholder(R.drawable.bg_placeholder)
        error(R.drawable.bg_placeholder)
        listener(onSuccess = { _, _ -> onFinished() }, onError = { _, _ -> onFinished() })
    }
}

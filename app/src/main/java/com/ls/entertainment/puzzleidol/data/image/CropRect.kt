package com.ls.entertainment.puzzleidol.data.image

import kotlin.math.roundToInt

data class CropRect(val x: Int, val y: Int, val width: Int, val height: Int)

/** Largest centred region of the source with the given aspect ratio. */
fun centerCrop(width: Int, height: Int, aspectW: Int = 3, aspectH: Int = 4): CropRect {
    var cropW = width
    var cropH = height
    if (width * aspectH > height * aspectW) {
        cropW = (height * aspectW / aspectH).coerceAtLeast(1)
    } else {
        cropH = (width * aspectH / aspectW).coerceAtLeast(1)
    }
    return CropRect((width - cropW) / 2, (height - cropH) / 2, cropW, cropH)
}

/**
 * The part of a picture that fills a screen. [position] slides it along the side that does not
 * fit, from 0 (left or top) to 1.
 */
fun wallpaperCrop(width: Int, height: Int, screenWidth: Int, screenHeight: Int, position: Float): CropRect {
    val crop = centerCrop(width, height, screenWidth, screenHeight)
    val at = position.coerceIn(0f, 1f)
    return crop.copy(
        x = ((width - crop.width) * at).roundToInt(),
        y = ((height - crop.height) * at).roundToInt(),
    )
}

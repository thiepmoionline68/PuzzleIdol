package com.ls.entertainment.puzzleidol.data.image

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

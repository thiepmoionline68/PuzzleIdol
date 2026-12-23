package com.ls.entertainment.puzzleidol.ui.home

import com.ls.entertainment.puzzleidol.data.model.Catalog
import com.ls.entertainment.puzzleidol.data.model.Picture

/** Rotates through the pictures of unlocked collections, one per day. */
fun dailyPicture(catalog: Catalog, epochDay: Long): Picture? {
    val pictures = catalog.collections.filter { it.unlockPrice == 0 && !it.custom }.flatMap { it.pictures }
    if (pictures.isEmpty()) return null
    return pictures[Math.floorMod(epochDay, pictures.size.toLong()).toInt()]
}

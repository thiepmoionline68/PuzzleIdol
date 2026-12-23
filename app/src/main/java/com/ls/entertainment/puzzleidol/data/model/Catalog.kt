package com.ls.entertainment.puzzleidol.data.model

/** Starts every id of a player's own collections and pictures. */
const val CUSTOM_PREFIX = "user_"

fun isCustom(id: String): Boolean = id.startsWith(CUSTOM_PREFIX)

data class Catalog(val version: Int, val collections: List<PuzzleCollection>) {
    fun collection(id: String): PuzzleCollection? = collections.find { it.id == id }
    fun picture(id: String): Picture? =
        collections.firstNotNullOfOrNull { c -> c.pictures.find { it.id == id } }
}

data class PuzzleCollection(
    val id: String,
    val title: String,
    val coverUrl: String,
    val unlockPrice: Int,
    val pictures: List<Picture>,
    /** Made by the player from a web page; earns stars but never coins. */
    val custom: Boolean = false,
)

data class Picture(
    val id: String,
    val title: String,
    val story: String,
    val imageUrl: String,
    /** Small version for lists; same as imageUrl when the catalog has none. */
    val thumbUrl: String,
)

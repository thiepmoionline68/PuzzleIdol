package com.ls.entertainment.puzzleidol.data.model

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
)

data class Picture(
    val id: String,
    val title: String,
    val story: String,
    val imageUrl: String,
    /** Small version for lists; same as imageUrl when the catalog has none. */
    val thumbUrl: String,
)

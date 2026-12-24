package com.ls.entertainment.puzzleidol.data.model

/** Starts every id of a player's own collections and pictures. */
const val CUSTOM_PREFIX = "user_"

fun isCustom(id: String): Boolean = id.startsWith(CUSTOM_PREFIX)

data class Catalog(val version: Int, val collections: List<PuzzleCollection>) {
    fun collection(id: String): PuzzleCollection? = collections.find { it.id == id }
    fun picture(id: String): Picture? =
        collections.firstNotNullOfOrNull { c -> c.pictures.find { it.id == id } }
}

/** Titles are written in Vietnamese; everyone else gets the English ones where there are any. */
fun Catalog.localized(language: String): Catalog {
    if (language == "vi") return this
    return copy(
        collections = collections.map { c ->
            c.copy(
                title = c.titleEn.ifBlank { c.title },
                pictures = c.pictures.map {
                    it.copy(title = it.titleEn.ifBlank { it.title }, story = it.storyEn.ifBlank { it.story })
                },
            )
        },
    )
}

data class PuzzleCollection(
    val id: String,
    val title: String,
    val coverUrl: String,
    val unlockPrice: Int,
    val pictures: List<Picture>,
    /** Made by the player from a web page; earns stars but never coins. */
    val custom: Boolean = false,
    val titleEn: String = "",
)

data class Picture(
    val id: String,
    val title: String,
    val story: String,
    val imageUrl: String,
    /** Small version for lists; same as imageUrl when the catalog has none. */
    val thumbUrl: String,
    val titleEn: String = "",
    val storyEn: String = "",
)

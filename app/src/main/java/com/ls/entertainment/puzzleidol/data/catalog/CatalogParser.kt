package com.ls.entertainment.puzzleidol.data.catalog

import com.ls.entertainment.puzzleidol.data.model.Catalog
import com.ls.entertainment.puzzleidol.data.model.Picture
import com.ls.entertainment.puzzleidol.data.model.PuzzleCollection
import com.ls.entertainment.puzzleidol.data.model.isCustom
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
private data class CatalogDto(val version: Int = 1, val collections: List<CollectionDto> = emptyList())

@Serializable
private data class CollectionDto(
    val id: String = "",
    val title: String = "",
    val titleEn: String = "",
    val coverUrl: String = "",
    val unlockPrice: Int = 0,
    val pictures: List<PictureDto> = emptyList(),
)

@Serializable
private data class PictureDto(
    val id: String = "",
    val title: String = "",
    val titleEn: String = "",
    val story: String = "",
    val storyEn: String = "",
    val imageUrl: String = "",
    val thumbUrl: String = "",
)

// The JSON is typed by hand in the console: one null or unquoted id must not discard everything.
private val json = Json {
    ignoreUnknownKeys = true
    coerceInputValues = true
    isLenient = true
}

/** Returns null when nothing usable is left, so the caller can fall back. */
fun parseCatalog(text: String, allowAssetUrls: Boolean): Catalog? {
    // SerializationException is an IllegalArgumentException.
    val dto = try {
        json.decodeFromString<CatalogDto>(text)
    } catch (_: IllegalArgumentException) {
        return null
    }

    fun valid(url: String) = url.startsWith("https://") ||
        (allowAssetUrls && url.startsWith("file:///android_asset/"))

    val collectionIds = mutableSetOf<String>()
    val pictureIds = mutableSetOf<String>()
    val collections = dto.collections.mapNotNull { c ->
        if (c.id.isBlank() || isCustom(c.id) || c.id in collectionIds) return@mapNotNull null
        val pictures = c.pictures
            .filter { it.id.isNotBlank() && !isCustom(it.id) && valid(it.imageUrl) && pictureIds.add(it.id) }
            .map {
                Picture(
                    it.id, it.title, it.story, it.imageUrl, it.thumbUrl.takeIf(::valid) ?: it.imageUrl,
                    it.titleEn, it.storyEn,
                )
            }
        if (pictures.isEmpty()) return@mapNotNull null
        collectionIds.add(c.id)
        PuzzleCollection(
            id = c.id,
            title = c.title,
            titleEn = c.titleEn,
            coverUrl = c.coverUrl.takeIf(::valid) ?: pictures.first().thumbUrl,
            unlockPrice = c.unlockPrice.coerceAtLeast(0),
            pictures = pictures,
        )
    }
    return if (collections.isEmpty()) null else Catalog(dto.version, collections)
}

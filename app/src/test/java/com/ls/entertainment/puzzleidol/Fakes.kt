package com.ls.entertainment.puzzleidol

import android.graphics.Bitmap
import com.ls.entertainment.puzzleidol.data.image.ImageRepository
import com.ls.entertainment.puzzleidol.data.catalog.CatalogRepository
import com.ls.entertainment.puzzleidol.data.model.Catalog
import com.ls.entertainment.puzzleidol.data.model.Difficulty
import com.ls.entertainment.puzzleidol.data.model.Picture
import com.ls.entertainment.puzzleidol.data.model.PlayerState
import com.ls.entertainment.puzzleidol.data.model.PuzzleCollection
import com.ls.entertainment.puzzleidol.data.player.PlayerRepository
import kotlinx.coroutines.flow.MutableStateFlow

fun picture(id: String) =
    Picture(id, "title $id", "", "https://x/$id.png", "https://x/$id-small.png")

fun collection(id: String, price: Int = 0, vararg pictureIds: String) =
    PuzzleCollection(id, "title $id", "https://x/$id.png", price, pictureIds.map(::picture))

fun catalogOf(vararg collections: PuzzleCollection) = Catalog(1, collections.toList())

class FakeCatalogRepository(initial: Catalog) : CatalogRepository {
    override val catalog = MutableStateFlow(initial)
    override suspend fun refresh() = Unit
}

class FakeImageRepository : ImageRepository {
    val prefetched = mutableListOf<String>()
    override suspend fun load(url: String, maxWidth: Int, maxHeight: Int): Bitmap? = null
    override fun prefetch(urls: List<String>) {
        prefetched += urls
    }
}

class FakePlayerRepository(initial: PlayerState = PlayerState()) : PlayerRepository {
    override val player = MutableStateFlow(initial)
    override suspend fun setTutorialSeen() {
        player.value = player.value.copy(tutorialSeen = true)
    }
    override suspend fun recordCompletion(pictureId: String, difficulty: Difficulty) {
        val stars = player.value.stars
        player.value = player.value.copy(
            stars = stars + (pictureId to (stars[pictureId].orEmpty() + difficulty))
        )
    }
}

package com.ls.entertainment.puzzleidol

import com.ls.entertainment.puzzleidol.data.custom.CustomCollectionRepository
import com.ls.entertainment.puzzleidol.data.custom.ImportedPicture
import android.graphics.Bitmap
import com.ls.entertainment.puzzleidol.data.image.ImageRepository
import com.ls.entertainment.puzzleidol.data.catalog.CatalogRepository
import com.ls.entertainment.puzzleidol.data.model.Catalog
import com.ls.entertainment.puzzleidol.data.model.Difficulty
import com.ls.entertainment.puzzleidol.data.model.HINT_PRICE
import com.ls.entertainment.puzzleidol.data.model.SavedGame
import com.ls.entertainment.puzzleidol.data.model.Picture
import com.ls.entertainment.puzzleidol.data.model.PlayerState
import com.ls.entertainment.puzzleidol.data.model.PuzzleCollection
import com.ls.entertainment.puzzleidol.data.player.PlayerRepository
import kotlinx.coroutines.CompletableDeferred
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

class FakeCustomCollections(vararg initial: PuzzleCollection) : CustomCollectionRepository {
    override val collections = MutableStateFlow(initial.toList())
    val added = mutableListOf<Pair<String, List<ImportedPicture>>>()
    var sources = emptySet<String>()
    override suspend fun add(name: String, pictures: List<ImportedPicture>): String {
        added += name to pictures
        return "user_new"
    }
    override suspend fun sourceUrls(name: String) = sources
    override suspend fun delete(collectionId: String) {
        collections.value = collections.value.filterNot { it.id == collectionId }
    }
}

class FakeImageRepository : ImageRepository {
    val prefetched = mutableListOf<String>()
    override suspend fun load(url: String, maxWidth: Int, maxHeight: Int): Bitmap? = null
    var network = CompletableDeferred(Unit)
    override suspend fun prefetch(url: String) {
        prefetched += url
        network.await()
    }
}

class FakePlayerRepository(initial: PlayerState = PlayerState()) : PlayerRepository {
    override val player = MutableStateFlow(initial)
    val games = mutableMapOf<Pair<String, Difficulty>, SavedGame>()
    override suspend fun setTutorialSeen() {
        player.value = player.value.copy(tutorialSeen = true)
    }
    override suspend fun savedGame(pictureId: String, difficulty: Difficulty) =
        games[pictureId to difficulty]
    override suspend fun saveGame(pictureId: String, difficulty: Difficulty, game: SavedGame) {
        games[pictureId to difficulty] = game
    }
    override suspend fun buyHint(pictureId: String, difficulty: Difficulty, after: SavedGame): Boolean {
        if (player.value.coins < HINT_PRICE) return false
        player.value = player.value.copy(coins = player.value.coins - HINT_PRICE)
        saveGame(pictureId, difficulty, after)
        return true
    }
    override suspend fun recordWin(pictureId: String, difficulty: Difficulty, isDaily: Boolean, today: Long) = 0
    override suspend fun openChest(collectionId: String): Boolean {
        if (collectionId in player.value.openedChests) return false
        player.value = player.value.copy(openedChests = player.value.openedChests + collectionId)
        return true
    }
    override suspend fun claimAdReward(today: Long, perDay: Int) = false
    override suspend fun addCoins(amount: Int) {
        player.value = player.value.copy(coins = player.value.coins + amount)
    }
    override suspend fun claimStreak(today: Long) = 0
    override suspend fun unlock(collectionId: String, price: Int): Boolean {
        if (player.value.coins < price) return false
        player.value = player.value.copy(
            coins = player.value.coins - price,
            unlocked = player.value.unlocked + collectionId,
        )
        return true
    }
}

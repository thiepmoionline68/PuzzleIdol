package com.ls.entertainment.puzzleidol.data.player

import com.ls.entertainment.puzzleidol.data.model.AD_REWARD
import com.ls.entertainment.puzzleidol.data.model.Difficulty
import com.ls.entertainment.puzzleidol.data.model.HINT_PRICE
import com.ls.entertainment.puzzleidol.data.model.PlayerState
import com.ls.entertainment.puzzleidol.data.model.SavedGame
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

interface PlayerRepository {
    val player: Flow<PlayerState>
    suspend fun setTutorialSeen()
    suspend fun savedGame(pictureId: String, difficulty: Difficulty): SavedGame?
    suspend fun saveGame(pictureId: String, difficulty: Difficulty, game: SavedGame)

    /** Charges for a hint and stores the board after it; false, changing nothing, when too poor. */
    suspend fun buyHint(pictureId: String, difficulty: Difficulty, after: SavedGame): Boolean

    /** Returns the coins earned. */
    suspend fun recordWin(pictureId: String, difficulty: Difficulty, isDaily: Boolean, today: Long): Int
    suspend fun unlock(collectionId: String, price: Int): Boolean

    /** Collects the streak rewards still owed; returns the coins. */
    suspend fun claimStreak(today: Long): Int

    /** Pays [AD_REWARD] for a watched ad; false once the day's limit is reached. */
    suspend fun claimAdReward(today: Long, perDay: Int): Boolean

    suspend fun addCoins(amount: Int)

    /** Pays the reward for a finished collection; false when it was paid before. */
    suspend fun openChest(collectionId: String): Boolean
}

class RoomPlayerRepository @Inject constructor(private val dao: PlayerDao) : PlayerRepository {
    override val player: Flow<PlayerState> =
        combine(dao.player(), dao.stars(), dao.unlocked(), dao.chests()) { row, stars, unlocked, chests ->
            PlayerState(
                coins = row?.coins ?: 0,
                streakDays = row?.streakDays ?: 0,
                tutorialSeen = row?.tutorialSeen ?: false,
                stars = stars
                    .mapNotNull { star ->
                        Difficulty.entries.find { it.name == star.difficulty }?.let { star.pictureId to it }
                    }
                    .groupBy({ it.first }, { it.second })
                    .mapValues { it.value.toSet() },
                lastWinDay = row?.lastWinDay ?: 0,
                lastDailyDay = row?.lastDailyDay ?: 0,
                lastClaimDay = row?.lastClaimDay ?: 0,
                adRewardCount = row?.adRewardCount ?: 0,
                adRewardDay = row?.adRewardDay ?: 0,
                unlocked = unlocked.map { it.collectionId }.toSet(),
                openedChests = chests.map { it.collectionId }.toSet(),
            )
        }

    override suspend fun setTutorialSeen() {
        dao.createPlayer(PlayerEntity())
        dao.markTutorialSeen()
    }

    override suspend fun savedGame(pictureId: String, difficulty: Difficulty): SavedGame? =
        dao.savedGame(pictureId, difficulty.name)?.let { SavedGame(it.tiles, it.moves, it.seconds) }

    override suspend fun saveGame(pictureId: String, difficulty: Difficulty, game: SavedGame) =
        dao.saveGame(SavedGameEntity(pictureId, difficulty.name, game.tiles, game.moves, game.seconds))

    override suspend fun buyHint(pictureId: String, difficulty: Difficulty, after: SavedGame): Boolean =
        dao.buy(HINT_PRICE, SavedGameEntity(pictureId, difficulty.name, after.tiles, after.moves, after.seconds))

    override suspend fun recordWin(
        pictureId: String,
        difficulty: Difficulty,
        isDaily: Boolean,
        today: Long,
    ): Int = dao.recordWin(pictureId, difficulty, isDaily, today)

    override suspend fun unlock(collectionId: String, price: Int): Boolean = dao.unlock(collectionId, price)

    override suspend fun claimStreak(today: Long): Int = dao.claimStreak(today)

    override suspend fun claimAdReward(today: Long, perDay: Int): Boolean = dao.claimAdReward(today, perDay)

    override suspend fun addCoins(amount: Int) = dao.addCoins(amount)

    override suspend fun openChest(collectionId: String): Boolean = dao.openChest(collectionId)
}

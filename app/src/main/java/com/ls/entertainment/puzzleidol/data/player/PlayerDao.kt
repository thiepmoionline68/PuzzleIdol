package com.ls.entertainment.puzzleidol.data.player

import com.ls.entertainment.puzzleidol.data.model.AD_REWARD
import com.ls.entertainment.puzzleidol.data.model.isCustom
import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import androidx.room3.Transaction
import androidx.room3.Update
import androidx.room3.Upsert
import com.ls.entertainment.puzzleidol.data.model.CHEST_REWARD
import com.ls.entertainment.puzzleidol.data.model.DAILY_BONUS
import com.ls.entertainment.puzzleidol.data.model.Difficulty
import com.ls.entertainment.puzzleidol.data.model.PlayerState
import com.ls.entertainment.puzzleidol.data.model.streakReward
import com.ls.entertainment.puzzleidol.data.model.unclaimedStreak
import kotlinx.coroutines.flow.Flow

/** Everything that moves coins is one transaction, so a crash cannot pay or charge twice. */
@Dao
abstract class PlayerDao {
    @Query("SELECT * FROM player WHERE id = 0")
    abstract fun player(): Flow<PlayerEntity?>

    @Query("SELECT * FROM star")
    abstract fun stars(): Flow<List<StarEntity>>

    @Query("SELECT * FROM unlocked")
    abstract fun unlocked(): Flow<List<UnlockedEntity>>

    @Query("SELECT * FROM chest")
    abstract fun chests(): Flow<List<ChestEntity>>

    /** Returns -1 when the chest was already opened. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun addChest(row: ChestEntity): Long

    @Query("SELECT * FROM saved_game WHERE pictureId = :pictureId AND difficulty = :difficulty")
    abstract suspend fun savedGame(pictureId: String, difficulty: String): SavedGameEntity?

    @Upsert
    abstract suspend fun saveGame(game: SavedGameEntity)

    @Query("DELETE FROM saved_game WHERE pictureId = :pictureId AND difficulty = :difficulty")
    abstract suspend fun deleteGame(pictureId: String, difficulty: String)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun createPlayer(player: PlayerEntity)

    @Query("SELECT * FROM player WHERE id = 0")
    abstract suspend fun playerRow(): PlayerEntity?

    @Update
    abstract suspend fun updatePlayer(player: PlayerEntity)

    @Query("UPDATE player SET tutorialSeen = 1 WHERE id = 0")
    abstract suspend fun markTutorialSeen()

    /** Returns -1 when the star was already there. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun addStar(star: StarEntity): Long

    @Query("SELECT COUNT(*) FROM unlocked WHERE collectionId = :collectionId")
    abstract suspend fun unlockedCount(collectionId: String): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun addUnlocked(row: UnlockedEntity)

    /** Records a win and returns the coins it paid. */
    @Transaction
    open suspend fun recordWin(pictureId: String, difficulty: Difficulty, isDaily: Boolean, today: Long): Int {
        val player = playerRow() ?: PlayerEntity().also { createPlayer(it) }
        val firstTime = addStar(StarEntity(pictureId, difficulty.name)) != -1L
        // The player picks what goes into an own collection, so it must not be a source of coins.
        val pays = !isCustom(pictureId)
        val bonus = pays && isDaily && player.lastDailyDay != today
        val earned = (if (pays && firstTime) difficulty.reward else 0) + (if (bonus) DAILY_BONUS else 0)
        val streak = when (player.lastWinDay) {
            today -> player.streakDays
            today - 1 -> player.streakDays + 1
            else -> 1
        }
        updatePlayer(
            player.copy(
                coins = player.coins + earned,
                streakDays = streak,
                lastWinDay = today,
                lastDailyDay = if (bonus) today else player.lastDailyDay,
            )
        )
        deleteGame(pictureId, difficulty.name)
        return earned
    }

    /** Pays every uncollected day of the current streak and returns the coins. */
    @Transaction
    open suspend fun claimStreak(today: Long): Int {
        val player = playerRow() ?: return 0
        val state = PlayerState(
            streakDays = player.streakDays,
            lastWinDay = player.lastWinDay,
            lastClaimDay = player.lastClaimDay,
        )
        val earned = state.unclaimedStreak(today).sumOf(::streakReward)
        if (earned > 0) {
            updatePlayer(player.copy(coins = player.coins + earned, lastClaimDay = player.lastWinDay))
        }
        return earned
    }

    @Transaction
    open suspend fun openChest(collectionId: String): Boolean {
        if (isCustom(collectionId) || addChest(ChestEntity(collectionId)) == -1L) return false
        val player = playerRow() ?: PlayerEntity().also { createPlayer(it) }
        updatePlayer(player.copy(coins = player.coins + CHEST_REWARD))
        return true
    }

    @Transaction
    open suspend fun claimAdReward(today: Long, perDay: Int): Boolean {
        val player = playerRow() ?: PlayerEntity().also { createPlayer(it) }
        val paid = if (player.adRewardDay == today) player.adRewardCount else 0
        if (paid >= perDay) return false
        updatePlayer(player.copy(coins = player.coins + AD_REWARD, adRewardCount = paid + 1, adRewardDay = today))
        return true
    }

    @Transaction
    open suspend fun addCoins(amount: Int) {
        val player = playerRow() ?: PlayerEntity().also { createPlayer(it) }
        updatePlayer(player.copy(coins = player.coins + amount))
    }

    @Transaction
    open suspend fun buy(price: Int, game: SavedGameEntity): Boolean {
        if (!spend(price)) return false
        saveGame(game)
        return true
    }

    @Transaction
    open suspend fun unlock(collectionId: String, price: Int): Boolean {
        if (unlockedCount(collectionId) > 0) return true
        if (!spend(price)) return false
        addUnlocked(UnlockedEntity(collectionId))
        return true
    }

    private suspend fun spend(price: Int): Boolean {
        val player = playerRow() ?: PlayerEntity().also { createPlayer(it) }
        if (player.coins < price) return false
        updatePlayer(player.copy(coins = player.coins - price))
        return true
    }
}

package com.ls.entertainment.puzzleidol.data.player

import android.content.Context
import androidx.room3.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ls.entertainment.puzzleidol.data.model.Difficulty
import com.ls.entertainment.puzzleidol.data.model.PlayerState
import com.ls.entertainment.puzzleidol.data.model.SavedGame
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PlayerRepositoryTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val database = Room
        .inMemoryDatabaseBuilder(context, PlayerDatabase::class.java)
        .setDriver(BundledSQLiteDriver())
        .build()
    private val repository = RoomPlayerRepository(database.playerDao())

    @After
    fun close() = database.close()

    private suspend fun state() = repository.player.first()
    private suspend fun win(id: String, day: Long = 100, daily: Boolean = false, level: Difficulty = Difficulty.EASY) =
        repository.recordWin(id, level, daily, day)

    @Test
    fun newPlayer_isAllZero() = runBlocking {
        assertEquals(PlayerState(), state())
    }

    @Test
    fun tutorialSeen_persists() = runBlocking {
        repository.setTutorialSeen()
        repository.setTutorialSeen()
        assertTrue(state().tutorialSeen)
    }

    @Test
    fun win_paysOncePerPictureAndDifficulty() = runBlocking {
        assertEquals(10, win("a"))
        assertEquals(0, win("a"))
        assertEquals(20, win("a", level = Difficulty.MEDIUM))
        assertEquals(30, state().coins)
        assertEquals(setOf(Difficulty.EASY, Difficulty.MEDIUM), state().stars["a"])
    }

    @Test
    fun dailyBonus_isPaidOncePerDay() = runBlocking {
        assertEquals(40, win("a", daily = true))
        assertEquals(0, win("a", daily = true))
        assertEquals(30, win("a", day = 101, daily = true))
    }

    @Test
    fun streak_countsConsecutiveDaysAndRestarts() = runBlocking {
        win("a", day = 100)
        win("b", day = 100)
        assertEquals(1, state().streakDays)
        win("c", day = 101)
        assertEquals(2, state().streakDays)
        win("d", day = 104)
        assertEquals(1, state().streakDays)
        assertEquals(104L, state().lastWinDay)
    }

    @Test
    fun streakReward_isPaidOnce_andCatchesUpForgottenDays() = runBlocking {
        win("a", day = 100) // 10 coins for the level
        assertEquals(10, repository.claimStreak(100))
        assertEquals(0, repository.claimStreak(100))
        win("a", day = 101)
        win("a", day = 102)
        assertEquals(15 + 20, repository.claimStreak(103)) // the day after still counts
        assertEquals(10 + 10 + 35, state().coins)
        assertEquals(0, repository.claimStreak(110))
    }

    @Test
    fun streakReward_isNothingForANewPlayer() = runBlocking {
        assertEquals(0, repository.claimStreak(100))
    }

    @Test
    fun chest_pays100_once() = runBlocking {
        assertTrue(repository.openChest("cafe"))
        assertFalse(repository.openChest("cafe"))
        assertEquals(100, state().coins)
        assertEquals(setOf("cafe"), state().openedChests)
    }

    @Test
    fun savedGame_roundTrips_andIsRemovedByWinning() = runBlocking {
        repository.saveGame("a", Difficulty.EASY, SavedGame("1,0", 4))
        repository.saveGame("a", Difficulty.EASY, SavedGame("0,1", 5))
        assertEquals(SavedGame("0,1", 5), repository.savedGame("a", Difficulty.EASY))
        assertNull(repository.savedGame("a", Difficulty.MEDIUM))
        win("a")
        assertNull(repository.savedGame("a", Difficulty.EASY))
    }

    @Test
    fun hint_costs30_orChangesNothing() = runBlocking {
        assertFalse(repository.buyHint("a", Difficulty.EASY, SavedGame("x", 0)))
        assertNull(repository.savedGame("a", Difficulty.EASY))
        win("a", level = Difficulty.HARD) // 35 coins
        assertTrue(repository.buyHint("a", Difficulty.EASY, SavedGame("y", 1)))
        assertEquals(5, state().coins)
        assertEquals(SavedGame("y", 1), repository.savedGame("a", Difficulty.EASY))
    }

    @Test
    fun unlock_chargesOnce_andNeverGoesNegative() = runBlocking {
        for (i in 1..9) win("p$i", level = Difficulty.HARD) // 315 coins
        assertFalse(repository.unlock("flowers", 500))
        assertEquals(315, state().coins)
        assertTrue(repository.unlock("nature", 300))
        assertTrue(repository.unlock("nature", 300))
        assertEquals(15, state().coins)
        assertEquals(setOf("nature"), state().unlocked)
    }

    @Test
    fun migration_fromVersion1_keepsProgress() = runBlocking {
        val name = "migration-test.db"
        context.deleteDatabase(name)
        val path = context.getDatabasePath(name).apply { parentFile?.mkdirs() }.path
        BundledSQLiteDriver().open(path).use { db ->
            db.execSQL("CREATE TABLE player (id INTEGER NOT NULL, coins INTEGER NOT NULL, streakDays INTEGER NOT NULL, tutorialSeen INTEGER NOT NULL, PRIMARY KEY(id))")
            db.execSQL("CREATE TABLE star (pictureId TEXT NOT NULL, difficulty TEXT NOT NULL, PRIMARY KEY(pictureId, difficulty))")
            db.execSQL("INSERT INTO player VALUES (0, 7, 0, 1)")
            db.execSQL("PRAGMA user_version = 1")
        }
        val migrated = Room.databaseBuilder(context, PlayerDatabase::class.java, name)
            .setDriver(BundledSQLiteDriver())
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7)
            .build()
        val state = RoomPlayerRepository(migrated.playerDao()).player.first()
        assertEquals(emptyList<Any>(), migrated.customDao().pictures().first())
        migrated.close()
        assertEquals(7, state.coins)
        assertTrue(state.tutorialSeen)
    }

    @Test
    fun ownPictures_earnStarsButNoCoins() = runBlocking {
        assertEquals(0, win("user_1", daily = true))
        assertFalse(repository.openChest("user_c"))
        assertEquals(0, state().coins)
        assertEquals(setOf(Difficulty.EASY), state().stars["user_1"])
        assertEquals(1, state().streakDays)
    }

    @Test
    fun adRewards_stopAtTheDailyLimit_andStartOverTheNextDay() = runBlocking {
        assertTrue(repository.claimAdReward(today = 100, perDay = 2))
        assertTrue(repository.claimAdReward(100, 2))
        assertFalse(repository.claimAdReward(100, 2))
        assertEquals(60, state().coins)
        assertEquals(2, state().adRewardsOn(100))
        assertEquals(0, state().adRewardsOn(101))
        assertTrue(repository.claimAdReward(101, 2))
        repository.addCoins(10)
        assertEquals(100, state().coins)
    }

    @Test
    fun savedGame_keepsItsPlayTime() = runBlocking {
        repository.saveGame("a", Difficulty.EASY, SavedGame("1,0", 4, 75))
        assertEquals(75, repository.savedGame("a", Difficulty.EASY)!!.seconds)
    }
}

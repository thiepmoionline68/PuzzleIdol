package com.ls.entertainment.puzzleidol.data.player

import androidx.room3.Dao
import androidx.room3.Insert
import androidx.room3.OnConflictStrategy
import androidx.room3.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PlayerDao {
    @Query("SELECT * FROM player WHERE id = 0")
    fun player(): Flow<PlayerEntity?>

    @Query("SELECT * FROM star")
    fun stars(): Flow<List<StarEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun createPlayer(player: PlayerEntity)

    @Query("UPDATE player SET tutorialSeen = 1 WHERE id = 0")
    suspend fun markTutorialSeen()

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addStar(star: StarEntity)
}

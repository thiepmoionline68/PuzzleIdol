package com.ls.entertainment.puzzleidol.data.player

import androidx.room3.Database
import androidx.room3.Entity
import androidx.room3.PrimaryKey
import androidx.room3.RoomDatabase

/** Single row, id is always 0. */
@Entity(tableName = "player")
data class PlayerEntity(
    @PrimaryKey val id: Int = 0,
    val coins: Int = 0,
    val streakDays: Int = 0,
    val tutorialSeen: Boolean = false,
)

@Entity(tableName = "star", primaryKeys = ["pictureId", "difficulty"])
data class StarEntity(val pictureId: String, val difficulty: String)

@Database(entities = [PlayerEntity::class, StarEntity::class], version = 1)
abstract class PlayerDatabase : RoomDatabase() {
    abstract fun playerDao(): PlayerDao
}

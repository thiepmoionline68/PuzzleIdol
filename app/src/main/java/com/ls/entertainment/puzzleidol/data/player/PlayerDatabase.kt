package com.ls.entertainment.puzzleidol.data.player

import androidx.room3.ColumnInfo
import androidx.room3.Database
import androidx.room3.Entity
import androidx.room3.PrimaryKey
import androidx.room3.RoomDatabase
import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

/** Single row, id is always 0. */
@Entity(tableName = "player")
data class PlayerEntity(
    @PrimaryKey val id: Int = 0,
    val coins: Int = 0,
    val streakDays: Int = 0,
    val tutorialSeen: Boolean = false,
    @ColumnInfo(defaultValue = "0") val lastWinDay: Long = 0,
    @ColumnInfo(defaultValue = "0") val lastDailyDay: Long = 0,
    @ColumnInfo(defaultValue = "0") val lastClaimDay: Long = 0,
)

@Entity(tableName = "star", primaryKeys = ["pictureId", "difficulty"])
data class StarEntity(val pictureId: String, val difficulty: String)

@Entity(tableName = "saved_game", primaryKeys = ["pictureId", "difficulty"])
data class SavedGameEntity(val pictureId: String, val difficulty: String, val tiles: String, val moves: Int)

@Entity(tableName = "unlocked")
data class UnlockedEntity(@PrimaryKey val collectionId: String)

@Entity(tableName = "chest")
data class ChestEntity(@PrimaryKey val collectionId: String)

@Database(
    entities = [PlayerEntity::class, StarEntity::class, SavedGameEntity::class, UnlockedEntity::class, ChestEntity::class],
    version = 4,
)
abstract class PlayerDatabase : RoomDatabase() {
    abstract fun playerDao(): PlayerDao
}

val MIGRATION_1_2 = object : Migration(1, 2) {
    override suspend fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE player ADD COLUMN lastWinDay INTEGER NOT NULL DEFAULT 0")
        connection.execSQL("ALTER TABLE player ADD COLUMN lastDailyDay INTEGER NOT NULL DEFAULT 0")
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS saved_game (pictureId TEXT NOT NULL, difficulty TEXT NOT NULL, " +
                "tiles TEXT NOT NULL, moves INTEGER NOT NULL, PRIMARY KEY(pictureId, difficulty))"
        )
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS unlocked (collectionId TEXT NOT NULL, PRIMARY KEY(collectionId))"
        )
    }
}

val MIGRATION_2_3 = object : Migration(2, 3) {
    override suspend fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE player ADD COLUMN lastClaimDay INTEGER NOT NULL DEFAULT 0")
    }
}

val MIGRATION_3_4 = object : Migration(3, 4) {
    override suspend fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS chest (collectionId TEXT NOT NULL, PRIMARY KEY(collectionId))"
        )
    }
}

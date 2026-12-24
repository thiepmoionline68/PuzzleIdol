package com.ls.entertainment.puzzleidol.data.player

import com.ls.entertainment.puzzleidol.data.custom.CustomPictureEntity
import com.ls.entertainment.puzzleidol.data.custom.CustomCollectionEntity
import com.ls.entertainment.puzzleidol.data.custom.CustomCollectionDao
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
    @ColumnInfo(defaultValue = "0") val adRewardCount: Int = 0,
    @ColumnInfo(defaultValue = "0") val adRewardDay: Long = 0,
)

@Entity(tableName = "star", primaryKeys = ["pictureId", "difficulty"])
data class StarEntity(val pictureId: String, val difficulty: String)

@Entity(tableName = "saved_game", primaryKeys = ["pictureId", "difficulty"])
data class SavedGameEntity(
    val pictureId: String,
    val difficulty: String,
    val tiles: String,
    val moves: Int,
    @ColumnInfo(defaultValue = "0") val seconds: Int = 0,
)

@Entity(tableName = "unlocked")
data class UnlockedEntity(@PrimaryKey val collectionId: String)

@Entity(tableName = "chest")
data class ChestEntity(@PrimaryKey val collectionId: String)

@Database(
    entities = [
        PlayerEntity::class, StarEntity::class, SavedGameEntity::class, UnlockedEntity::class, ChestEntity::class,
        CustomCollectionEntity::class, CustomPictureEntity::class,
    ],
    version = 7,
)
abstract class PlayerDatabase : RoomDatabase() {
    abstract fun playerDao(): PlayerDao
    abstract fun customDao(): CustomCollectionDao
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

val MIGRATION_4_5 = object : Migration(4, 5) {
    override suspend fun migrate(connection: SQLiteConnection) {
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS custom_collection (id TEXT NOT NULL, name TEXT NOT NULL, PRIMARY KEY(id))"
        )
        connection.execSQL(
            "CREATE TABLE IF NOT EXISTS custom_picture (id TEXT NOT NULL, collectionId TEXT NOT NULL, " +
                "path TEXT NOT NULL, sourceUrl TEXT NOT NULL, PRIMARY KEY(id))"
        )
    }
}

val MIGRATION_5_6 = object : Migration(5, 6) {
    override suspend fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE player ADD COLUMN adRewardCount INTEGER NOT NULL DEFAULT 0")
        connection.execSQL("ALTER TABLE player ADD COLUMN adRewardDay INTEGER NOT NULL DEFAULT 0")
    }
}

val MIGRATION_6_7 = object : Migration(6, 7) {
    override suspend fun migrate(connection: SQLiteConnection) {
        connection.execSQL("ALTER TABLE saved_game ADD COLUMN seconds INTEGER NOT NULL DEFAULT 0")
    }
}

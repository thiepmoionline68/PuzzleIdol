package com.ls.entertainment.puzzleidol.data.custom

import androidx.room3.Dao
import androidx.room3.Entity
import androidx.room3.Insert
import androidx.room3.PrimaryKey
import androidx.room3.Query
import androidx.room3.Transaction
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "custom_collection")
data class CustomCollectionEntity(@PrimaryKey val id: String, val name: String)

@Entity(tableName = "custom_picture")
data class CustomPictureEntity(
    @PrimaryKey val id: String,
    val collectionId: String,
    val path: String,
    val sourceUrl: String,
)

@Dao
abstract class CustomCollectionDao {
    @Query("SELECT * FROM custom_collection ORDER BY rowid")
    abstract fun collections(): Flow<List<CustomCollectionEntity>>

    @Query("SELECT * FROM custom_picture ORDER BY rowid")
    abstract fun pictures(): Flow<List<CustomPictureEntity>>

    // SQLite only folds ASCII case, so names are compared in Kotlin.
    @Query("SELECT * FROM custom_collection")
    abstract suspend fun allCollections(): List<CustomCollectionEntity>

    @Query("SELECT * FROM custom_picture WHERE collectionId = :collectionId")
    abstract suspend fun picturesOf(collectionId: String): List<CustomPictureEntity>

    @Insert
    abstract suspend fun insert(collection: CustomCollectionEntity)

    @Insert
    abstract suspend fun insert(pictures: List<CustomPictureEntity>)

    @Query("DELETE FROM star WHERE pictureId IN (SELECT id FROM custom_picture WHERE collectionId = :id)")
    abstract suspend fun deleteStars(id: String)

    @Query("DELETE FROM saved_game WHERE pictureId IN (SELECT id FROM custom_picture WHERE collectionId = :id)")
    abstract suspend fun deleteGames(id: String)

    @Query("DELETE FROM custom_picture WHERE collectionId = :id")
    abstract suspend fun deletePictures(id: String)

    @Query("DELETE FROM custom_collection WHERE id = :id")
    abstract suspend fun deleteCollection(id: String)

    @Transaction
    open suspend fun add(newCollection: CustomCollectionEntity?, pictures: List<CustomPictureEntity>) {
        newCollection?.let { insert(it) }
        insert(pictures)
    }

    /** Returns the removed pictures, so their files can be deleted. */
    @Transaction
    open suspend fun delete(id: String): List<CustomPictureEntity> {
        val pictures = picturesOf(id)
        deleteStars(id)
        deleteGames(id)
        deletePictures(id)
        deleteCollection(id)
        return pictures
    }
}

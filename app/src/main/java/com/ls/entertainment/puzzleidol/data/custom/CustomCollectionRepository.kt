package com.ls.entertainment.puzzleidol.data.custom

import com.ls.entertainment.puzzleidol.data.model.CUSTOM_PREFIX
import com.ls.entertainment.puzzleidol.data.model.Picture
import com.ls.entertainment.puzzleidol.data.model.PuzzleCollection
import java.io.File
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn

/** A picture already downloaded to [file]. */
data class ImportedPicture(val sourceUrl: String, val file: File)

interface CustomCollectionRepository {
    /** The player's own collections, without pictures whose file is gone. */
    val collections: Flow<List<PuzzleCollection>>

    /** Adds to the collection with this name, creating it first if needed; returns its id. */
    suspend fun add(name: String, pictures: List<ImportedPicture>): String

    /** Where the pictures of the collection with this name came from. */
    suspend fun sourceUrls(name: String): Set<String>

    suspend fun delete(collectionId: String)
}

@Singleton
class RoomCustomCollectionRepository @Inject constructor(
    private val dao: CustomCollectionDao,
) : CustomCollectionRepository {
    override val collections: Flow<List<PuzzleCollection>> =
        combine(dao.collections(), dao.pictures()) { collections, pictures ->
            val byCollection = pictures.groupBy { it.collectionId }
            collections.mapNotNull { collection ->
                // A restored backup has the rows but not the files.
                val items = byCollection[collection.id].orEmpty()
                    .filter { File(it.path).exists() }
                    .mapIndexed { index, row ->
                        val url = File(row.path).toURI().toString()
                        Picture(row.id, "${collection.name} ${index + 1}", "", url, url)
                    }
                if (items.isEmpty()) null
                else PuzzleCollection(collection.id, collection.name, items.first().thumbUrl, 0, items, custom = true)
            }
        }.flowOn(Dispatchers.IO)

    private suspend fun named(name: String): CustomCollectionEntity? =
        dao.allCollections().find { it.name.equals(name.trim(), ignoreCase = true) }

    override suspend fun add(name: String, pictures: List<ImportedPicture>): String {
        try {
            val existing = named(name)
            val id = existing?.id ?: newId()
            dao.add(
                CustomCollectionEntity(id, name.trim()).takeIf { existing == null },
                pictures.map { CustomPictureEntity(newId(), id, it.file.path, it.sourceUrl) },
            )
            return id
        } catch (e: Exception) {
            pictures.forEach { it.file.delete() } // no row will ever refer to them
            throw e
        }
    }

    override suspend fun sourceUrls(name: String): Set<String> {
        val id = named(name)?.id ?: return emptySet()
        return dao.picturesOf(id).filter { File(it.path).exists() }.map { it.sourceUrl }.toSet()
    }

    override suspend fun delete(collectionId: String) {
        dao.delete(collectionId).forEach { File(it.path).delete() }
    }

    private fun newId() = CUSTOM_PREFIX + UUID.randomUUID()
}

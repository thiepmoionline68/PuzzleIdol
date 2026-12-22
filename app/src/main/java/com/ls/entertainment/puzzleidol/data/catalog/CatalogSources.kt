package com.ls.entertainment.puzzleidol.data.catalog

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

interface RemoteCatalogSource {
    /** Last known remote JSON, or null when there is none. */
    fun current(): String?
    suspend fun refresh()
}

interface DefaultCatalogSource {
    suspend fun read(): String
}

class NoRemoteCatalogSource @Inject constructor() : RemoteCatalogSource {
    override fun current(): String? = null
    override suspend fun refresh() = Unit
}

class AssetCatalogSource @Inject constructor(
    @ApplicationContext private val context: Context,
) : DefaultCatalogSource {
    override suspend fun read(): String = withContext(Dispatchers.IO) {
        context.assets.open("catalog_default.json").bufferedReader().use { it.readText() }
    }
}

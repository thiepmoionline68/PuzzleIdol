package com.ls.entertainment.puzzleidol.data.catalog

import kotlinx.coroutines.flow.combine
import com.ls.entertainment.puzzleidol.data.custom.CustomCollectionRepository
import com.ls.entertainment.puzzleidol.data.model.Catalog
import com.ls.entertainment.puzzleidol.data.model.localized
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.withContext

interface CatalogRepository {
    val catalog: Flow<Catalog>
    suspend fun refresh()
}

@Singleton
class DefaultCatalogRepository @Inject constructor(
    private val remote: RemoteCatalogSource,
    private val default: DefaultCatalogSource,
    custom: CustomCollectionRepository,
) : CatalogRepository {
    private val state = MutableStateFlow<Catalog?>(null)

    private val published: Flow<Catalog> = state
        .onStart { if (state.value == null) state.compareAndSet(null, load()) }
        .filterNotNull()

    override val catalog: Flow<Catalog> = combine(published, custom.collections) { base, own ->
        // Looked up on every emission: the language can change while the process lives.
        val shown = base.localized(Locale.getDefault().language)
        shown.copy(collections = shown.collections + own)
    }

    override suspend fun refresh() {
        try {
            remote.refresh()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            return // offline or backend error: keep what is on screen
        }
        state.value = load()
    }

    private suspend fun load(): Catalog = withContext(Dispatchers.Default) {
        remote.current()?.let { parseCatalog(it, allowAssetUrls = false) }
            ?: requireNotNull(parseCatalog(default.read(), allowAssetUrls = true)) {
                "catalog_default.json is unusable"
            }
    }
}

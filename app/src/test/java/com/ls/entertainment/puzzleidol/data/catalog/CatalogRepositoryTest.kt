package com.ls.entertainment.puzzleidol.data.catalog

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

private fun json(id: String, url: String) =
    """{"version":1,"collections":[{"id":"$id","title":"$id","coverUrl":"$url","pictures":[{"id":"p","imageUrl":"$url"}]}]}"""

private class FakeRemote(var value: String? = null) : RemoteCatalogSource {
    var onRefresh: () -> Unit = {}
    override fun current(): String? = value
    override suspend fun refresh() = onRefresh()
}

class CatalogRepositoryTest {
    private val default = object : DefaultCatalogSource {
        override suspend fun read() = json("default", "file:///android_asset/images/a.png")
    }
    private val remote = FakeRemote()
    private val repository = DefaultCatalogRepository(remote, default)

    private suspend fun currentId() = repository.catalog.first().collections.single().id

    @Test
    fun remoteNull_usesDefault() = runTest { assertEquals("default", currentId()) }

    @Test
    fun remoteUnusable_usesDefault() = runTest {
        remote.value = """{"version":1,"collections":[]}"""
        assertEquals("default", currentId())
    }

    @Test
    fun remoteValid_wins() = runTest {
        remote.value = json("remote", "https://x/a.png")
        assertEquals("remote", currentId())
    }

    @Test
    fun refresh_emitsNewRemote() = runTest {
        assertEquals("default", currentId())
        remote.onRefresh = { remote.value = json("remote", "https://x/a.png") }
        repository.refresh()
        assertEquals("remote", currentId())
    }

    @Test
    fun refreshThrows_keepsCurrent() = runTest {
        remote.value = json("remote", "https://x/a.png")
        assertEquals("remote", currentId())
        remote.onRefresh = { throw java.io.IOException("offline") }
        repository.refresh()
        assertEquals("remote", currentId())
    }
}

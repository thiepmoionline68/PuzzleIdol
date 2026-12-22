package com.ls.entertainment.puzzleidol.ui.game

import android.graphics.Bitmap
import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.ls.entertainment.puzzleidol.data.catalog.CatalogRepository
import com.ls.entertainment.puzzleidol.data.image.ImageRepository
import com.ls.entertainment.puzzleidol.data.model.Catalog
import com.ls.entertainment.puzzleidol.data.model.Picture
import com.ls.entertainment.puzzleidol.data.model.PuzzleCollection
import com.ls.entertainment.puzzleidol.ui.common.UiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GameViewModelTest {
    private val picture = Picture("a", "A", "", "https://x/a.png", "https://x/a.png")
    private val catalog = object : CatalogRepository {
        override val catalog = flowOf(
            Catalog(1, listOf(PuzzleCollection("c", "C", "", 0, listOf(picture))))
        )
        override suspend fun refresh() = Unit
    }

    private class FakeImages(var result: Bitmap?) : ImageRepository {
        var calls = 0
        override fun prefetch(urls: List<String>) = Unit
        override suspend fun load(url: String, maxWidth: Int, maxHeight: Int): Bitmap? {
            calls++
            return result
        }
    }

    private val images = FakeImages(null)

    private fun viewModel(id: String) =
        GameViewModel(SavedStateHandle(mapOf("pictureId" to id)), catalog, images)

    private suspend fun GameViewModel.settled() =
        withTimeout(5_000) { uiState.first { it !is UiState.Loading } }

    private suspend fun onMain(block: () -> Unit) = withContext(Dispatchers.Main) { block() }

    @Test
    fun loadFails_isError_thenRetrySucceeds() = runBlocking {
        val viewModel = viewModel("a")
        onMain { viewModel.load(300, 400) }
        assertEquals(UiState.Error, viewModel.settled())

        val bitmap = Bitmap.createBitmap(3, 4, Bitmap.Config.ARGB_8888)
        images.result = bitmap
        onMain { viewModel.retry() }
        assertSame(bitmap, (viewModel.settled() as UiState.Success).data)

        onMain { viewModel.load(400, 300) }
        assertEquals("a loaded picture is not fetched again", 2, images.calls)
    }

    @Test
    fun unknownPictureId_isError() = runBlocking {
        val viewModel = viewModel("gone")
        onMain { viewModel.load(300, 400) }
        assertEquals(UiState.Error, viewModel.settled())
    }
}

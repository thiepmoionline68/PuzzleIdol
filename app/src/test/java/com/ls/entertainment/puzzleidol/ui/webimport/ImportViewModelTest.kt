package com.ls.entertainment.puzzleidol.ui.webimport

import com.ls.entertainment.puzzleidol.data.custom.ImageSize
import com.ls.entertainment.puzzleidol.data.custom.ImageProbe
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.ls.entertainment.puzzleidol.FakeCustomCollections
import com.ls.entertainment.puzzleidol.MainDispatcherRule
import com.ls.entertainment.puzzleidol.data.custom.ImageImporter
import com.ls.entertainment.puzzleidol.data.custom.MAX_PICTURES
import java.io.File
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.job
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test

class ImportViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val own = FakeCustomCollections()

    /** 800x1200 unless the address says otherwise: /WxH, or /broken. */
    private val probe = ImageProbe { url, _ ->
        val name = url.substringAfterLast('/')
        when {
            name == "broken" -> null
            'x' in name -> name.substringBefore('x').toInt().let { w -> ImageSize(w, name.substringAfter('x').toInt()) }
            else -> ImageSize(800, 1200)
        }
    }

    private fun viewModel(vararg names: String) = ImportViewModel(
        SavedStateHandle(
            mapOf("name" to "a", "pageUrl" to "https://x/", "urls" to names.map { "https://x/$it" }.toTypedArray())
        ),
        own,
        ImageImporter({ _, _ -> null }, File("unused")),
        probe,
    )

    private fun ImportViewModel.visible() = uiState.value.visible.map { it.substringAfterLast('/') }
    private fun ImportViewModel.chosen() = uiState.value.selected.map { it.substringAfterLast('/') }.toSet()

    private fun viewModel(count: Int) = ImportViewModel(
        SavedStateHandle(
            mapOf("name" to "a", "pageUrl" to "https://x/", "urls" to Array(count) { "https://x/$it" })
        ),
        own,
        ImageImporter({ _, _ -> null }, File("unused")),
        probe,
    )

    @Test
    fun selectsUpToTheRoomLeft_skippingWhatIsAlreadyThere() = runTest {
        own.sources = (0..27).map { "https://x/$it" }.toSet() // already in the collection
        val state = viewModel(MAX_PICTURES + 10).uiState.first { it.urls.isNotEmpty() }
        assertEquals("https://x/28", state.urls.first())
        assertEquals(MAX_PICTURES - 28, state.selected.size)
    }

    @Test
    fun cannotSelectMoreThanTheRoom_butCanSwap() = runTest {
        val viewModel = viewModel(MAX_PICTURES + 2)
        assertFalse(viewModel.toggle("https://x/${MAX_PICTURES + 1}"))
        viewModel.toggle("https://x/0")
        viewModel.toggle("https://x/${MAX_PICTURES + 1}")
        assertEquals(MAX_PICTURES, viewModel.uiState.value.selected.size)
        assertEquals(true, "https://x/${MAX_PICTURES + 1}" in viewModel.uiState.value.selected)
    }

    @Test
    fun selectionIsFrozenWhileDownloading() = runTest {
        val viewModel = ImportViewModel(
            SavedStateHandle(mapOf("name" to "a", "pageUrl" to "https://x/", "urls" to arrayOf("https://x/0"))),
            own,
            ImageImporter({ _, _ -> awaitCancellation() }, File("unused")),
            probe,
        )
        viewModel.import()
        viewModel.toggle("https://x/0")
        assertEquals(setOf("https://x/0"), viewModel.uiState.value.selected)
        viewModel.cancel()
        // The download runs on another thread; it must be over before Main is reset.
        viewModel.viewModelScope.coroutineContext.job.children.forEach { it.join() }
    }

    @Test
    fun levels_filterByTheShortSide_andOnlyShownPicturesAreSelected() = runTest {
        val viewModel = viewModel("400x3000", "600x800", "1200x900", "2000x1500", "broken")
        assertEquals(listOf("600x800", "1200x900", "2000x1500"), viewModel.visible())
        assertEquals(setOf("600x800", "1200x900", "2000x1500"), viewModel.chosen())

        viewModel.setFilter(SizeFilter.HUGE)
        assertEquals(listOf("2000x1500"), viewModel.visible())
        assertEquals(setOf("2000x1500"), viewModel.chosen())

        viewModel.setFilter(SizeFilter.LARGE)
        assertEquals(listOf("2000x1500"), viewModel.visible())

        viewModel.setFilter(SizeFilter.ALL)
        assertEquals(5, viewModel.visible().size)
        // too small cannot be chosen; unmeasured can, but only by hand
        assertEquals(setOf("600x800", "1200x900", "2000x1500"), viewModel.chosen())
        viewModel.toggle("https://x/broken")
        assertEquals(setOf("600x800", "1200x900", "2000x1500", "broken"), viewModel.chosen())
        viewModel.toggle("https://x/400x3000")
        assertFalse("400x3000" in viewModel.chosen())
    }

    @Test
    fun hiddenPictures_giveTheirPlaceToTheNextOnes() = runTest {
        val names = Array(MAX_PICTURES + 2) { if (it == 0) "100x100" else "p$it" }
        val state = viewModel(*names).uiState.value
        assertEquals(MAX_PICTURES, state.selected.size)
        assertEquals(true, "https://x/p$MAX_PICTURES" in state.selected)
    }

    @Test
    fun deselectedByHand_staysDeselected_afterChangingLevel() = runTest {
        val viewModel = viewModel("1500x1500", "600x800")
        viewModel.toggle("https://x/1500x1500")
        viewModel.setFilter(SizeFilter.HUGE)
        assertEquals(emptySet<String>(), viewModel.chosen())
        viewModel.setFilter(SizeFilter.FIT)
        assertEquals(setOf("600x800"), viewModel.chosen())
    }

    @Test
    fun importWaitsUntilEverythingIsMeasured() = runTest {
        val viewModel = ImportViewModel(
            SavedStateHandle(mapOf("name" to "a", "pageUrl" to "https://x/", "urls" to arrayOf("https://x/0"))),
            own,
            ImageImporter({ _, _ -> null }, File("unused")),
            { _, _ -> awaitCancellation() },
        )
        assertEquals(true, viewModel.uiState.value.measuring)
        viewModel.import()
        assertEquals(null, viewModel.uiState.value.progress)
    }

    @Test
    fun nothingMovesUntilTheLastPictureIsMeasured() = runTest {
        val last = CompletableDeferred<ImageSize>()
        val viewModel = ImportViewModel(
            SavedStateHandle(
                mapOf("name" to "a", "pageUrl" to "https://x/", "urls" to arrayOf("https://x/small", "https://x/slow"))
            ),
            own,
            ImageImporter({ _, _ -> null }, File("unused")),
            { url, _ -> if (url.endsWith("slow")) last.await() else ImageSize(100, 100) },
        )
        assertEquals(listOf("small", "slow"), viewModel.visible())

        last.complete(ImageSize(800, 1200))

        assertEquals(listOf("slow"), viewModel.visible())
        assertEquals(setOf("slow"), viewModel.chosen())
    }

    @Test
    fun nothingUsable_createsNoCollection() = runTest {
        val viewModel = viewModel(2)
        viewModel.import()
        val state = viewModel.uiState.first { it.outcome != null }
        assertEquals(ImportOutcome.Nothing, state.outcome)
        assertEquals(emptyList<Any>(), own.added)
    }
}

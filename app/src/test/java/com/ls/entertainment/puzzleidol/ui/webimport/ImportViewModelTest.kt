package com.ls.entertainment.puzzleidol.ui.webimport

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.ls.entertainment.puzzleidol.FakeCustomCollections
import com.ls.entertainment.puzzleidol.MainDispatcherRule
import com.ls.entertainment.puzzleidol.data.custom.ImageImporter
import com.ls.entertainment.puzzleidol.data.custom.MAX_PICTURES
import java.io.File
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

    private fun viewModel(count: Int) = ImportViewModel(
        SavedStateHandle(
            mapOf("name" to "a", "pageUrl" to "https://x/", "urls" to Array(count) { "https://x/$it" })
        ),
        own,
        ImageImporter({ _, _ -> null }, File("unused")),
    )

    @Test
    fun selectsUpToTheRoomLeft_skippingWhatIsAlreadyThere() = runTest {
        own.sources = (0..27).map { "https://x/$it" }.toSet()
        val state = viewModel(40).uiState.first { it.urls.isNotEmpty() }
        assertEquals("https://x/28", state.urls.first())
        assertEquals(MAX_PICTURES - 28, state.selected.size)
    }

    @Test
    fun cannotSelectMoreThanTheRoom_butCanSwap() = runTest {
        val viewModel = viewModel(32)
        assertFalse(viewModel.toggle("https://x/31"))
        viewModel.toggle("https://x/0")
        viewModel.toggle("https://x/31")
        assertEquals(MAX_PICTURES, viewModel.uiState.value.selected.size)
        assertEquals(true, "https://x/31" in viewModel.uiState.value.selected)
    }

    @Test
    fun selectionIsFrozenWhileDownloading() = runTest {
        val viewModel = ImportViewModel(
            SavedStateHandle(mapOf("name" to "a", "pageUrl" to "https://x/", "urls" to arrayOf("https://x/0"))),
            own,
            ImageImporter({ _, _ -> awaitCancellation() }, File("unused")),
        )
        viewModel.import()
        viewModel.toggle("https://x/0")
        assertEquals(setOf("https://x/0"), viewModel.uiState.value.selected)
        viewModel.cancel()
        // The download runs on another thread; it must be over before Main is reset.
        viewModel.viewModelScope.coroutineContext.job.children.forEach { it.join() }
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

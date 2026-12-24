package com.ls.entertainment.puzzleidol.ui.webimport

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import com.google.android.material.snackbar.Snackbar
import com.ls.entertainment.puzzleidol.R
import com.ls.entertainment.puzzleidol.data.custom.MAX_PICTURES
import com.ls.entertainment.puzzleidol.data.custom.isSearchPage
import com.ls.entertainment.puzzleidol.databinding.FragmentImportPickBinding
import com.ls.entertainment.puzzleidol.ui.common.applySystemBarsPadding
import com.ls.entertainment.puzzleidol.ui.common.collectWhenStarted
import com.ls.entertainment.puzzleidol.ui.common.navigateSafely
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class ImportPickFragment : Fragment(R.layout.fragment_import_pick) {
    private val args: ImportPickFragmentArgs by navArgs()
    private val viewModel: ImportViewModel by viewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val binding = FragmentImportPickBinding.bind(view)
        binding.root.applySystemBarsPadding()
        binding.backButton.setOnClickListener { findNavController().navigateUp() }
        binding.importButton.setOnClickListener { viewModel.import() }
        binding.cancelButton.setOnClickListener { viewModel.cancel() }

        fun message(text: String) =
            Snackbar.make(binding.root, text, Snackbar.LENGTH_LONG).setAnchorView(binding.importButton).show()

        val adapter = PickAdapter(args.pageUrl) { item ->
            if (!item.selectable) {
                message(getString(R.string.import_too_small))
            } else if (!viewModel.toggle(item.url)) {
                message(resources.getQuantityString(R.plurals.import_full, MAX_PICTURES, MAX_PICTURES))
            }
        }
        binding.pickList.adapter = adapter
        binding.pickList.itemAnimator = null

        val filters = mapOf(
            binding.filterFit to SizeFilter.FIT,
            binding.filterLarge to SizeFilter.LARGE,
            binding.filterHuge to SizeFilter.HUGE,
            binding.filterAll to SizeFilter.ALL,
        )
        filters.forEach { (chip, filter) -> chip.setOnClickListener { viewModel.setFilter(filter) } }

        collectWhenStarted(viewModel.uiState) { state ->
            filters.forEach { (chip, filter) -> chip.isChecked = filter == state.filter }
            val items = state.urls.mapIndexedNotNull { index, url ->
                if (!state.shows(url)) return@mapIndexedNotNull null
                val size = state.sizes[url]
                val label = when {
                    size != null -> getString(R.string.import_size, size.width, size.height)
                    url in state.sizes -> "?"
                    else -> "…"
                }
                PickItem(index + 1, url, url in state.selected, label, state.selectable(url))
            }
            adapter.submitList(items)
            binding.emptyText.isVisible = items.isEmpty() && state.urls.isNotEmpty()
            // Blocked measuring hides everything; say where the pictures went.
            binding.emptyText.setText(
                when {
                    isSearchPage(args.pageUrl) -> R.string.import_open_result
                    state.sizes.values.all { it == null } -> R.string.filter_unmeasured
                    else -> R.string.filter_empty
                }
            )
            val count = state.selected.size
            binding.summary.text = when {
                state.urls.isEmpty() -> getString(R.string.import_all_added)
                state.measuring -> getString(R.string.import_measuring, state.sizes.size, state.urls.size)
                else -> getString(R.string.import_selected, count, items.size)
            }
            binding.importButton.isEnabled = count > 0 && !state.measuring && state.progress == null
            binding.importButton.text = resources.getQuantityString(R.plurals.import_add, count, count)
            val progress = state.progress
            binding.progressPanel.isVisible = progress != null
            if (progress != null) {
                binding.progressBar.max = count
                binding.progressBar.progress = progress
                binding.progressText.text = getString(R.string.import_progress, progress, count)
            }
            when (val outcome = state.outcome ?: return@collectWhenStarted) {
                is ImportOutcome.Done -> {
                    val text = if (outcome.skipped == 0) {
                        resources.getQuantityString(R.plurals.import_done, outcome.added, outcome.added)
                    } else {
                        getString(R.string.import_done_skipped, outcome.added, outcome.skipped)
                    }
                    Toast.makeText(requireContext(), text, Toast.LENGTH_LONG).show()
                    navigateSafely(ImportPickFragmentDirections.actionImportPickToCollection(outcome.collectionId))
                }
                ImportOutcome.Nothing -> message(getString(R.string.import_nothing))
                ImportOutcome.Failed -> message(getString(R.string.import_failed))
            }
            viewModel.outcomeShown()
        }
    }
}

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
            if (!viewModel.toggle(item.url)) message(getString(R.string.import_full, MAX_PICTURES))
        }
        binding.pickList.adapter = adapter
        binding.pickList.itemAnimator = null

        collectWhenStarted(viewModel.uiState) { state ->
            adapter.submitList(state.urls.mapIndexed { i, url -> PickItem(i + 1, url, url in state.selected) })
            val count = state.selected.size
            binding.summary.text = if (state.urls.isEmpty()) {
                getString(R.string.import_all_added)
            } else {
                getString(R.string.import_selected, count, state.urls.size)
            }
            binding.importButton.isEnabled = count > 0 && state.progress == null
            binding.importButton.text = getString(R.string.import_add, count)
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
                        getString(R.string.import_done, outcome.added)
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

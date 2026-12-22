package com.ls.entertainment.puzzleidol.ui.collection

import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.ls.entertainment.puzzleidol.R
import com.ls.entertainment.puzzleidol.databinding.FragmentCollectionBinding
import com.ls.entertainment.puzzleidol.ui.common.PictureCardAdapter
import com.ls.entertainment.puzzleidol.ui.common.UiState
import com.ls.entertainment.puzzleidol.ui.common.applySystemBarsPadding
import com.ls.entertainment.puzzleidol.ui.common.collectWhenStarted
import com.ls.entertainment.puzzleidol.ui.common.contentReady
import com.ls.entertainment.puzzleidol.ui.common.navigateSafely
import com.ls.entertainment.puzzleidol.ui.common.waitForContent
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class CollectionFragment : Fragment(R.layout.fragment_collection) {
    private val viewModel: CollectionViewModel by viewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val binding = FragmentCollectionBinding.bind(view)
        binding.root.applySystemBarsPadding()
        waitForContent()
        binding.backButton.setOnClickListener { findNavController().navigateUp() }

        val adapter = PictureCardAdapter { picture ->
            navigateSafely(CollectionFragmentDirections.actionCollectionToDifficulty(picture.id))
        }
        binding.pictureList.adapter = adapter

        collectWhenStarted(viewModel.uiState) { state ->
            binding.error.isVisible = state is UiState.Error
            val data = (state as? UiState.Success)?.data ?: return@collectWhenStarted
            binding.title.text = data.title
            binding.progress.max = data.pictures.size
            binding.progress.progress = data.done
            binding.progressText.text =
                getString(R.string.progress_format, data.done, data.pictures.size)
            adapter.submitList(data.pictures) { contentReady() }
        }
    }
}

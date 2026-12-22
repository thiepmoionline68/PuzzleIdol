package com.ls.entertainment.puzzleidol.ui.game

import android.os.Bundle
import android.view.View
import androidx.core.view.doOnLayout
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import com.ls.entertainment.puzzleidol.R
import com.ls.entertainment.puzzleidol.databinding.FragmentGameBinding
import com.ls.entertainment.puzzleidol.ui.common.UiState
import com.ls.entertainment.puzzleidol.ui.common.applySystemBarsPadding
import com.ls.entertainment.puzzleidol.ui.common.collectWhenStarted
import com.ls.entertainment.puzzleidol.ui.common.navigateSafely
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class GameFragment : Fragment(R.layout.fragment_game) {
    private val args: GameFragmentArgs by navArgs()
    private val viewModel: GameViewModel by viewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val binding = FragmentGameBinding.bind(view)
        binding.root.applySystemBarsPadding()
        binding.backButton.setOnClickListener { findNavController().navigateUp() }
        binding.finishButton.setOnClickListener {
            navigateSafely(
                GameFragmentDirections.actionGameToComplete(args.pictureId, args.difficulty)
            )
        }
        binding.retryButton.setOnClickListener { viewModel.retry() }
        binding.board.doOnLayout { viewModel.load(it.width, it.height) }

        collectWhenStarted(viewModel.uiState) { state ->
            binding.loading.isVisible = state is UiState.Loading
            binding.errorPanel.isVisible = state is UiState.Error
            binding.finishButton.isEnabled = state is UiState.Success
            binding.picture.setImageBitmap((state as? UiState.Success)?.data)
        }
    }
}

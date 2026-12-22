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
        binding.retryButton.setOnClickListener { viewModel.retry() }
        binding.puzzle.onMove = viewModel::move
        binding.hintButton.setOnClickListener {
            binding.preview.isVisible = false
            viewModel.hint()
        }
        binding.previewButton.setOnClickListener { binding.preview.isVisible = true }
        binding.preview.setOnClickListener { binding.preview.isVisible = false }
        binding.board.doOnLayout {
            viewModel.load(binding.puzzle.width, binding.puzzle.height)
        }

        collectWhenStarted(viewModel.uiState) { state ->
            binding.loading.isVisible = state is UiState.Loading
            binding.errorPanel.isVisible = state is UiState.Error
            val game = (state as? UiState.Success)?.data
            binding.puzzle.show(game?.image, game?.board)
            binding.preview.setImageBitmap(game?.image)
            binding.moves.text = getString(R.string.moves_format, game?.moves ?: 0)
            binding.previewButton.isEnabled = game != null
            binding.hintButton.isEnabled = game?.canHint == true
            val earned = game?.earned ?: return@collectWhenStarted
            navigateSafely(
                GameFragmentDirections.actionGameToComplete(args.pictureId, args.difficulty, earned)
            )
        }
    }
}

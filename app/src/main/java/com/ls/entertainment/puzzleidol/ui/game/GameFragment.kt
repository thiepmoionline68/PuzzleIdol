package com.ls.entertainment.puzzleidol.ui.game

import javax.inject.Inject
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.ls.entertainment.puzzleidol.data.model.AD_REWARD
import com.ls.entertainment.puzzleidol.ads.AdsManager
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
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class GameFragment : Fragment(R.layout.fragment_game) {
    private val args: GameFragmentArgs by navArgs()
    private val viewModel: GameViewModel by viewModels()
    @Inject lateinit var ads: AdsManager

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val binding = FragmentGameBinding.bind(view)
        binding.root.applySystemBarsPadding()
        binding.backButton.setOnClickListener { findNavController().navigateUp() }
        binding.retryButton.setOnClickListener { viewModel.retry() }
        binding.puzzle.onMove = viewModel::move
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
            val missing = game?.missingCoins ?: 0
            // Stays tappable without coins, so a tap can explain why instead of doing nothing.
            binding.hintButton.isEnabled = game?.canHint == true || missing > 0
            binding.hintButton.setBackgroundResource(
                if (missing > 0) R.drawable.bg_button_disabled else R.drawable.bg_button_orange
            )
            binding.hintButton.setOnClickListener {
                if (missing > 0 && game != null && ads.hasRewarded() && game.adRewards < ads.limits.rewardedPerDay) {
                    offerAd(binding)
                } else if (missing > 0) {
                    Snackbar.make(
                        binding.root,
                        getString(R.string.hint_missing_coins, missing),
                        Snackbar.LENGTH_LONG,
                    ).setAnchorView(binding.hintButton).show()
                } else {
                    binding.preview.isVisible = false
                    viewModel.hint()
                }
            }
            val earned = game?.earned ?: return@collectWhenStarted
            // Let the last piece land before leaving.
            binding.puzzle.whenSettled {
                navigateSafely(
                    GameFragmentDirections.actionGameToComplete(args.pictureId, args.difficulty, earned)
                )
            }
        }
    }

    private fun offerAd(binding: FragmentGameBinding) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(getString(R.string.ad_reward_title, AD_REWARD))
            .setMessage(R.string.ad_reward_text)
            .setPositiveButton(R.string.ad_watch) { _, _ ->
                ads.rewarded(requireActivity()) {
                    viewModel.adWatched(ads.limits.rewardedPerDay)
                    if (view != null) {
                        Snackbar.make(binding.root, getString(R.string.ad_rewarded, AD_REWARD), Snackbar.LENGTH_LONG)
                            .setAnchorView(binding.hintButton).show()
                    }
                }
            }
            .setNegativeButton(R.string.ad_skip, null)
            .show()
    }
}

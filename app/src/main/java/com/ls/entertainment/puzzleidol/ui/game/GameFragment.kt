package com.ls.entertainment.puzzleidol.ui.game

import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.Lifecycle
import com.ls.entertainment.puzzleidol.ui.common.watchRewardedAd
import com.ls.entertainment.puzzleidol.ui.common.rewardCoins
import com.ls.entertainment.puzzleidol.ui.common.clock
import com.ls.entertainment.puzzleidol.ui.common.CoinCounter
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
        val counter = CoinCounter { binding.coinChip.coinText.text = it.toString() }
        // Counts only while this screen is in front: not behind an ad, another app or the lock.
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                while (true) {
                    delay(1_000)
                    viewModel.tick()
                }
            }
        }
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
            binding.time.text = clock(game?.seconds ?: 0)
            if (game != null) counter.set(game.coins)
            val missing = game?.missingCoins ?: 0
            // Stays tappable without coins, so a tap can explain why instead of doing nothing.
            binding.hintButton.isEnabled = game?.canHint == true || missing > 0
            binding.hintButton.setBackgroundResource(
                if (missing > 0) R.drawable.bg_button_disabled else R.drawable.bg_button_orange
            )
            binding.hintButton.setOnClickListener {
                if (missing > 0 && game != null && ads.limits.enabled && game.adRewards < ads.limits.rewardedPerDay) {
                    offerAd(binding, counter, missing)
                } else if (missing > 0) {
                    Snackbar.make(
                        binding.root,
                        resources.getQuantityString(R.plurals.hint_missing_coins, missing, missing),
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
                    GameFragmentDirections.actionGameToComplete(
                        args.pictureId, args.difficulty, earned, game.seconds, game.moves,
                    )
                )
            }
        }
    }

    private fun offerAd(binding: FragmentGameBinding, counter: CoinCounter, missing: Int) {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(resources.getQuantityString(R.plurals.hint_missing_title, missing, missing))
            .setMessage(R.string.ad_reward_text)
            .setPositiveButton(resources.getQuantityString(R.plurals.ad_watch_for_coins, AD_REWARD, AD_REWARD)) { _, _ ->
                watchRewardedAd(ads, binding.root) {
                    rewardCoins(binding.root, binding.coinChip.root, counter, AD_REWARD)
                    viewModel.adWatched(ads.limits.rewardedPerDay)
                }
            }
            .setNegativeButton(R.string.close, null)
            .show()
    }

    override fun onPause() {
        viewModel.pause()
        super.onPause()
    }
}

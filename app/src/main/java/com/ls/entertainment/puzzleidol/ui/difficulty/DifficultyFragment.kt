package com.ls.entertainment.puzzleidol.ui.difficulty

import android.os.Bundle
import android.view.View
import android.view.animation.DecelerateInterpolator
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import com.ls.entertainment.puzzleidol.ui.common.loadPicture
import com.ls.entertainment.puzzleidol.R
import com.ls.entertainment.puzzleidol.data.model.Difficulty
import com.ls.entertainment.puzzleidol.databinding.FragmentDifficultyBinding
import com.ls.entertainment.puzzleidol.ui.common.UiState
import com.ls.entertainment.puzzleidol.ui.common.applySystemBarsPadding
import com.ls.entertainment.puzzleidol.ui.common.collectWhenStarted
import com.ls.entertainment.puzzleidol.ui.common.contentReady
import com.ls.entertainment.puzzleidol.ui.common.navigateSafely
import com.ls.entertainment.puzzleidol.ui.common.waitForContent
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class DifficultyFragment : Fragment(R.layout.fragment_difficulty) {
    private val args: DifficultyFragmentArgs by navArgs()
    private val viewModel: DifficultyViewModel by viewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val binding = FragmentDifficultyBinding.bind(view)
        binding.root.applySystemBarsPadding()
        waitForContent()
        binding.backButton.setOnClickListener { findNavController().navigateUp() }

        if (savedInstanceState == null) {
            binding.sheet.translationY = resources.displayMetrics.heightPixels / 2f
            binding.sheet.animate().translationY(0f).setStartDelay(100).setDuration(400)
                .setInterpolator(DecelerateInterpolator())
        }

        val buttons = mapOf(
            binding.easyButton to Difficulty.EASY,
            binding.mediumButton to Difficulty.MEDIUM,
            binding.hardButton to Difficulty.HARD,
        )
        buttons.forEach { (button, difficulty) ->
            button.isEnabled = false
            button.setOnClickListener {
                play(difficulty)
            }
        }

        collectWhenStarted(viewModel.uiState) { state ->
            binding.error.isVisible = state is UiState.Error
            val data = (state as? UiState.Success)?.data
            if (data == null) {
                buttons.keys.forEach { it.isEnabled = false }
                binding.picture.setImageDrawable(null)
                return@collectWhenStarted
            }
            binding.picture.loadPicture(data.imageUrl) { contentReady() }
            binding.easyButton.isEnabled = true
            binding.mediumButton.isEnabled = true
            // Stays tappable while locked, so a tap can explain why instead of doing nothing.
            binding.hardButton.isEnabled = true
            binding.hardButton.setBackgroundResource(
                if (data.hardUnlocked) R.drawable.bg_button_orange else R.drawable.bg_button_disabled
            )
            binding.hardButton.setOnClickListener {
                if (data.hardUnlocked) {
                    play(Difficulty.HARD)
                } else {
                    Snackbar.make(
                        binding.root,
                        resources.getQuantityString(R.plurals.hard_locked_hint, data.picturesToHard, data.picturesToHard),
                        Snackbar.LENGTH_LONG,
                    ).setAnchorView(binding.sheet).show()
                }
            }
            // A finished level pays no coins again, so it must not promise any.
            binding.easyButton.setText(
                when {
                    Difficulty.EASY in data.done -> R.string.difficulty_easy_done
                    data.custom -> R.string.difficulty_easy_free
                    else -> R.string.difficulty_easy
                }
            )
            binding.mediumButton.setText(
                when {
                    Difficulty.MEDIUM in data.done -> R.string.difficulty_medium_done
                    data.custom -> R.string.difficulty_medium_free
                    else -> R.string.difficulty_medium
                }
            )
            binding.hardButton.setText(
                when {
                    Difficulty.HARD in data.done -> R.string.difficulty_hard_done
                    data.hardUnlocked && data.custom -> R.string.difficulty_hard_free
                    data.hardUnlocked -> R.string.difficulty_hard
                    else -> R.string.difficulty_hard_locked
                }
            )
            binding.stars.contentDescription = getString(R.string.stars_format, data.done.size)
            listOf(binding.star1, binding.star2, binding.star3).forEachIndexed { index, star ->
                star.setImageResource(
                    if (index < data.done.size) R.drawable.ic_star else R.drawable.ic_star_off
                )
            }
        }
    }

    private fun play(difficulty: Difficulty) = navigateSafely(
        DifficultyFragmentDirections.actionDifficultyToGame(args.pictureId, difficulty)
    )
}

package com.ls.entertainment.puzzleidol.ui.complete

import com.ls.entertainment.puzzleidol.ui.common.clock
import javax.inject.Inject
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.ls.entertainment.puzzleidol.data.model.isCustom
import com.ls.entertainment.puzzleidol.ads.AdsManager
import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import com.ls.entertainment.puzzleidol.R
import com.ls.entertainment.puzzleidol.databinding.FragmentCompleteBinding
import com.ls.entertainment.puzzleidol.ui.common.UiState
import com.ls.entertainment.puzzleidol.ui.common.applySystemBarsPadding
import com.ls.entertainment.puzzleidol.ui.common.collectWhenStarted
import com.ls.entertainment.puzzleidol.ui.common.contentReady
import com.ls.entertainment.puzzleidol.ui.common.loadPicture
import com.ls.entertainment.puzzleidol.ui.common.navigateSafely
import com.ls.entertainment.puzzleidol.ui.common.popIn
import com.ls.entertainment.puzzleidol.ui.common.waitForContent
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class CompleteFragment : Fragment(R.layout.fragment_complete) {
    private val args: CompleteFragmentArgs by navArgs()
    private val viewModel: CompleteViewModel by viewModels()
    private var celebrated = false
    private var leaving = false
    @Inject lateinit var ads: AdsManager

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val binding = FragmentCompleteBinding.bind(view)
        binding.root.applySystemBarsPadding()
        waitForContent()
        binding.time.text = clock(args.seconds)
        binding.moves.text = resources.getQuantityString(R.plurals.moves_count, args.moves, args.moves)
        binding.earned.isVisible = args.earned > 0
        fun showEarned() {
            val earned = args.earned * if (viewModel.doubled) 2 else 1
            binding.earned.text = resources.getQuantityString(R.plurals.earned_coins, earned, earned)
            binding.doubleButton.isVisible =
                args.earned > 0 && !viewModel.doubled && ads.hasRewardedInterstitial()
        }
        showEarned()
        // The reward is announced first and can be refused, as the format requires.
        binding.doubleButton.setOnClickListener {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.double_coins)
                .setMessage(resources.getQuantityString(R.plurals.double_coins_text, args.earned, args.earned))
                .setPositiveButton(R.string.ad_watch) { _, _ ->
                    ads.rewardedInterstitial(requireActivity()) {
                        viewModel.doubleCoins(args.earned)
                        if (this.view != null) showEarned()
                    }
                }
                .setNegativeButton(R.string.ad_skip, null)
                .show()
        }
        leaving = false
        binding.nextButton.isEnabled = false
        // Coming back from the wallpaper viewer must not celebrate again.
        if (savedInstanceState == null && !celebrated) {
            celebrated = true
            binding.picture.popIn(from = 0.7f, delay = 150)
            listOf(binding.star1, binding.star2, binding.star3).forEachIndexed { index, star ->
                star.popIn(from = 0.1f, delay = 350 + 150L * index)
            }
            binding.confetti.burst()
        }
        binding.wallpaperButton.setOnClickListener {
            navigateSafely(CompleteFragmentDirections.actionCompleteToPicture(args.pictureId))
        }
        // Leaving the win screen is the natural break; own pictures may hold anything, so no ad there.
        fun leave(go: () -> Unit) {
            if (leaving) return
            leaving = true
            val done = {
                leaving = false
                go()
            }
            if (isCustom(args.pictureId)) done() else ads.interstitial(requireActivity(), done)
        }
        binding.albumButton.setOnClickListener {
            leave { navigateSafely(CompleteFragmentDirections.actionCompleteToAlbum()) }
        }

        collectWhenStarted(viewModel.uiState) { state ->
            val data = (state as? UiState.Success)?.data
            if (data == null) {
                binding.nextButton.isEnabled = state is UiState.Error
                binding.nextButton.setText(R.string.back_home)
                binding.nextButton.setOnClickListener {
                    findNavController().popBackStack(R.id.homeFragment, false)
                }
                return@collectWhenStarted
            }
            binding.picture.loadPicture(data.imageUrl) { contentReady() }
            binding.title.text = data.title
            binding.story.text = data.story
            binding.stars.contentDescription = getString(R.string.stars_format, data.stars)
            listOf(binding.star1, binding.star2, binding.star3).forEachIndexed { index, star ->
                star.setImageResource(
                    if (index < data.stars) R.drawable.ic_star else R.drawable.ic_star_off
                )
            }
            val next = data.nextPictureId
            binding.nextButton.isEnabled = true
            binding.nextButton.setText(
                if (next == null) R.string.back_to_collection else R.string.next_picture
            )
            binding.nextButton.setOnClickListener {
                leave {
                    navigateSafely(
                        if (next == null) {
                            CompleteFragmentDirections.actionCompleteToCollection(data.collectionId)
                        } else {
                            CompleteFragmentDirections.actionCompleteToDifficulty(next)
                        }
                    )
                }
            }
        }
    }
}

package com.ls.entertainment.puzzleidol.ui.home

import kotlinx.coroutines.job
import com.google.android.material.snackbar.Snackbar
import androidx.lifecycle.withResumed
import androidx.appcompat.app.AlertDialog
import com.ls.entertainment.puzzleidol.data.model.AD_REWARD
import javax.inject.Inject
import androidx.core.view.isVisible
import androidx.recyclerview.widget.GridLayoutManager
import com.ls.entertainment.puzzleidol.data.model.isCustom
import com.ls.entertainment.puzzleidol.ads.AdsManager
import androidx.recyclerview.widget.ConcatAdapter
import android.os.Bundle
import android.view.View
import android.widget.FrameLayout
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.ls.entertainment.puzzleidol.ui.common.loadPicture
import com.ls.entertainment.puzzleidol.R
import com.ls.entertainment.puzzleidol.databinding.FragmentHomeBinding
import com.ls.entertainment.puzzleidol.ui.common.UiState
import com.ls.entertainment.puzzleidol.ui.common.applySystemBarsPadding
import com.ls.entertainment.puzzleidol.ui.common.collectWhenStarted
import com.ls.entertainment.puzzleidol.ui.common.contentReady
import com.ls.entertainment.puzzleidol.ui.common.navigateSafely
import com.ls.entertainment.puzzleidol.ui.common.pulse
import com.ls.entertainment.puzzleidol.ui.common.runUntilCancelled
import com.ls.entertainment.puzzleidol.ui.common.waitForContent
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class HomeFragment : Fragment(R.layout.fragment_home) {
    private val viewModel: HomeViewModel by viewModels()
    @Inject lateinit var ads: AdsManager

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val binding = FragmentHomeBinding.bind(view)
        binding.root.applySystemBarsPadding()
        waitForContent()

        var coins = 0
        var adRewards = 0
        val adapter = CollectionCardAdapter { card ->
            if (card.locked) confirmUnlock(card, coins, adRewards, binding.root)
            else navigateSafely(HomeFragmentDirections.actionHomeToCollection(card.id))
        }
        val create = CreateCardAdapter { navigateSafely(HomeFragmentDirections.actionHomeToImport()) }
        val slot = FrameLayout(requireContext())
        val native = NativeAdAdapter(slot)
        var adAsked = false
        val grid = ConcatAdapter(adapter, create, native)
        binding.collectionList.adapter = grid
        (binding.collectionList.layoutManager as GridLayoutManager).spanSizeLookup =
            object : GridLayoutManager.SpanSizeLookup() {
                override fun getSpanSize(position: Int) =
                    if (native.visible && position == grid.itemCount - 1) 2 else 1
            }
        binding.privacyButton.setOnClickListener { ads.showPrivacyOptions(requireActivity()) }
        collectWhenStarted(ads.privacyOptionsRequired) { binding.privacyButton.isVisible = it }
        binding.albumButton.setOnClickListener {
            navigateSafely(HomeFragmentDirections.actionHomeToAlbum())
        }
        binding.streakChip.root.setOnClickListener {
            navigateSafely(HomeFragmentDirections.actionHomeToStreak())
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { binding.dailyButton.pulse(1.08f).runUntilCancelled() }
                launch { binding.streakChip.flame.pulse(1.3f).runUntilCancelled() }
            }
        }

        collectWhenStarted(viewModel.uiState) { state ->
            val data = (state as? UiState.Success)?.data ?: return@collectWhenStarted
            coins = data.coins
            adRewards = data.adRewards
            binding.dailyButton.setText(if (data.dailyBonus) R.string.play_bonus else R.string.play)
            binding.coinChip.coinText.text = data.coins.toString()
            binding.streakChip.streakText.text = getString(R.string.streak_days, data.streakDays)
            adapter.submitList(data.collections) { contentReady() }
            // Covers of own collections may hold anything, so then no ad beside them.
            native.allowed = data.collections.none { isCustom(it.id) }
            if (native.allowed && !adAsked) {
                adAsked = true
                ads.native(slot, viewLifecycleOwner)
            }
            val daily = data.daily
            binding.dailyCard.visibility = if (daily == null) View.GONE else View.VISIBLE
            if (daily != null) {
                binding.dailyTitle.text = daily.title
                binding.dailyImage.loadPicture(daily.thumbUrl)
                binding.dailyButton.setOnClickListener {
                    navigateSafely(HomeFragmentDirections.actionHomeToDifficulty(daily.id))
                }
            }
        }
    }

    private fun confirmUnlock(card: CollectionCard, coins: Int, adRewards: Int, root: View) {
        val dialog = MaterialAlertDialogBuilder(requireContext()).setTitle(card.title)
        if (coins >= card.unlockPrice) {
            dialog.setMessage(getString(R.string.unlock_question, card.unlockPrice))
                .setPositiveButton(R.string.unlock) { _, _ -> viewModel.unlock(card.id, card.unlockPrice) }
                .setNegativeButton(R.string.cancel, null)
        } else {
            dialog.setMessage(getString(R.string.unlock_missing, card.unlockPrice - coins))
            if (ads.limits.enabled && adRewards < ads.limits.rewardedPerDay) {
                dialog.setPositiveButton(getString(R.string.ad_watch_for_coins, AD_REWARD)) { _, _ -> watchAd(root) }
                    .setNegativeButton(R.string.close, null)
            } else {
                dialog.setPositiveButton(R.string.close, null)
            }
        }
        dialog.show()
    }

    /** Shows the rewarded ad, behind a progress dialog for as long as it is still loading. */
    private fun watchAd(root: View) {
        fun say(message: String) = Snackbar.make(root, message, Snackbar.LENGTH_LONG).show()
        // Leaving while it loads must not be greeted by an app open ad on top of this one.
        ads.skipNextAppOpen()
        val owner = viewLifecycleOwner
        owner.lifecycleScope.launch {
            var loading: AlertDialog? = null
            val job = coroutineContext.job
            val available = try {
                if (!ads.hasRewarded()) {
                    loading = MaterialAlertDialogBuilder(requireContext())
                        .setView(R.layout.dialog_ad_loading)
                        .setNegativeButton(R.string.cancel) { _, _ -> job.cancel() }
                        .setOnCancelListener { job.cancel() }
                        .show()
                }
                ads.awaitRewarded()
            } finally {
                loading?.dismiss()
            }
            if (!available) {
                say(getString(R.string.ad_unavailable))
                return@launch
            }
            // Never over another app: wait until this screen is in front again.
            owner.lifecycle.withResumed {
                ads.rewarded(requireActivity()) {
                    viewModel.adWatched(ads.limits.rewardedPerDay)
                    if (view != null) say(getString(R.string.ad_rewarded, AD_REWARD))
                }
            }
        }
    }
}

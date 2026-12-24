package com.ls.entertainment.puzzleidol.ui.home

import android.view.ViewGroup
import com.ls.entertainment.puzzleidol.ui.common.watchRewardedAd
import com.ls.entertainment.puzzleidol.ui.common.rewardCoins
import com.ls.entertainment.puzzleidol.ui.common.CoinCounter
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
import androidx.fragment.app.setFragmentResultListener
import com.ls.entertainment.puzzleidol.ui.streak.StreakDialogFragment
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
        val counter = CoinCounter { binding.coinChip.coinText.text = it.toString() }
        var adRewards = 0
        setFragmentResultListener(StreakDialogFragment.CLAIMED) { key, result ->
            rewardCoins(binding.root as ViewGroup, binding.coinChip.root, counter, result.getInt(key))
        }
        val adapter = CollectionCardAdapter { card ->
            if (card.locked) {
                confirmUnlock(card, coins, adRewards) {
                    watchRewardedAd(ads, binding.root) {
                        rewardCoins(binding.root as ViewGroup, binding.coinChip.root, counter, AD_REWARD)
                        viewModel.adWatched(ads.limits.rewardedPerDay)
                    }
                }
            }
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
            counter.set(data.coins)
            binding.streakChip.streakText.text = resources.getQuantityString(R.plurals.streak_days, data.streakDays, data.streakDays)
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

    private fun confirmUnlock(card: CollectionCard, coins: Int, adRewards: Int, watch: () -> Unit) {
        val dialog = MaterialAlertDialogBuilder(requireContext()).setTitle(card.title)
        if (coins >= card.unlockPrice) {
            dialog.setMessage(resources.getQuantityString(R.plurals.unlock_question, card.unlockPrice, card.unlockPrice))
                .setPositiveButton(R.string.unlock) { _, _ -> viewModel.unlock(card.id, card.unlockPrice) }
                .setNegativeButton(R.string.cancel, null)
        } else {
            dialog.setMessage(resources.getQuantityString(R.plurals.unlock_missing, card.unlockPrice - coins, card.unlockPrice - coins))
            if (ads.limits.enabled && adRewards < ads.limits.rewardedPerDay) {
                dialog.setPositiveButton(resources.getQuantityString(R.plurals.ad_watch_for_coins, AD_REWARD, AD_REWARD)) { _, _ -> watch() }
                    .setNegativeButton(R.string.close, null)
            } else {
                dialog.setPositiveButton(R.string.close, null)
            }
        }
        dialog.show()
    }
}

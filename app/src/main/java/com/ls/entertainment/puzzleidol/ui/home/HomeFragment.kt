package com.ls.entertainment.puzzleidol.ui.home

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.ls.entertainment.puzzleidol.ui.common.loadPicture
import com.ls.entertainment.puzzleidol.R
import com.ls.entertainment.puzzleidol.databinding.FragmentHomeBinding
import com.ls.entertainment.puzzleidol.ui.common.UiState
import com.ls.entertainment.puzzleidol.ui.common.applySystemBarsPadding
import com.ls.entertainment.puzzleidol.ui.common.collectWhenStarted
import com.ls.entertainment.puzzleidol.ui.common.navigateSafely
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class HomeFragment : Fragment(R.layout.fragment_home) {
    private val viewModel: HomeViewModel by viewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val binding = FragmentHomeBinding.bind(view)
        binding.root.applySystemBarsPadding()

        val adapter = CollectionCardAdapter { card ->
            navigateSafely(HomeFragmentDirections.actionHomeToCollection(card.id))
        }
        binding.collectionList.adapter = adapter
        binding.albumButton.setOnClickListener {
            navigateSafely(HomeFragmentDirections.actionHomeToAlbum())
        }
        binding.streakChip.root.setOnClickListener {
            navigateSafely(HomeFragmentDirections.actionHomeToStreak())
        }

        collectWhenStarted(viewModel.uiState) { state ->
            val data = (state as? UiState.Success)?.data ?: return@collectWhenStarted
            binding.coinChip.coinText.text = data.coins.toString()
            binding.streakChip.streakText.text = getString(R.string.streak_days, data.streakDays)
            adapter.submitList(data.collections)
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
}

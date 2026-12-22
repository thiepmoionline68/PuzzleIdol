package com.ls.entertainment.puzzleidol.ui.home

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import com.ls.entertainment.puzzleidol.R
import com.ls.entertainment.puzzleidol.databinding.FragmentHomeBinding
import com.ls.entertainment.puzzleidol.ui.common.applySystemBarsPadding
import com.ls.entertainment.puzzleidol.ui.common.navigateSafely

class HomeFragment : Fragment(R.layout.fragment_home) {
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val binding = FragmentHomeBinding.bind(view)
        binding.root.applySystemBarsPadding()
        binding.collectionButton.setOnClickListener {
            navigateSafely(HomeFragmentDirections.actionHomeToCollection("vietnam"))
        }
        binding.dailyButton.setOnClickListener {
            navigateSafely(HomeFragmentDirections.actionHomeToDifficulty("vietnam_01"))
        }
        binding.albumButton.setOnClickListener {
            navigateSafely(HomeFragmentDirections.actionHomeToAlbum())
        }
        binding.streakButton.setOnClickListener {
            navigateSafely(HomeFragmentDirections.actionHomeToStreak())
        }
    }
}

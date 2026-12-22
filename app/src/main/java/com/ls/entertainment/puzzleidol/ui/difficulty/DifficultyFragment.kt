package com.ls.entertainment.puzzleidol.ui.difficulty

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import com.ls.entertainment.puzzleidol.R
import com.ls.entertainment.puzzleidol.data.model.Difficulty
import com.ls.entertainment.puzzleidol.databinding.FragmentDifficultyBinding
import com.ls.entertainment.puzzleidol.ui.common.applySystemBarsPadding
import com.ls.entertainment.puzzleidol.ui.common.navigateSafely

class DifficultyFragment : Fragment(R.layout.fragment_difficulty) {
    private val args: DifficultyFragmentArgs by navArgs()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val binding = FragmentDifficultyBinding.bind(view)
        binding.root.applySystemBarsPadding()
        binding.backButton.setOnClickListener { findNavController().navigateUp() }
        binding.easyButton.setOnClickListener {
            navigateSafely(
                DifficultyFragmentDirections.actionDifficultyToGame(args.pictureId, Difficulty.EASY)
            )
        }
    }
}

package com.ls.entertainment.puzzleidol.ui.game

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import com.ls.entertainment.puzzleidol.R
import com.ls.entertainment.puzzleidol.databinding.FragmentGameBinding
import com.ls.entertainment.puzzleidol.ui.common.applySystemBarsPadding
import com.ls.entertainment.puzzleidol.ui.common.navigateSafely

class GameFragment : Fragment(R.layout.fragment_game) {
    private val args: GameFragmentArgs by navArgs()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val binding = FragmentGameBinding.bind(view)
        binding.root.applySystemBarsPadding()
        binding.backButton.setOnClickListener { findNavController().navigateUp() }
        binding.finishButton.setOnClickListener {
            navigateSafely(
                GameFragmentDirections.actionGameToComplete(args.pictureId, args.difficulty)
            )
        }
    }
}

package com.ls.entertainment.puzzleidol.ui.complete

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.navArgs
import com.ls.entertainment.puzzleidol.R
import com.ls.entertainment.puzzleidol.databinding.FragmentCompleteBinding
import com.ls.entertainment.puzzleidol.ui.common.applySystemBarsPadding
import com.ls.entertainment.puzzleidol.ui.common.navigateSafely

class CompleteFragment : Fragment(R.layout.fragment_complete) {
    private val args: CompleteFragmentArgs by navArgs()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val binding = FragmentCompleteBinding.bind(view)
        binding.root.applySystemBarsPadding()
        binding.nextButton.setOnClickListener {
            navigateSafely(CompleteFragmentDirections.actionCompleteToDifficulty(args.pictureId))
        }
        binding.albumButton.setOnClickListener {
            navigateSafely(CompleteFragmentDirections.actionCompleteToAlbum())
        }
    }
}

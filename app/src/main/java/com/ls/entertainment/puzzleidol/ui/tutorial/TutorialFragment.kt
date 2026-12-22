package com.ls.entertainment.puzzleidol.ui.tutorial

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import com.ls.entertainment.puzzleidol.R
import com.ls.entertainment.puzzleidol.databinding.FragmentTutorialBinding
import com.ls.entertainment.puzzleidol.ui.common.applySystemBarsPadding
import com.ls.entertainment.puzzleidol.ui.common.navigateSafely
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class TutorialFragment : Fragment(R.layout.fragment_tutorial) {
    private val viewModel: TutorialViewModel by viewModels()

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val binding = FragmentTutorialBinding.bind(view)
        binding.root.applySystemBarsPadding()
        binding.startButton.setOnClickListener {
            viewModel.finish()
            navigateSafely(TutorialFragmentDirections.actionTutorialToHome())
        }
    }
}

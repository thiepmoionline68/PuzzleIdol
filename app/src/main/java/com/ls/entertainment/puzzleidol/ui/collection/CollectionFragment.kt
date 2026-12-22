package com.ls.entertainment.puzzleidol.ui.collection

import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.ls.entertainment.puzzleidol.R
import com.ls.entertainment.puzzleidol.databinding.FragmentCollectionBinding
import com.ls.entertainment.puzzleidol.ui.common.applySystemBarsPadding
import com.ls.entertainment.puzzleidol.ui.common.navigateSafely

class CollectionFragment : Fragment(R.layout.fragment_collection) {
    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val binding = FragmentCollectionBinding.bind(view)
        binding.root.applySystemBarsPadding()
        binding.backButton.setOnClickListener { findNavController().navigateUp() }
        binding.pictureButton.setOnClickListener {
            navigateSafely(CollectionFragmentDirections.actionCollectionToDifficulty("vietnam_01"))
        }
    }
}

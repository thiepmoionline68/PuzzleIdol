package com.ls.entertainment.puzzleidol.ui.tutorial

import android.graphics.Bitmap
import android.os.Bundle
import android.view.View
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.ls.entertainment.puzzleidol.R
import com.ls.entertainment.puzzleidol.databinding.FragmentTutorialBinding
import com.ls.entertainment.puzzleidol.game.PuzzleBoard
import com.ls.entertainment.puzzleidol.ui.common.applySystemBarsPadding
import com.ls.entertainment.puzzleidol.ui.common.navigateSafely
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

private const val SWAP_MILLIS = 700L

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
        binding.puzzle.isEnabled = false
        binding.puzzle.slideMillis = SWAP_MILLIS
        viewLifecycleOwner.lifecycleScope.launch {
            val picture = viewModel.picture.filterNotNull().first()
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) { demo(binding, picture) }
        }
    }

    /** Shows a finger dragging a piece onto the one below it, over and over. */
    private suspend fun demo(binding: FragmentTutorialBinding, picture: Bitmap) {
        // Pieces 2 and 5, in the right column, are swapped.
        val mixed = PuzzleBoard(3, 4, listOf(0, 1, 5, 3, 4, 2, 6, 7, 8, 9, 10, 11))
        val solved = PuzzleBoard(3, 4, mixed.tiles.sorted())
        val finger = binding.finger
        while (true) {
            binding.puzzle.show(picture, mixed)
            delay(900)
            finger.x = binding.puzzle.x + binding.puzzle.width * 5 / 6f - finger.width / 2f
            finger.y = binding.puzzle.y + binding.puzzle.height / 8f - finger.height / 2f
            finger.animate().alpha(1f).setDuration(200)
            delay(500)
            finger.animate().translationYBy(binding.puzzle.height / 4f).setDuration(SWAP_MILLIS)
            binding.puzzle.show(picture, solved)
            delay(SWAP_MILLIS)
            finger.animate().alpha(0f).setDuration(200)
            delay(1_600)
        }
    }
}

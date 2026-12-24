package com.ls.entertainment.puzzleidol.ui.collection

import javax.inject.Inject
import androidx.navigation.fragment.navArgs
import com.ls.entertainment.puzzleidol.data.model.isCustom
import com.ls.entertainment.puzzleidol.ads.AdsManager
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import android.animation.AnimatorInflater
import android.os.Bundle
import android.view.View
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import com.ls.entertainment.puzzleidol.R
import com.ls.entertainment.puzzleidol.data.model.CHEST_REWARD
import com.ls.entertainment.puzzleidol.databinding.FragmentCollectionBinding
import com.ls.entertainment.puzzleidol.ui.common.PictureCardAdapter
import com.ls.entertainment.puzzleidol.ui.common.UiState
import com.ls.entertainment.puzzleidol.ui.common.applySystemBarsPadding
import com.ls.entertainment.puzzleidol.ui.common.collectWhenStarted
import com.ls.entertainment.puzzleidol.ui.common.contentReady
import com.ls.entertainment.puzzleidol.ui.common.navigateSafely
import com.ls.entertainment.puzzleidol.ui.common.runUntilCancelled
import com.ls.entertainment.puzzleidol.ui.common.waitForContent
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@AndroidEntryPoint
class CollectionFragment : Fragment(R.layout.fragment_collection) {
    private val viewModel: CollectionViewModel by viewModels()
    private val args: CollectionFragmentArgs by navArgs()
    @Inject lateinit var ads: AdsManager

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val binding = FragmentCollectionBinding.bind(view)
        binding.root.applySystemBarsPadding()
        waitForContent()
        binding.backButton.setOnClickListener { findNavController().navigateUp() }
        binding.deleteButton.setOnClickListener {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle(binding.title.text)
                .setMessage(R.string.delete_question)
                .setPositiveButton(R.string.delete) { _, _ ->
                    viewModel.delete()
                    findNavController().popBackStack(R.id.homeFragment, false)
                }
                .setNegativeButton(R.string.cancel, null)
                .show()
        }

        val adapter = PictureCardAdapter { picture ->
            navigateSafely(CollectionFragmentDirections.actionCollectionToDifficulty(picture.id))
        }
        binding.pictureList.adapter = adapter
        if (!isCustom(args.collectionId)) ads.banner(binding.adSlot, viewLifecycleOwner)

        val shake = AnimatorInflater.loadAnimator(requireContext(), R.animator.chest_shake)
        shake.setTarget(binding.chest)
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState
                    .map { (it as? UiState.Success)?.data?.chest == ChestState.READY }
                    .distinctUntilChanged()
                    .collectLatest { ready ->
                        binding.chest.rotation = 0f
                        binding.chest.scaleX = 1f
                        binding.chest.scaleY = 1f
                        if (ready) shake.runUntilCancelled()
                    }
            }
        }

        collectWhenStarted(viewModel.uiState) { state ->
            binding.error.isVisible = state is UiState.Error
            val data = (state as? UiState.Success)?.data ?: return@collectWhenStarted
            binding.title.text = data.title
            binding.progress.max = data.pictures.size
            binding.progress.progress = data.done
            val total = data.pictures.size
            binding.progressText.text = when (data.chest) {
                ChestState.NONE -> getString(R.string.own_progress, data.done, total)
                ChestState.LOCKED -> getString(R.string.chest_locked, data.done, total, CHEST_REWARD)
                ChestState.READY -> resources.getQuantityString(R.plurals.chest_ready, CHEST_REWARD, CHEST_REWARD)
                ChestState.OPENED -> getString(R.string.chest_opened, data.done, total)
            }
            binding.chest.isVisible = data.chest != ChestState.NONE
            binding.deleteButton.isVisible = data.chest == ChestState.NONE
            binding.chest.alpha = if (data.chest == ChestState.OPENED) 0.4f else 1f
            binding.chest.setOnClickListener {
                val message = when (data.chest) {
                    ChestState.NONE -> return@setOnClickListener
                    ChestState.LOCKED -> resources.getQuantityString(R.plurals.chest_missing, total - data.done, total - data.done, CHEST_REWARD)
                    ChestState.READY -> resources.getQuantityString(R.plurals.chest_reward, CHEST_REWARD, CHEST_REWARD)
                    ChestState.OPENED -> getString(R.string.chest_done)
                }
                viewModel.openChest()
                Snackbar.make(binding.root, message, Snackbar.LENGTH_LONG).show()
            }
            adapter.submitList(data.pictures) { contentReady() }
        }
    }
}

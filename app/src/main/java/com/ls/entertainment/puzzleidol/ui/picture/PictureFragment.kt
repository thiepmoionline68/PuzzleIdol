package com.ls.entertainment.puzzleidol.ui.picture

import javax.inject.Inject
import com.ls.entertainment.puzzleidol.ads.AdsManager
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.util.DisplayMetrics
import android.view.View
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.view.isInvisible
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import com.ls.entertainment.puzzleidol.R
import com.ls.entertainment.puzzleidol.data.wallpaper.WallpaperTarget
import com.ls.entertainment.puzzleidol.databinding.FragmentPictureBinding
import com.ls.entertainment.puzzleidol.ui.common.applySystemBarsPadding
import com.ls.entertainment.puzzleidol.ui.common.collectWhenStarted
import com.ls.entertainment.puzzleidol.ui.common.navigateSafely
import dagger.hilt.android.AndroidEntryPoint

/** A finished picture: set it as the wallpaper, or play it again. */
@AndroidEntryPoint
class PictureFragment : Fragment(R.layout.fragment_picture) {
    private val args: PictureFragmentArgs by navArgs()
    private val viewModel: PictureViewModel by viewModels()
    @Inject lateinit var ads: AdsManager

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val binding = FragmentPictureBinding.bind(view)
        binding.root.applySystemBarsPadding()

        // The whole screen, bars included: a wallpaper goes behind them.
        val screen = DisplayMetrics()
        @Suppress("DEPRECATION")
        requireActivity().windowManager.defaultDisplay.getRealMetrics(screen)
        binding.crop.updateLayoutParams<ConstraintLayout.LayoutParams> {
            dimensionRatio = "${screen.widthPixels}:${screen.heightPixels}"
        }
        binding.crop.onMoved = { viewModel.position = it }

        binding.backButton.setOnClickListener { findNavController().navigateUp() }
        binding.retryButton.setOnClickListener { viewModel.load() }
        binding.replayButton.setOnClickListener {
            navigateSafely(PictureFragmentDirections.actionPictureToDifficulty(args.pictureId))
        }
        binding.setButton.setOnClickListener {
            val targets = listOf(
                R.string.wallpaper_home to WallpaperTarget.HOME,
                R.string.wallpaper_lock to WallpaperTarget.LOCK,
                R.string.wallpaper_both to WallpaperTarget.BOTH,
            )
            MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.set_wallpaper_title)
                .setItems(targets.map { getString(it.first) }.toTypedArray()) { _, which ->
                    viewModel.set(targets[which].second, screen.widthPixels, screen.heightPixels)
                }
                .setNegativeButton(R.string.cancel, null)
                .show()
        }

        collectWhenStarted(viewModel.uiState) { state ->
            binding.crop.show(state.image, viewModel.position)
            binding.loading.isVisible = state.image == null && !state.failed
            binding.errorPanel.isVisible = state.failed
            binding.setButton.isInvisible = !state.allowed
            binding.setButton.isEnabled = state.image != null && !state.setting
            binding.hint.setText(
                if (state.allowed) R.string.wallpaper_drag else R.string.wallpaper_forbidden
            )
            val done = state.done ?: return@collectWhenStarted
            if (state.covered) {
                explainCoveredLockScreen()
            } else {
                Snackbar.make(
                    binding.root,
                    if (done) R.string.wallpaper_done else R.string.wallpaper_failed,
                    Snackbar.LENGTH_LONG,
                ).setAnchorView(binding.setButton).show()
            }
            viewModel.doneShown()
        }
    }

    private fun explainCoveredLockScreen() {
        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.lock_covered_title)
            .setMessage(R.string.lock_covered_text)
            .setPositiveButton(R.string.open_settings) { _, _ -> openCarouselSettings() }
            .setNegativeButton(R.string.close, null)
            .show()
    }

    private fun openCarouselSettings() {
        ads.skipNextAppOpen()
        val carousel = Intent("com.miui.android.fashiongallery.setting.SETTING")
            .setPackage("com.miui.android.fashiongallery")
        try {
            startActivity(carousel)
        } catch (_: Exception) {
            startActivity(Intent(Settings.ACTION_SETTINGS))
        }
    }
}

package com.ls.entertainment.puzzleidol.ui.album

import javax.inject.Inject
import com.ls.entertainment.puzzleidol.data.model.isCustom
import com.ls.entertainment.puzzleidol.ads.AdsManager
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import com.ls.entertainment.puzzleidol.R
import com.ls.entertainment.puzzleidol.databinding.FragmentAlbumBinding
import com.ls.entertainment.puzzleidol.databinding.ItemBadgeBinding
import com.ls.entertainment.puzzleidol.ui.common.PictureCardAdapter
import com.ls.entertainment.puzzleidol.ui.common.UiState
import com.ls.entertainment.puzzleidol.ui.common.applySystemBarsPadding
import com.ls.entertainment.puzzleidol.ui.common.collectWhenStarted
import com.ls.entertainment.puzzleidol.ui.common.contentReady
import com.ls.entertainment.puzzleidol.ui.common.loadPicture
import com.ls.entertainment.puzzleidol.ui.common.navigateSafely
import com.ls.entertainment.puzzleidol.ui.common.waitForContent
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class AlbumFragment : Fragment(R.layout.fragment_album) {
    private val viewModel: AlbumViewModel by viewModels()
    @Inject lateinit var ads: AdsManager

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val binding = FragmentAlbumBinding.bind(view)
        binding.root.applySystemBarsPadding()
        waitForContent()
        binding.backButton.setOnClickListener { findNavController().navigateUp() }
        val adapter = PictureCardAdapter { picture ->
            navigateSafely(AlbumFragmentDirections.actionAlbumToPicture(picture.id))
        }
        binding.pictureList.adapter = adapter
        var bannerAsked = false

        collectWhenStarted(viewModel.uiState) { state ->
            val data = (state as? UiState.Success)?.data
            binding.emptyText.isVisible = state is UiState.Error || data?.pictures?.isEmpty() == true
            binding.emptyText.setText(
                if (state is UiState.Error) R.string.load_error else R.string.album_empty
            )
            if (data == null) return@collectWhenStarted
            binding.summary.text =
                if (data.earnedBadges == 0) resources.getQuantityString(R.plurals.album_no_badge, data.pictures.size, data.pictures.size)
                else getString(R.string.album_summary, data.pictures.size, data.earnedBadges)
            showBadges(binding.badges, data.badges)
            adapter.submitList(data.pictures) { contentReady() }
            // Own pictures may hold anything, so no ad beside them.
            if (!bannerAsked && data.pictures.none { isCustom(it.id) }) {
                bannerAsked = true
                ads.banner(binding.adSlot, viewLifecycleOwner)
            }
        }
    }

    private fun showBadges(row: ViewGroup, badges: List<Badge>) {
        row.removeAllViews()
        for (badge in badges) {
            val item = ItemBadgeBinding.inflate(layoutInflater, row, true)
            item.title.text = badge.title
            if (badge.earned) {
                item.image.scaleType = ImageView.ScaleType.CENTER_CROP
                item.image.loadPicture(badge.coverUrl)
            }
            item.root.contentDescription = getString(
                if (badge.earned) R.string.badge_earned else R.string.badge_locked,
                badge.title, badge.done, badge.total,
            )
        }
    }
}

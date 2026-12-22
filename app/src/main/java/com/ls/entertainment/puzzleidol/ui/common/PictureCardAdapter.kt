package com.ls.entertainment.puzzleidol.ui.common

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import coil3.load
import com.ls.entertainment.puzzleidol.R
import com.ls.entertainment.puzzleidol.databinding.ItemPictureCardBinding
import com.ls.entertainment.puzzleidol.ui.collection.PictureItem

class PictureCardAdapter(private val onClick: (PictureItem) -> Unit) :
    ListAdapter<PictureItem, PictureCardAdapter.Holder>(Diff) {

    class Holder(val binding: ItemPictureCardBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = Holder(
        ItemPictureCardBinding.inflate(LayoutInflater.from(parent.context), parent, false)
    )

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val item = getItem(position)
        with(holder.binding) {
            picture.load(item.imageUrl)
            root.contentDescription =
                item.title + ", " + root.context.getString(R.string.stars_format, item.stars)
            listOf(star1, star2, star3).forEachIndexed { index, star ->
                star.setImageResource(
                    if (index < item.stars) R.drawable.ic_star else R.drawable.ic_star_off
                )
            }
            root.setOnClickListener { onClick(item) }
        }
    }

    private object Diff : DiffUtil.ItemCallback<PictureItem>() {
        override fun areItemsTheSame(oldItem: PictureItem, newItem: PictureItem) = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: PictureItem, newItem: PictureItem) = oldItem == newItem
    }
}

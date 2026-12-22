package com.ls.entertainment.puzzleidol.ui.home

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.ls.entertainment.puzzleidol.ui.common.loadPicture
import androidx.core.view.isVisible
import com.ls.entertainment.puzzleidol.R
import com.ls.entertainment.puzzleidol.databinding.ItemCollectionCardBinding

class CollectionCardAdapter(private val onClick: (CollectionCard) -> Unit) :
    ListAdapter<CollectionCard, CollectionCardAdapter.Holder>(Diff) {

    class Holder(val binding: ItemCollectionCardBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = Holder(
        ItemCollectionCardBinding.inflate(LayoutInflater.from(parent.context), parent, false)
    )

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val item = getItem(position)
        with(holder.binding) {
            val locked = item.unlockPrice > 0
            title.text = item.title
            cover.loadPicture(item.coverUrl)
            lock.isVisible = locked
            price.text = item.unlockPrice.toString()
            progressRow.isVisible = !locked
            unlockHint.isVisible = locked
            progress.max = item.total
            progress.progress = item.done
            progressText.text =
                root.context.getString(R.string.progress_format, item.done, item.total)
            // Unlocking is not built yet: a locked card does nothing.
            root.isEnabled = !locked
            root.setOnClickListener { if (!locked) onClick(item) }
        }
    }

    private object Diff : DiffUtil.ItemCallback<CollectionCard>() {
        override fun areItemsTheSame(oldItem: CollectionCard, newItem: CollectionCard) = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: CollectionCard, newItem: CollectionCard) = oldItem == newItem
    }
}

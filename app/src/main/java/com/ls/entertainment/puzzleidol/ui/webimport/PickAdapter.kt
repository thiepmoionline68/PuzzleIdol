package com.ls.entertainment.puzzleidol.ui.webimport

import android.view.LayoutInflater
import android.view.ViewGroup
import android.webkit.WebSettings
import coil3.load
import coil3.network.NetworkHeaders
import coil3.network.httpHeaders
import coil3.request.error
import coil3.request.placeholder
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.ls.entertainment.puzzleidol.R
import com.ls.entertainment.puzzleidol.databinding.ItemPickBinding

/** [size] is what to show under the picture: its dimensions, or a mark while unknown. */
data class PickItem(
    val number: Int,
    val url: String,
    val selected: Boolean,
    val size: String,
    val selectable: Boolean,
)

class PickAdapter(private val pageUrl: String, private val onClick: (PickItem) -> Unit) :
    ListAdapter<PickItem, PickAdapter.Holder>(Diff) {

    class Holder(val binding: ItemPickBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        Holder(ItemPickBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val item = getItem(position)
        with(holder.binding) {
            // Ask like the page did, or sites with hotlink protection answer with nothing.
            picture.load(item.url) {
                httpHeaders(
                    NetworkHeaders.Builder()
                        .set("User-Agent", WebSettings.getDefaultUserAgent(picture.context))
                        .set("Referer", pageUrl)
                        .build()
                )
                placeholder(R.drawable.bg_placeholder)
                error(R.drawable.bg_placeholder)
            }
            mark(item)
        }
    }

    // A change of selection or size rebinds in place; the picture must not flash.
    override fun onBindViewHolder(holder: Holder, position: Int, payloads: List<Any>) {
        if (payloads.isEmpty()) return onBindViewHolder(holder, position)
        holder.binding.mark(getItem(position))
    }

    private fun ItemPickBinding.mark(item: PickItem) {
        picture.alpha = when {
            item.selected -> 1f
            item.selectable -> 0.5f
            else -> 0.2f
        }
        check.isVisible = item.selected
        dimensions.text = item.size
        root.contentDescription = root.context.getString(R.string.import_picture_size, item.number, item.size)
        root.isSelected = item.selected
        root.setOnClickListener { onClick(item) }
    }

    private object Diff : DiffUtil.ItemCallback<PickItem>() {
        override fun areItemsTheSame(oldItem: PickItem, newItem: PickItem) = oldItem.url == newItem.url
        override fun areContentsTheSame(oldItem: PickItem, newItem: PickItem) = oldItem == newItem
        override fun getChangePayload(oldItem: PickItem, newItem: PickItem) = Unit
    }
}

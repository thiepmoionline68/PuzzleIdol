package com.ls.entertainment.puzzleidol.ui.home

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.ls.entertainment.puzzleidol.databinding.ItemCreateCardBinding

/** The single "new collection" card after the collections. */
class CreateCardAdapter(private val onClick: () -> Unit) : RecyclerView.Adapter<CreateCardAdapter.Holder>() {
    class Holder(val binding: ItemCreateCardBinding) : RecyclerView.ViewHolder(binding.root)

    override fun getItemCount() = 1

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        Holder(ItemCreateCardBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: Holder, position: Int) {
        holder.binding.root.setOnClickListener { onClick() }
    }
}

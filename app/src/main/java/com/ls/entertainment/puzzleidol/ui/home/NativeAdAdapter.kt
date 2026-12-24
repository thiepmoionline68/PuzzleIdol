package com.ls.entertainment.puzzleidol.ui.home

import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.recyclerview.widget.RecyclerView

/**
 * One full width row holding [slot]. The row exists only once the slot has an ad and is allowed:
 * an empty row has no height, so the grid would never scroll to it.
 */
class NativeAdAdapter(private val slot: FrameLayout) : RecyclerView.Adapter<NativeAdAdapter.Holder>() {
    class Holder(view: View) : RecyclerView.ViewHolder(view)

    private var shown = false

    var allowed = false
        set(value) {
            field = value
            update()
        }

    val visible: Boolean get() = shown

    init {
        slot.layoutParams = RecyclerView.LayoutParams(-1, -2)
        slot.setOnHierarchyChangeListener(object : ViewGroup.OnHierarchyChangeListener {
            override fun onChildViewAdded(parent: View, child: View) = update()
            override fun onChildViewRemoved(parent: View, child: View) = update()
        })
    }

    private fun update() {
        val show = allowed && slot.childCount > 0
        if (show == shown) return
        shown = show
        if (show) notifyItemInserted(0) else notifyItemRemoved(0)
    }

    override fun getItemCount() = if (shown) 1 else 0

    // One view for the life of the screen, so scrolling does not load a new ad.
    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        (slot.parent as? ViewGroup)?.removeView(slot)
        return Holder(slot)
    }

    override fun onBindViewHolder(holder: Holder, position: Int) = Unit
}

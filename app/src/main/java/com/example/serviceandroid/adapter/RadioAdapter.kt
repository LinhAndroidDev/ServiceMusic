package com.example.serviceandroid.adapter

import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.example.serviceandroid.R
import com.example.serviceandroid.base.BaseAdapter
import com.example.serviceandroid.databinding.ItemRadioBinding
import com.example.serviceandroid.model.Radio

/**
 * Loops [items] by reporting a very large item count: adapter position `p`
 * shows `items[p % items.size]`. Start in the middle with [initialPosition]
 * so the user can scroll both ways.
 */
class RadioAdapter : BaseAdapter<Radio, ItemRadioBinding>() {

    /** Adapter (virtual) position of the selected item. */
    var selectedPosition = RecyclerView.NO_POSITION
        private set

    /** Called with the adapter (virtual) position of the clicked item. */
    var onItemClick: ((Int) -> Unit)? = null

    override fun getLayout(): Int = R.layout.item_radio

    override fun getItemCount(): Int =
        if (items.size <= 1) items.size else items.size * LOOP_COUNT

    /** Middle position that shows the first item. */
    fun initialPosition(): Int =
        if (items.size <= 1) 0 else (LOOP_COUNT / 2) * items.size

    fun select(position: Int) {
        if (position == selectedPosition) return
        val previous = selectedPosition
        selectedPosition = position
        if (previous != RecyclerView.NO_POSITION) notifyItemChanged(previous)
        if (position != RecyclerView.NO_POSITION) notifyItemChanged(position)
    }

    override fun onBindViewHolder(holder: BaseViewHolder<ItemRadioBinding>, position: Int) {
        holder.v.viewSelected.isVisible = position == selectedPosition
        holder.itemView.setOnClickListener {
            val pos = holder.adapterPosition
            if (pos != RecyclerView.NO_POSITION) onItemClick?.invoke(pos)
        }
    }

    private companion object {
        const val LOOP_COUNT = 1000
    }
}

package com.example.serviceandroid.adapter

import android.annotation.SuppressLint
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.example.serviceandroid.R
import com.example.serviceandroid.base.BaseAdapter
import com.example.serviceandroid.databinding.ItemRadioBinding
import com.example.serviceandroid.model.Radio
import com.example.serviceandroid.utils.loadSongThumbnail

/**
 * Loops [items] by reporting a very large item count: adapter position `p`
 * shows `items[p % items.size]`. Start in the middle with [initialPosition]
 * so the user can scroll both ways.
 */
class RadioAdapter : BaseAdapter<Radio, ItemRadioBinding>() {

    /** Adapter (virtual) position of the item in the center. */
    var selectedPosition = RecyclerView.NO_POSITION
        private set

    private var onAirStationId: String? = null
    private var onAirPlaying = false
    private var loadingStationId: String? = null

    /** Called with the adapter (virtual) position of the clicked item. */
    var onItemClick: ((Int) -> Unit)? = null

    override fun getLayout(): Int = R.layout.item_radio

    override fun getItemCount(): Int =
        if (items.size <= 1) items.size else items.size * LOOP_COUNT

    /** Middle position that shows the first item. */
    fun initialPosition(): Int =
        if (items.size <= 1) 0 else (LOOP_COUNT / 2) * items.size

    fun stationAt(position: Int): Radio? =
        if (items.isEmpty() || position < 0) null else items[position % items.size]

    @SuppressLint("NotifyDataSetChanged")
    fun submitStations(stations: List<Radio>) {
        items = stations.toMutableList()
        selectedPosition = RecyclerView.NO_POSITION
        notifyDataSetChanged()
    }

    fun select(position: Int) {
        if (position == selectedPosition) return
        val previous = selectedPosition
        selectedPosition = position
        if (previous != RecyclerView.NO_POSITION) notifyItemChanged(previous, PAYLOAD_STATE)
        if (position != RecyclerView.NO_POSITION) notifyItemChanged(position, PAYLOAD_STATE)
    }

    fun setOnAir(stationId: String?, isPlaying: Boolean) {
        if (stationId == onAirStationId && isPlaying == onAirPlaying) return
        onAirStationId = stationId
        onAirPlaying = isPlaying
        refreshState()
    }

    fun setLoadingStation(stationId: String?) {
        if (stationId == loadingStationId) return
        loadingStationId = stationId
        refreshState()
    }

    /** Rebinds only the overlay of the items currently on screen. */
    private fun refreshState() {
        if (itemCount > 0) notifyItemRangeChanged(0, itemCount, PAYLOAD_STATE)
    }

    override fun onBindViewHolder(holder: BaseViewHolder<ItemRadioBinding>, position: Int) {
        val station = stationAt(position) ?: return
        holder.v.imgCover.loadSongThumbnail(station.coverUrl, circle = true)
        holder.v.layoutBadge.isVisible = station.badgeUrl.isNotBlank()
        if (station.badgeUrl.isNotBlank()) {
            holder.v.imgBadge.loadSongThumbnail(station.badgeUrl, circle = true)
        }
        holder.itemView.contentDescription = station.name
        holder.itemView.setOnClickListener {
            val pos = holder.adapterPosition
            if (pos != RecyclerView.NO_POSITION) onItemClick?.invoke(pos)
        }
        bindState(holder.v, station, position)
    }

    override fun onBindViewHolder(
        holder: BaseViewHolder<ItemRadioBinding>,
        position: Int,
        payloads: MutableList<Any>,
    ) {
        val station = stationAt(position)
        if (station != null && payloads.isNotEmpty() && payloads.all { it == PAYLOAD_STATE }) {
            bindState(holder.v, station, position)
        } else {
            super.onBindViewHolder(holder, position, payloads)
        }
    }

    private fun bindState(v: ItemRadioBinding, station: Radio, position: Int) {
        val onAir = station.id == onAirStationId
        val loading = station.id == loadingStationId
        v.viewSelected.isVisible = position == selectedPosition || onAir || loading
        v.progressStation.isVisible = loading
        v.imgPlay.isVisible = !loading && !onAir
        v.equalizer.isVisible = !loading && onAir
        v.equalizer.isAnimating = onAir && onAirPlaying
        v.tvLive.isVisible = onAir
    }

    private companion object {
        const val LOOP_COUNT = 1000
        const val PAYLOAD_STATE = "state"
    }
}

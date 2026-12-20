package com.example.serviceandroid.adapter

import android.annotation.SuppressLint
import androidx.core.view.isVisible
import com.example.serviceandroid.R
import com.example.serviceandroid.base.BaseAdapter
import com.example.serviceandroid.databinding.ItemMoodAndActivityBinding
import com.example.serviceandroid.model.Radio
import com.example.serviceandroid.utils.loadSongThumbnail

class MoodAndActivityAdapter : BaseAdapter<Radio, ItemMoodAndActivityBinding>() {

    var onItemClick: ((Radio) -> Unit)? = null

    private var onAirId: String? = null
    private var loadingId: String? = null

    override fun getLayout(): Int = R.layout.item_mood_and_activity

    @SuppressLint("NotifyDataSetChanged")
    fun submitMoods(moods: List<Radio>) {
        items = moods.toMutableList()
        notifyDataSetChanged()
    }

    fun setOnAir(stationId: String?) {
        if (stationId == onAirId) return
        onAirId = stationId
        notifyItemRangeChanged(0, itemCount, PAYLOAD_STATE)
    }

    fun setLoading(stationId: String?) {
        if (stationId == loadingId) return
        loadingId = stationId
        notifyItemRangeChanged(0, itemCount, PAYLOAD_STATE)
    }

    override fun onBindViewHolder(
        holder: BaseViewHolder<ItemMoodAndActivityBinding>,
        position: Int,
    ) {
        val mood = items[position]
        holder.v.apply {
            layoutMargin.isVisible = position == 0
            tvSongCount.text = root.context.getString(R.string.radio_mood_song_count, mood.songCount)
            tvMoodName.text = mood.name
            imgMood.loadSongThumbnail(mood.coverUrl, circle = true)
        }
        holder.itemView.setOnClickListener { onItemClick?.invoke(mood) }
        bindState(holder.v, mood)
    }

    override fun onBindViewHolder(
        holder: BaseViewHolder<ItemMoodAndActivityBinding>,
        position: Int,
        payloads: MutableList<Any>,
    ) {
        if (payloads.isNotEmpty() && payloads.all { it == PAYLOAD_STATE }) {
            bindState(holder.v, items[position])
        } else {
            super.onBindViewHolder(holder, position, payloads)
        }
    }

    private fun bindState(v: ItemMoodAndActivityBinding, mood: Radio) {
        val onAir = mood.id == onAirId
        val loading = mood.id == loadingId
        v.equalizer.isVisible = onAir && !loading
        v.equalizer.isAnimating = onAir
        v.progressMood.isVisible = loading
        v.tvRadioLabel.isVisible = !onAir && !loading
    }

    private companion object {
        const val PAYLOAD_STATE = "state"
    }
}

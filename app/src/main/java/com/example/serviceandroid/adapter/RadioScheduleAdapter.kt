package com.example.serviceandroid.adapter

import androidx.core.view.isVisible
import com.example.serviceandroid.R
import com.example.serviceandroid.base.BaseAdapter
import com.example.serviceandroid.databinding.ItemRadioScheduleBinding
import com.example.serviceandroid.playback.ScheduleEntry
import com.example.serviceandroid.utils.loadSongThumbnail
import java.text.DateFormat
import java.util.Date

class RadioScheduleAdapter : BaseAdapter<ScheduleEntry, ItemRadioScheduleBinding>() {

    private val timeFormat = DateFormat.getTimeInstance(DateFormat.SHORT)

    override fun getLayout(): Int = R.layout.item_radio_schedule

    override fun onBindViewHolder(holder: BaseViewHolder<ItemRadioScheduleBinding>, position: Int) {
        val entry = items[position]
        holder.v.apply {
            tvTime.text = timeFormat.format(Date(entry.startMillis))
            tvTitle.text = entry.song.title
            tvSinger.text = entry.song.nameSinger
            tvSinger.isVisible = entry.song.nameSinger.isNotBlank()
            tvOnAir.isVisible = entry.isOnAir
            imgCover.loadSongThumbnail(entry.song.thumbnailUrl)
            root.isSelected = entry.isOnAir
        }
    }
}

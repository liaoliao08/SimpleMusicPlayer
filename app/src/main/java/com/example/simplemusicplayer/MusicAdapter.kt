package com.example.simplemusicplayer

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

//recyclerview的适配器
class MusicAdapter(
    private val musicList: List<Music>,
    private val onItemClick: (Music) -> Unit
) : RecyclerView.Adapter<MusicAdapter.MusicViewHolder>() {

    private var currentPlayingPosition: Int = -1

    inner class MusicViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val musicId: TextView = itemView.findViewById(R.id.music_id)
        val musicName: TextView = itemView.findViewById(R.id.music_name)
        val musicArtist: TextView = itemView.findViewById(R.id.music_artist)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MusicViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_music, parent, false)
        return MusicViewHolder(view)
    }

    override fun onBindViewHolder(holder: MusicViewHolder, position: Int) {
        val music = musicList[position]

        holder.musicId.text = (position + 1).toString()
        holder.musicName.text = music.name
        holder.musicArtist.text = music.artist

        // 当前播放高亮
        if (position == currentPlayingPosition) {
            holder.itemView.alpha = 1.0f
        } else {
            holder.itemView.alpha = 0.6f
        }

        holder.itemView.setOnClickListener {
            // 1. 记录旧的播放位置
            val oldPosition = currentPlayingPosition
            // 2. 更新新的播放位置
            currentPlayingPosition = holder.adapterPosition
            // 3. 只刷新旧位置和新位置的条目（替代 notifyDataSetChanged()）
            if (oldPosition != -1) {
                notifyItemChanged(oldPosition) // 刷新旧播放条目（恢复透明度）
            }
            notifyItemChanged(currentPlayingPosition) // 刷新新播放条目（高亮）
            // 4. 回调播放
            onItemClick(music)
        }
    }

    override fun getItemCount(): Int = musicList.size
}

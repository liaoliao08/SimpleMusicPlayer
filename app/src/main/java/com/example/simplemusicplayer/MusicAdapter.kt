package com.example.simplemusicplayer

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

// recyclerview的适配器
class MusicAdapter(
    private val musicList: List<Music>,
    private val isHistory: Boolean = false, // 第二个参数：是否是历史列表
    private val onItemClick: (Music) -> Unit // 第三个参数：点击回调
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

        // 历史列表隐藏序号，主列表正常显示
        if (isHistory) {
            holder.musicId.visibility = View.GONE
        } else {
            holder.musicId.text = (position + 1).toString()
            holder.itemView.alpha = if (position == currentPlayingPosition) 1.0f else 0.6f
        }

        holder.musicName.text = music.name
        holder.musicArtist.text = music.artist

        holder.itemView.setOnClickListener {
            // 仅主列表处理高亮
            if (!isHistory) {
                val oldPosition = currentPlayingPosition
                currentPlayingPosition = holder.adapterPosition
                if (oldPosition != -1) {
                    notifyItemChanged(oldPosition)
                }
                notifyItemChanged(currentPlayingPosition)
            }
            // 执行点击回调
            onItemClick(music)
        }
    }

    override fun getItemCount(): Int = musicList.size
}
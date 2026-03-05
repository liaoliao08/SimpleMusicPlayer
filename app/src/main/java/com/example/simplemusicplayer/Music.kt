package com.example.simplemusicplayer

import android.net.Uri

data class Music(
    val id: Int,
    val name: String,
    val artist: String,
    val cover: Int = R.drawable.player,
    val audioResId: Int,
    val playTime: Long = System.currentTimeMillis()
)

package com.example.simplemusicplayer

import android.media.MediaPlayer
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.SeekBar
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class MainActivity  :AppCompatActivity(){
    private lateinit var recyclerView:RecyclerView
    private lateinit var playercontainer:LinearLayout
    private lateinit var musiccover:ImageView
    private lateinit var musicinfo:TextView
    private lateinit var btnprev:ImageButton
    private lateinit var btnpause:ImageButton
    private lateinit var btnnext:ImageButton
    private lateinit var audioSeekBar: SeekBar


    private var mediaPlayer: MediaPlayer? = null

    private lateinit var adapter:MusicAdapter
    private val musiclist=mutableListOf<Music>()
    private var currentPosition=-1
    private var isPlaying = false

    private val handler = Handler(Looper.getMainLooper())
    private val updateSeekBarRunnable = object : Runnable {
        override fun run() {
            if (isPlaying && mediaPlayer != null) {
                // 实时获取播放进度并更新进度条
                val currentProgress = mediaPlayer!!.currentPosition
                audioSeekBar.progress = currentProgress
                // 每隔100毫秒更新一次，保证流畅度
                handler.postDelayed(this, 100)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?){
        super.onCreate(savedInstanceState)//启动页面
        setContentView(R.layout.activity_main)

        initViews()
        initData()
        setupListeners()
    }

    private fun initViews(){
        recyclerView=findViewById(R.id.music_list)
        playercontainer=findViewById(R.id.player_container)
        musiccover=findViewById(R.id.music_cover)
        musicinfo=findViewById(R.id.music_info)
        btnprev=findViewById(R.id.btn_prev)
        btnpause=findViewById(R.id.btn_pause)
        btnnext=findViewById(R.id.btn_next)
        audioSeekBar = findViewById(R.id.audio_seek_bar)
        recyclerView.layoutManager=LinearLayoutManager(this)
    }

    private fun initData() {

        musiclist.apply {
            add(Music(
                id = 1,
                name = "稻香",
                artist = "周杰伦",
                cover = R.drawable.cover1,
                audioResId = R.raw.song1
            ))
            add(Music(
                id = 2,
                name = "如愿",
                artist = "王菲",
                cover = R.drawable.cover2,
                audioResId = R.raw.song2
            ))
            add(Music(
                id = 3,
                name = "江南",
                artist = "林俊杰",
                cover = R.drawable.cover3,
                audioResId = R.raw.song3
            ))
        }

        adapter=MusicAdapter(musiclist){music->
            playMusic(music)
        }

        recyclerView.adapter=adapter
        if (musiclist.isNotEmpty()) {
            val firstMusic = musiclist[0]
            try {
                if (mediaPlayer == null) mediaPlayer = MediaPlayer()
                val assetFileDescriptor = resources.openRawResourceFd(firstMusic.audioResId)
                mediaPlayer?.setDataSource(
                    assetFileDescriptor.fileDescriptor,
                    assetFileDescriptor.startOffset,
                    assetFileDescriptor.length
                )
                assetFileDescriptor.close()
                mediaPlayer?.prepareAsync() // 异步准备，不阻塞UI
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun setupListeners(){
        btnprev.setOnClickListener{
            playPrevious()
        }
        btnpause.setOnClickListener(){
            playPause()
        }
        btnnext.setOnClickListener(){
            playNext()
        }
        // 新增：进度条拖动监听（支持手动跳播）
        audioSeekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                // 仅当用户手动拖动时，才跳转到对应进度
                if (fromUser && mediaPlayer != null) {
                    mediaPlayer!!.seekTo(progress)
                }
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })
        //控制歌曲-歌手 跑马灯效果
        playercontainer.setOnClickListener(){
            musicinfo.isSelected=!musicinfo.isSelected
        }
    }

    //播放音乐函数 作用是 先找到这首歌在列表里面的id，然后进行底部区域的更新，并且显示底部区域？？？？
    private fun playMusic(music:Music){
        currentPosition=musiclist.indexOfFirst{it.id==music.id}
        handler.removeCallbacks(updateSeekBarRunnable)
        // 核心修改：复用MediaPlayer，不重复释放/创建
        if (mediaPlayer == null) {
            mediaPlayer = MediaPlayer() // 空构造，不立即加载资源
        } else {
            mediaPlayer?.reset() // 重置播放器，保留对象
        }

        // 异步设置数据源+准备，避免UI线程阻塞
        try {
            // 从raw资源获取数据源
            val assetFileDescriptor = resources.openRawResourceFd(music.audioResId)
            mediaPlayer?.setDataSource(
                assetFileDescriptor.fileDescriptor,
                assetFileDescriptor.startOffset,
                assetFileDescriptor.length
            )
            assetFileDescriptor.close()

            // 异步准备（关键：避免主线程阻塞）
            mediaPlayer?.prepareAsync()
            mediaPlayer?.setOnPreparedListener { mp ->
                // 准备完成后再播放，无延迟
                mp.start()
                isPlaying = true
                // 设置进度条最大值
                audioSeekBar.max = mp.duration
                // 更新UI+启动进度条
                updatePlayerUI()
                playercontainer.visibility = View.VISIBLE
                handler.postDelayed(updateSeekBarRunnable, 100)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            showToast("播放失败：${e.message}")
        }
    }

    private fun playPrevious(){
        if (musiclist.isEmpty()) return
        if (currentPosition==0){
            showToast("当前已经是第一首歌")
            return
        }
        currentPosition--
        playMusic(musiclist[currentPosition])
    }
    private fun playNext(){
        if (musiclist.isEmpty()) return
        if (currentPosition>=musiclist.size-1){
            showToast("当前已经是最后一首歌")
            return
        }
        currentPosition++
        playMusic(musiclist[currentPosition])
    }
    private fun playPause() {
        if (currentPosition < 0 || mediaPlayer == null) {
            showToast("请先选择一首歌")
            return
        }

        if (isPlaying) {
            mediaPlayer?.pause()
            handler.removeCallbacks(updateSeekBarRunnable)
        } else {
            mediaPlayer?.start()
            handler.postDelayed(updateSeekBarRunnable, 100)
        }

        isPlaying = !isPlaying
        updatePlayerUI()
    }


    private fun updatePlayerUI(){
        val music=musiclist[currentPosition]
        musiccover.setImageResource(music.cover)
        musicinfo.text="${music.name} - ${music.artist}"
        musicinfo.isSelected=true
        btnpause.setImageResource(
            if (isPlaying) R.drawable.play else R.drawable.pause
        )
    }
    private fun showToast(msg: String) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
    }

    override fun onDestroy(){
        super.onDestroy()
        mediaPlayer?.release()
        mediaPlayer = null
        handler.removeCallbacks(updateSeekBarRunnable)
    }
}
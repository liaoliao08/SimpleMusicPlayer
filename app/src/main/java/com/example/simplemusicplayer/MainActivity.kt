package com.example.simplemusicplayer

// 1. 补充所有缺失的导入（核心修复）
import android.content.Context
import android.content.SharedPreferences
import android.media.MediaPlayer
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class MainActivity : AppCompatActivity() {
    private lateinit var recyclerView: RecyclerView
    private lateinit var playercontainer: LinearLayout
    private lateinit var musiccover: ImageView
    private lateinit var musicinfo: TextView
    private lateinit var btnprev: ImageButton
    private lateinit var btnpause: ImageButton
    private lateinit var btnnext: ImageButton
    private lateinit var audioSeekBar: SeekBar

    // 历史列表相关
    private lateinit var btnHistory: ImageButton
    private lateinit var historyContainer: LinearLayout
    private lateinit var historyRecyclerView: RecyclerView
    private lateinit var tvClearHistory: TextView
    private lateinit var tvCloseHistory: TextView
    private lateinit var historyAdapter: MusicAdapter // 复用原有MusicAdapter
    private var mediaPlayer: MediaPlayer? = null

    private lateinit var adapter: MusicAdapter
    private val musiclist = mutableListOf<Music>()
    private var currentPosition = -1
    private var isPlaying = false

    private val handler = Handler(Looper.getMainLooper())
    private val updateSeekBarRunnable = object : Runnable {
        override fun run() {
            if (isPlaying && mediaPlayer != null) {
                val currentProgress = mediaPlayer!!.currentPosition
                audioSeekBar.progress = currentProgress
                handler.postDelayed(this, 100)
            }
        }
    }

    // ---------------------- 历史记录核心方法 ----------------------
    private lateinit var sp: SharedPreferences
    private val GSON = Gson()
    private val HISTORY_KEY = "music_play_history"
    private val MAX_HISTORY_COUNT = 50

    // 初始化SharedPreferences
    private fun initHistoryStorage() {
        sp = getSharedPreferences("MusicPlayerSP", Context.MODE_PRIVATE)
    }

    // 添加播放历史（去重+排序）
    private fun addPlayHistory(music: Music) {
        val historyList = getPlayHistory().toMutableList()
        historyList.removeAll { it.id == music.id } // 去重
        val newMusic = music.copy(playTime = System.currentTimeMillis()) // 更新播放时间
        historyList.add(0, newMusic) // 最新的在最前面
        if (historyList.size > MAX_HISTORY_COUNT) {
            historyList.removeLast() // 限制条数
        }
        sp.edit().putString(HISTORY_KEY, GSON.toJson(historyList)).apply() // 持久化
    }

    // 获取播放历史
    private fun getPlayHistory(): List<Music> {
        val historyStr = sp.getString(HISTORY_KEY, "")
        return if (historyStr.isNullOrEmpty()) {
            emptyList()
        } else {
            val type = object : TypeToken<List<Music>>() {}.type
            GSON.fromJson(historyStr, type)
        }
    }

    // 清空播放历史
    private fun clearPlayHistory() {
        sp.edit().remove(HISTORY_KEY).apply()
        showToast("已清空播放历史")
    }

    // 删除单条历史（可选）
    private fun deleteHistory(musicId: Int) {
        val historyList = getPlayHistory().toMutableList()
        historyList.removeAll { it.id == musicId }
        sp.edit().putString(HISTORY_KEY, GSON.toJson(historyList)).apply()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        initViews()
        initHistoryStorage() // 2. 补充调用：初始化历史存储（核心修复）
        initData()
        setupListeners()
    }

    private fun initViews() {
        recyclerView = findViewById(R.id.music_list)
        playercontainer = findViewById(R.id.player_container)
        musiccover = findViewById(R.id.music_cover)
        musicinfo = findViewById(R.id.music_info)
        btnprev = findViewById(R.id.btn_prev)
        btnpause = findViewById(R.id.btn_pause)
        btnnext = findViewById(R.id.btn_next)
        audioSeekBar = findViewById(R.id.audio_seek_bar)

        // 历史播放相关控件
        btnHistory = findViewById(R.id.btn_history)
        historyContainer = findViewById(R.id.history_container)
        historyRecyclerView = findViewById(R.id.history_recycler_view)
        tvClearHistory = findViewById(R.id.tv_clear_history)
        tvCloseHistory = findViewById(R.id.tv_close_history)

        // 历史列表布局
        historyRecyclerView.layoutManager = LinearLayoutManager(this)
        historyAdapter = MusicAdapter(emptyList(), true) { music ->
            playMusic(music)
            historyContainer.visibility = View.GONE
        }
        historyRecyclerView.adapter = historyAdapter

        // 主列表布局
        recyclerView.layoutManager = LinearLayoutManager(this)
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

        adapter = MusicAdapter(musiclist) { music ->
            playMusic(music)
        }
        recyclerView.adapter = adapter

        // 预加载第一首歌（可选）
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
                mediaPlayer?.prepareAsync()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun setupListeners() {
        // 上一曲/暂停/下一曲
        btnprev.setOnClickListener { playPrevious() }
        btnpause.setOnClickListener { playPause() }
        btnnext.setOnClickListener { playNext() }

        // 历史按钮监听
        btnHistory.setOnClickListener {
            if (historyContainer.visibility == View.VISIBLE) {
                historyContainer.visibility = View.GONE
            } else {
                val historyList = getPlayHistory()
                if (historyList.isEmpty()) {
                    showToast("暂无播放历史")
                } else {
                    historyAdapter = MusicAdapter(historyList, true) { music ->
                        playMusic(music)
                        historyContainer.visibility = View.GONE
                    }
                    historyRecyclerView.adapter = historyAdapter
                    historyContainer.visibility = View.VISIBLE
                }
            }
        }

        // 清空历史
        tvClearHistory.setOnClickListener {
            clearPlayHistory()
            historyAdapter = MusicAdapter(emptyList(), true) { music ->
                playMusic(music)
            }
            historyRecyclerView.adapter = historyAdapter
            historyContainer.visibility = View.GONE
        }

        // 关闭历史弹窗
        tvCloseHistory.setOnClickListener {
            historyContainer.visibility = View.GONE
        }

        // 进度条拖动监听
        audioSeekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser && mediaPlayer != null) {
                    mediaPlayer!!.seekTo(progress)
                }
            }
            override fun onStartTrackingTouch(seekBar: SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: SeekBar?) {}
        })

        // 跑马灯效果
        playercontainer.setOnClickListener {
            musicinfo.isSelected = !musicinfo.isSelected
        }
    }

    // 播放音乐核心方法
    private fun playMusic(music: Music) {
        currentPosition = musiclist.indexOfFirst { it.id == music.id }
        handler.removeCallbacks(updateSeekBarRunnable)

        if (mediaPlayer == null) {
            mediaPlayer = MediaPlayer()
        } else {
            mediaPlayer?.reset()
        }

        try {
            val assetFileDescriptor = resources.openRawResourceFd(music.audioResId)
            mediaPlayer?.setDataSource(
                assetFileDescriptor.fileDescriptor,
                assetFileDescriptor.startOffset,
                assetFileDescriptor.length
            )
            assetFileDescriptor.close()

            mediaPlayer?.prepareAsync()
            mediaPlayer?.setOnPreparedListener { mp ->
                mp.start()
                isPlaying = true
                audioSeekBar.max = mp.duration
                updatePlayerUI()
                playercontainer.visibility = View.VISIBLE
                handler.postDelayed(updateSeekBarRunnable, 100)
                addPlayHistory(music) // 播放成功后记录历史
            }
        } catch (e: Exception) {
            e.printStackTrace()
            showToast("播放失败：${e.message}")
        }
    }

    // 上一曲
    private fun playPrevious() {
        if (musiclist.isEmpty()) return
        if (currentPosition == 0) {
            showToast("当前已经是第一首歌")
            return
        }
        currentPosition--
        playMusic(musiclist[currentPosition])
    }

    // 下一曲
    private fun playNext() {
        if (musiclist.isEmpty()) return
        if (currentPosition >= musiclist.size - 1) {
            showToast("当前已经是最后一首歌")
            return
        }
        currentPosition++
        playMusic(musiclist[currentPosition])
    }

    // 暂停/播放切换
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

    // 更新播放UI
    private fun updatePlayerUI() {
        val music = musiclist[currentPosition]
        musiccover.setImageResource(music.cover)
        musicinfo.text = "${music.name} - ${music.artist}"
        musicinfo.isSelected = true
        btnpause.setImageResource(if (isPlaying) R.drawable.play else R.drawable.pause)
    }

    // 吐司提示
    private fun showToast(msg: String) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
    }

    // 销毁时释放资源
    override fun onDestroy() {
        super.onDestroy()
        mediaPlayer?.release()
        mediaPlayer = null
        handler.removeCallbacks(updateSeekBarRunnable)
    }
}
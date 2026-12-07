package com.example.musicplayer.ui

import android.app.Application
import android.content.ComponentName
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.musicplayer.PlaybackService
import com.example.musicplayer.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = SongRepository(app)
    private var controller: MediaController? = null

    val songs = MutableStateFlow<List<Song>>(emptyList())
    val isPlaying = MutableStateFlow(false)
    val currentId = MutableStateFlow<String?>(null)
    val history = HistoryDb.get(app).dao().observe()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        val token = SessionToken(app, ComponentName(app, PlaybackService::class.java))
        val f = MediaController.Builder(app, token).buildAsync()
        f.addListener({
            val c = f.get(); controller = c
            isPlaying.value = c.isPlaying; currentId.value = c.currentMediaItem?.mediaId
            c.addListener(object : Player.Listener {
                override fun onIsPlayingChanged(p: Boolean) { isPlaying.value = p }
                override fun onMediaItemTransition(i: MediaItem?, r: Int) { currentId.value = i?.mediaId }
            })
        }, ContextCompat.getMainExecutor(app))
    }

    fun loadSongs() = viewModelScope.launch(Dispatchers.IO) { songs.value = repo.query() }

    fun play(index: Int) = controller?.run {
        setMediaItems(songs.value.map { it.toMediaItem() }, index, 0L); prepare(); play()
    }
    fun toggle() = controller?.run { if (isPlaying) pause() else play() }
    fun next() = controller?.seekToNext()
    fun previous() = controller?.seekToPrevious()

    override fun onCleared() { controller?.release(); super.onCleared() }
}

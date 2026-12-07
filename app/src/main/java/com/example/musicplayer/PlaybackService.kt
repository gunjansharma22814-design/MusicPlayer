package com.example.musicplayer

import androidx.media3.common.*
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.example.musicplayer.data.HistoryDb
import com.example.musicplayer.data.PlayHistory
import kotlinx.coroutines.*

class PlaybackService : MediaSessionService() {
    private var session: MediaSession? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(), true) // audio focus
            .setHandleAudioBecomingNoisy(true) // pause on headphone unplug
            .build()
        val dao = HistoryDb.get(this).dao()
        // Catches taps, next/previous AND auto-advance
        player.addListener(object : Player.Listener {
            override fun onMediaItemTransition(item: MediaItem?, reason: Int) {
                item ?: return
                val m = item.mediaMetadata
                scope.launch {
                    dao.record(PlayHistory(item.mediaId.toLong(), m.title?.toString() ?: "Unknown",
                        m.artist?.toString(), item.localConfiguration?.uri.toString(),
                        System.currentTimeMillis(), 1))
                }
            }
        })
        session = MediaSession.Builder(this, player).build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo) = session

    override fun onTaskRemoved(rootIntent: android.content.Intent?) {
        val p = session?.player
        if (p == null || !p.playWhenReady) stopSelf() // keep playing if music is active
    }

    override fun onDestroy() {
        session?.run { player.release(); release() }
        session = null; scope.cancel(); super.onDestroy()
    }
}

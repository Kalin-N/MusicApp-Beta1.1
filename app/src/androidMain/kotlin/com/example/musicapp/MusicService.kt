package com.example.musicapp

import android.content.Intent
import android.os.Binder
import android.os.IBinder
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService

class MusicService : MediaSessionService() {
    private var exoPlayer: ExoPlayer? = null
    private var mediaSession: MediaSession? = null
    private val binder = MusicBinder()

    var onStateChanged: ((Boolean) -> Unit)? = null
    var onSongCompleted: (() -> Unit)? = null
    var onPrepared: ((Int) -> Unit)? = null
    var onNext: (() -> Unit)? = null
    var onPrevious: (() -> Unit)? = null
    var onSeek: ((Int) -> Unit)? = null

    override fun onCreate() {
        super.onCreate()
        exoPlayer = ExoPlayer.Builder(this).build().apply {
            addListener(object : Player.Listener {
                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    onStateChanged?.invoke(isPlaying)
                }

                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState == Player.STATE_ENDED) {
                        onSongCompleted?.invoke()
                    }
                    if (playbackState == Player.STATE_READY) {
                        onPrepared?.invoke(0) // AudioSessionId is harder to get in Media3 without deeper access, passing 0 for now
                    }
                }
            })
        }
        mediaSession = MediaSession.Builder(this, exoPlayer!!).build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        return super.onStartCommand(intent, flags, startId)
    }

    fun playMusic(song: Song) {
        val metadata = androidx.media3.common.MediaMetadata.Builder()
            .setTitle(song.title)
            .setArtist(song.artist)
            .setAlbumTitle(song.album)
            .setArtworkUri(song.customArt?.let { android.net.Uri.parse(it) })
            .build()

        val mediaItem = MediaItem.Builder()
            .setUri(song.uri)
            .setMediaMetadata(metadata)
            .setMediaId(song.id.toString())
            .build()

        exoPlayer?.setMediaItem(mediaItem)
        exoPlayer?.prepare()
        exoPlayer?.play()
    }

    fun pauseMusic() {
        exoPlayer?.pause()
    }

    fun resumeMusic() {
        exoPlayer?.play()
    }

    fun togglePlayPause() {
        if (exoPlayer?.isPlaying == true) {
            pauseMusic()
        } else {
            resumeMusic()
        }
    }

    fun seekTo(pos: Int) {
        exoPlayer?.seekTo(pos.toLong())
    }

    fun isPlaying(): Boolean = exoPlayer?.isPlaying ?: false
    fun getCurrentPosition(): Int = exoPlayer?.currentPosition?.toInt() ?: 0
    fun getDuration(): Int = exoPlayer?.duration?.toInt() ?: 0

    fun updateMetadata(song: Song?, isPlaying: Boolean) {
        // Media3 handles metadata via MediaItem and MediaSession automatically
        // but we can update it if needed.
    }

    inner class MusicBinder : Binder() {
        fun getService() = this@MusicService
    }

    override fun onBind(intent: Intent?): IBinder? {
        // If it's a bind request from ViewModel
        if (intent?.action == null) {
            return binder
        }
        return super.onBind(intent)
    }

    override fun onDestroy() {
        mediaSession?.run {
            player.release()
            release()
            mediaSession = null
        }
        super.onDestroy()
    }
}

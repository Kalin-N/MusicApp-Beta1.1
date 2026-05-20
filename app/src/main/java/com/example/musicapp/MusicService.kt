package com.example.musicapp

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaMetadataRetriever
import android.media.MediaPlayer
import android.net.Uri
import android.os.Binder
import android.os.Build
import android.os.IBinder
import android.graphics.Bitmap
import android.os.Bundle
import android.os.SystemClock
import android.support.v4.media.MediaBrowserCompat
import android.support.v4.media.MediaMetadataCompat
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import androidx.core.app.NotificationCompat
import androidx.media.MediaBrowserServiceCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

class MusicService : MediaBrowserServiceCompat(), AudioManager.OnAudioFocusChangeListener {
    private var mediaPlayer: MediaPlayer? = null
    private var mediaSession: MediaSessionCompat? = null
    private lateinit var audioManager: AudioManager
    private var focusRequest: AudioFocusRequest? = null
    private val binder = MusicBinder()
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var currentSong: Song? = null
    private var currentArt: Bitmap? = null
    private var wasPlayingBeforeFocusLoss = false

    private val CHANNEL_ID = "MusicServiceChannel"
    private val NOTIFICATION_ID = 1

    // Root ID for Android Auto
    private val MEDIA_ROOT_ID = "root_id"

    // Callback to notify ViewModel of changes
    var onStateChanged: ((Boolean) -> Unit)? = null
    var onSongCompleted: (() -> Unit)? = null
    var onPrepared: ((Int) -> Unit)? = null
    var onNext: (() -> Unit)? = null
    var onPrevious: (() -> Unit)? = null
    var onSeek: ((Int) -> Unit)? = null

    private var updateJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        createNotificationChannel()

        mediaSession = MediaSessionCompat(this, "MusicService").apply {
            setCallback(object : MediaSessionCompat.Callback() {
                override fun onPlay() { resumeMusic() }
                override fun onPause() { pauseMusic() }
                override fun onSkipToNext() { onNext?.invoke() }
                override fun onSkipToPrevious() { onPrevious?.invoke() }
                override fun onSeekTo(pos: Long) { 
                    this@MusicService.seekTo(pos.toInt())
                    onSeek?.invoke(pos.toInt())
                }
                override fun onPlayFromMediaId(mediaId: String?, extras: Bundle?) {
                    // Try to find the song in cache and play it
                    val prefs = getSharedPreferences("MusicAppPrefs", Context.MODE_PRIVATE)
                    val cached = prefs.getString("cached_songs", null)
                    if (cached != null && mediaId != null) {
                        try {
                            val arr = JSONArray(cached)
                            for (i in 0 until arr.length()) {
                                val obj = arr.getJSONObject(i)
                                if (obj.getLong("id").toString() == mediaId) {
                                    val song = Song(
                                        id = obj.getLong("id"),
                                        title = obj.getString("title"),
                                        artist = obj.getString("artist"),
                                        album = obj.getString("album"),
                                        genre = obj.optString("genre", "Unknown"),
                                        duration = obj.getLong("duration"),
                                        path = obj.getString("path"),
                                        uri = obj.getString("uri"),
                                        isVideo = obj.getBoolean("isVideo"),
                                        dateAdded = obj.optLong("dateAdded", System.currentTimeMillis())
                                    )
                                    playMusic(song)
                                    break
                                }
                            }
                        } catch (e: Exception) { e.printStackTrace() }
                    }
                }
                override fun onStop() { stopForegroundService() }
            })
            isActive = false // Ensure it's false by default
        }
        sessionToken = mediaSession?.sessionToken
    }

    override fun onGetRoot(clientPackageName: String, clientUid: Int, rootHints: Bundle?): BrowserRoot? {
        // Basic validation could go here
        return BrowserRoot(MEDIA_ROOT_ID, null)
    }

    override fun onLoadChildren(parentId: String, result: Result<MutableList<MediaBrowserCompat.MediaItem>>) {
        if (parentId == MEDIA_ROOT_ID) {
            val items = mutableListOf<MediaBrowserCompat.MediaItem>()
            val prefs = getSharedPreferences("MusicAppPrefs", Context.MODE_PRIVATE)
            val cached = prefs.getString("cached_songs", null)
            
            if (cached != null) {
                try {
                    val arr = JSONArray(cached)
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        val id = obj.getLong("id").toString()
                        val title = obj.getString("title")
                        val artist = obj.getString("artist")
                        val uri = obj.getString("uri")
                        
                        val description = MediaBrowserCompat.MediaItem(
                            android.support.v4.media.MediaDescriptionCompat.Builder()
                                .setMediaId(id)
                                .setTitle(title)
                                .setSubtitle(artist)
                                .setMediaUri(Uri.parse(uri))
                                .build(),
                            MediaBrowserCompat.MediaItem.FLAG_PLAYABLE
                        )
                        items.add(description)
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
            result.sendResult(items)
        } else {
            result.sendResult(mutableListOf())
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent == null) return START_STICKY
        when (intent.action) {
            "ACTION_PLAY" -> resumeMusic()
            "ACTION_PAUSE" -> pauseMusic()
            "ACTION_PLAY_PAUSE" -> togglePlayPause()
            "ACTION_NEXT" -> onNext?.invoke()
            "ACTION_PREVIOUS" -> onPrevious?.invoke()
            "ACTION_STOP" -> stopForegroundService()
        }
        return START_STICKY
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val serviceChannel = NotificationChannel(
                CHANNEL_ID, "Music Playback",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Controls for music playback"
                setShowBadge(false)
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(serviceChannel)
        }
    }

    private fun updateNotification(song: Song?, isPlaying: Boolean) {
        if (song == null) {
            mediaSession?.isActive = false
            stopForeground(true)
            val manager = getSystemService(NotificationManager::class.java)
            manager.cancel(NOTIFICATION_ID)
            MusicWidgetProvider.updateAllWidgets(this, null, false)
            return
        }
        
        MusicWidgetProvider.updateAllWidgets(this, song, isPlaying)
        
        val songChanged = song.id != currentSong?.id
        currentSong = song

        if (songChanged) {
            currentArt = null // Clear old art
            // Show initial notification without art or with old art? 
            // Better show with null first to be responsive if it's a new song
            showNotification(song, isPlaying, null)
            
            updateJob?.cancel()
            updateJob = serviceScope.launch {
                val artBitmap = withContext(Dispatchers.IO) {
                    try {
                        val retriever = MediaMetadataRetriever()
                        retriever.setDataSource(this@MusicService, Uri.parse(song.uri))
                        val artBytes = retriever.embeddedPicture
                        retriever.release()
                        if (artBytes != null) BitmapFactory.decodeByteArray(artBytes, 0, artBytes.size) else null
                    } catch (e: Exception) { null }
                }
                currentArt = artBitmap
                showNotification(song, isPlaying, artBitmap)
            }
        } else {
            // Song didn't change, just update state/buttons
            showNotification(song, isPlaying, currentArt)
        }
    }

    private fun updatePlaybackState(isPlaying: Boolean) {
        val state = if (isPlaying) PlaybackStateCompat.STATE_PLAYING else PlaybackStateCompat.STATE_PAUSED
        val playbackState = PlaybackStateCompat.Builder()
            .setState(state, getCurrentPosition().toLong(), 1f, SystemClock.elapsedRealtime())
            .setActions(
                PlaybackStateCompat.ACTION_PLAY or
                PlaybackStateCompat.ACTION_PAUSE or
                PlaybackStateCompat.ACTION_SKIP_TO_NEXT or
                PlaybackStateCompat.ACTION_SKIP_TO_PREVIOUS or
                PlaybackStateCompat.ACTION_STOP or
                PlaybackStateCompat.ACTION_SEEK_TO or
                PlaybackStateCompat.ACTION_PLAY_PAUSE
            )
            .build()
        mediaSession?.setPlaybackState(playbackState)
    }

    private fun showNotification(song: Song, isPlaying: Boolean, artBitmap: Bitmap?) {
        updatePlaybackState(isPlaying)

        // Update MediaSession Metadata
        val metadata = MediaMetadataCompat.Builder()
            .putString(MediaMetadataCompat.METADATA_KEY_TITLE, song.title)
            .putString(MediaMetadataCompat.METADATA_KEY_ARTIST, song.artist)
            .putString(MediaMetadataCompat.METADATA_KEY_ALBUM, song.album)
            .putLong(MediaMetadataCompat.METADATA_KEY_DURATION, song.duration)
            .putBitmap(MediaMetadataCompat.METADATA_KEY_ALBUM_ART, artBitmap)
            .putBitmap(MediaMetadataCompat.METADATA_KEY_ART, artBitmap)
            .build()
        mediaSession?.setMetadata(metadata)
        mediaSession?.isActive = true

        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

        val playPauseAction = if (isPlaying) {
            NotificationCompat.Action(
                android.R.drawable.ic_media_pause, "Pause",
                getPendingIntent("ACTION_PAUSE")
            )
        } else {
            NotificationCompat.Action(
                android.R.drawable.ic_media_play, "Play",
                getPendingIntent("ACTION_PLAY")
            )
        }

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(song.title)
            .setContentText(song.artist)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setLargeIcon(artBitmap)
            .setContentIntent(pendingIntent)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(isPlaying)
            .setShowWhen(false)
            .setStyle(androidx.media.app.NotificationCompat.MediaStyle()
                .setMediaSession(mediaSession?.sessionToken)
                .setShowActionsInCompactView(0, 1, 2))
            .addAction(NotificationCompat.Action(android.R.drawable.ic_media_previous, "Previous", getPendingIntent("ACTION_PREVIOUS")))
            .addAction(playPauseAction)
            .addAction(NotificationCompat.Action(android.R.drawable.ic_media_next, "Next", getPendingIntent("ACTION_NEXT")))
            .build()

        if (isPlaying) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(NOTIFICATION_ID, notification, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        } else {
            stopForeground(false)
            val manager = getSystemService(NotificationManager::class.java)
            manager.notify(NOTIFICATION_ID, notification)
        }
    }

    private fun getPendingIntent(action: String): PendingIntent {
        val intent = Intent(this, MusicService::class.java).apply { this.action = action }
        return PendingIntent.getService(this, 0, intent, PendingIntent.FLAG_IMMUTABLE)
    }

    override fun onAudioFocusChange(focusChange: Int) {
        when (focusChange) {
            AudioManager.AUDIOFOCUS_LOSS -> {
                // Permanent loss of audio focus (e.g. another music player started)
                wasPlayingBeforeFocusLoss = false
                pauseMusic()
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                // Short-term loss (e.g. phone call, Instagram video)
                wasPlayingBeforeFocusLoss = mediaPlayer?.isPlaying == true
                pauseMusic()
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                // Short-term loss where we can just lower volume (e.g. navigation, notification)
                wasPlayingBeforeFocusLoss = mediaPlayer?.isPlaying == true
                mediaPlayer?.setVolume(0.2f, 0.2f)
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                // Re-gained audio focus
                mediaPlayer?.setVolume(1.0f, 1.0f)
                if (wasPlayingBeforeFocusLoss) {
                    resumeMusic()
                    wasPlayingBeforeFocusLoss = false
                }
            }
        }
    }

    private fun requestAudioFocus(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val playbackAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
            focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(playbackAttributes)
                .setAcceptsDelayedFocusGain(true)
                .setOnAudioFocusChangeListener(this)
                .build()
            audioManager.requestAudioFocus(focusRequest!!) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        } else {
            @Suppress("DEPRECATION")
            audioManager.requestAudioFocus(this, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        }
    }

    fun playMusic(song: Song) {
        if (!requestAudioFocus()) return
        
        currentSong = song // Set it immediately
        
        // Ensure service is started
        val intent = Intent(this, MusicService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }

        mediaPlayer?.release()
        mediaPlayer = MediaPlayer().apply {
            setDataSource(this@MusicService, Uri.parse(song.uri))
            setOnPreparedListener { 
                it.start()
                onStateChanged?.invoke(true)
                onPrepared?.invoke(it.audioSessionId)
                updateNotification(song, true)
            }
            setOnCompletionListener { 
                onSongCompleted?.invoke()
            }
            setOnErrorListener { _, _, _ ->
                onSongCompleted?.invoke()
                true
            }
            prepareAsync()
        }
    }

    fun pauseMusic() {
        mediaPlayer?.pause()
        onStateChanged?.invoke(false)
        updateNotification(currentSong, false)
    }

    fun resumeMusic() {
        if (requestAudioFocus()) {
            mediaPlayer?.start()
            onStateChanged?.invoke(true)
            updateNotification(currentSong, true)
        }
    }

    fun updateMetadata(song: Song?, isPlaying: Boolean) {
        updateNotification(song, isPlaying)
    }

    fun togglePlayPause() {
        if (mediaPlayer?.isPlaying == true) {
            pauseMusic()
        } else {
            resumeMusic()
        }
    }

    fun seekTo(pos: Int) {
        mediaPlayer?.seekTo(pos)
        updatePlaybackState(isPlaying())
    }

    fun stopForegroundService() {
        mediaPlayer?.stop()
        mediaPlayer?.release()
        mediaPlayer = null
        mediaSession?.isActive = false
        stopForeground(true)
        stopSelf()
    }

    fun isPlaying(): Boolean = mediaPlayer?.isPlaying ?: false
    fun getCurrentPosition(): Int = mediaPlayer?.currentPosition ?: 0
    fun getDuration(): Int = mediaPlayer?.duration ?: 0
    fun getAudioSessionId(): Int = mediaPlayer?.audioSessionId ?: 0

    override fun onBind(intent: Intent?): IBinder? {
        return if (intent?.action == "android.media.browse.MediaBrowserService") {
            super.onBind(intent)
        } else {
            binder
        }
    }
    
    inner class MusicBinder : Binder() {
        fun getService() = this@MusicService
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        if (!isPlaying()) {
            stopForegroundService()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        mediaPlayer?.release()
        mediaSession?.release()
    }
}

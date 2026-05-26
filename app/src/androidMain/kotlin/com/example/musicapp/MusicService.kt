package com.example.musicapp

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.media.AudioAttributes as AndroidAudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Binder
import android.os.Build
import android.os.IBinder
import androidx.annotation.OptIn
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.MediaStyleNotificationHelper
import androidx.media3.ui.PlayerNotificationManager
import kotlinx.coroutines.*

class MusicService : MediaSessionService() {

    companion object {
        private const val NOTIFICATION_ID = 1
        private const val NOTIFICATION_CHANNEL_ID = "music_player_channel"
        const val ACTION_PREVIOUS = "com.example.musicapp.PREVIOUS"
        const val ACTION_PLAY_PAUSE = "com.example.musicapp.PLAY_PAUSE"
        const val ACTION_NEXT = "com.example.musicapp.NEXT"
    }

    private var exoPlayer: ExoPlayer? = null
    private var mediaSession: MediaSession? = null
    private val binder = MusicBinder()
    private val serviceScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var fadeJob: Job? = null
    private var notificationManager: NotificationManager? = null
    private var audioManager: AudioManager? = null
    private var focusRequest: AudioFocusRequest? = null

    private val audioFocusChangeListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        val ignoreTransient = getSharedPreferences("MusicAppPrefs", MODE_PRIVATE)
            .getBoolean("ignore_audio_focus_loss", false)

        when (focusChange) {
            AudioManager.AUDIOFOCUS_LOSS -> pauseMusic() // Calls, other players
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                if (!ignoreTransient) pauseMusic()
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                exoPlayer?.volume = 0.3f
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                exoPlayer?.volume = 1f
                if (exoPlayer?.isPlaying == false && !ignoreTransient) {
                    resumeMusic()
                }
            }
        }
    }

    var onStateChanged: ((Boolean) -> Unit)? = null
    var onSongCompleted: (() -> Unit)? = null
    var onPrepared: ((Int) -> Unit)? = null
    var onNext: (() -> Unit)? = null
    var onPrevious: (() -> Unit)? = null
    var onSeek: ((Int) -> Unit)? = null

    private val actionReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                ACTION_PREVIOUS -> onPrevious?.invoke()
                ACTION_PLAY_PAUSE -> togglePlayPause()
                ACTION_NEXT -> onNext?.invoke()
            }
        }
    }

    @OptIn(UnstableApi::class)
    override fun onCreate() {
        super.onCreate()
        try {
            notificationManager = ContextCompat.getSystemService(this, NotificationManager::class.java)
            audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager

            // Create notification channel for Android 8+
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    NOTIFICATION_CHANNEL_ID,
                    "Music Player",
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Now playing music notifications"
                    setShowBadge(false)
                }
                notificationManager?.createNotificationChannel(channel)
            }

            val audioAttributes = AudioAttributes.Builder()
                .setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                .build()

            val ignoreFocus = getSharedPreferences("MusicAppPrefs", Context.MODE_PRIVATE)
                .getBoolean("ignore_audio_focus_loss", false)

            exoPlayer = ExoPlayer.Builder(this).build().apply {
                // If ignoreFocus is true, we handle focus manually to keep playing during transient loss
                setAudioAttributes(audioAttributes, !ignoreFocus) 
                setHandleAudioBecomingNoisy(true) // Pause on headphone unplug
                addListener(object : Player.Listener {
                    override fun onIsPlayingChanged(isPlaying: Boolean) {
                        onStateChanged?.invoke(isPlaying)
                        updateNotification()
                        if (isPlaying) {
                            startForegroundService()
                        } else {
                            if (playbackSuppressionReason != Player.PLAYBACK_SUPPRESSION_REASON_TRANSIENT_AUDIO_FOCUS_LOSS) {
                                stopForegroundService()
                            }
                        }
                    }

                    override fun onPlaybackStateChanged(playbackState: Int) {
                        android.util.Log.d("MusicService", "Playback state changed: $playbackState")
                        updateNotification()
                        if (playbackState == Player.STATE_ENDED) {
                            onSongCompleted?.invoke()
                        }
                    }

                    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                        updateNotification()
                    }
                })
            }
            
            val launchIntent = packageManager.getLaunchIntentForPackage(packageName)
                ?: Intent(this, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            val pendingIntent = PendingIntent.getActivity(
                this,
                0,
                launchIntent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )

            mediaSession = MediaSession.Builder(this, exoPlayer!!)
                .setSessionActivity(pendingIntent)
                .setCallback(object : MediaSession.Callback {
                    override fun onConnect(
                        session: MediaSession,
                        controller: MediaSession.ControllerInfo
                    ): MediaSession.ConnectionResult {
                        val playerCommands = MediaSession.ConnectionResult.DEFAULT_PLAYER_COMMANDS.buildUpon()
                            .add(Player.COMMAND_SEEK_TO_NEXT)
                            .add(Player.COMMAND_SEEK_TO_PREVIOUS)
                            .add(Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)
                            .add(Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM)
                            .build()
                        return MediaSession.ConnectionResult.accept(
                            MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS,
                            playerCommands
                        )
                    }

                    override fun onMediaButtonEvent(
                        session: MediaSession,
                        controllerInfo: MediaSession.ControllerInfo,
                        intent: Intent
                    ): Boolean {
                        val keyEvent = intent.getParcelableExtra<android.view.KeyEvent>(Intent.EXTRA_KEY_EVENT)
                        if (keyEvent?.action == android.view.KeyEvent.ACTION_DOWN) {
                            when (keyEvent.keyCode) {
                                android.view.KeyEvent.KEYCODE_MEDIA_NEXT -> { onNext?.invoke(); return true }
                                android.view.KeyEvent.KEYCODE_MEDIA_PREVIOUS -> { onPrevious?.invoke(); return true }
                                android.view.KeyEvent.KEYCODE_MEDIA_PLAY -> { resumeMusic(); return true }
                                android.view.KeyEvent.KEYCODE_MEDIA_PAUSE -> { pauseMusic(); return true }
                                android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> { togglePlayPause(); return true }
                            }
                        }
                        return super.onMediaButtonEvent(session, controllerInfo, intent)
                    }
                })
                .build()

            val intentFilter = IntentFilter().apply {
                addAction(ACTION_PREVIOUS)
                addAction(ACTION_PLAY_PAUSE)
                addAction(ACTION_NEXT)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                registerReceiver(actionReceiver, intentFilter, Context.RECEIVER_EXPORTED)
            } else {
                @Suppress("UnspecifiedRegisterReceiverFlag")
                registerReceiver(actionReceiver, intentFilter)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            android.util.Log.e("MusicService", "Failed to create MusicService: ${e.message}")
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        super.onStartCommand(intent, flags, startId)
        return START_STICKY
    }

    fun playMusic(song: Song) {
        requestAudioFocus()
        val metadata = androidx.media3.common.MediaMetadata.Builder()
            .setTitle(song.title)
            .setArtist(song.artist)
            .setAlbumTitle(song.album)
            .setArtworkUri(if (song.customArt.isNullOrEmpty()) null else android.net.Uri.parse(song.customArt))
            .build()

        val mediaItem = MediaItem.Builder()
            .setUri(song.uri)
            .setMediaMetadata(metadata)
            .setMediaId(song.id.toString())
            .build()

        setCurrentSongForNotification(song)
        exoPlayer?.setMediaItem(mediaItem)
        exoPlayer?.prepare()
        
        // Плавно започване
        exoPlayer?.volume = 0f
        exoPlayer?.play()
        serviceScope.launch { fadeVolumeInternal(1f, 1000) }
    }

    fun pauseMusic() {
        serviceScope.launch {
            fadeVolumeInternal(0f, 400) // Плавно затихване
            exoPlayer?.pause()
        }
    }

    fun resumeMusic() {
        exoPlayer?.volume = 0f // Започваме от тишина
        exoPlayer?.play()
        serviceScope.launch {
            fadeVolumeInternal(1f, 400) // Плавно усилване
        }
    }

    private suspend fun fadeVolumeInternal(target: Float, durationMs: Long) {
        val startVol = exoPlayer?.volume ?: 1f
        val steps = 20
        val delayTime = (durationMs / steps).coerceAtLeast(1L)
        val stepSize = (target - startVol) / steps
        
        for (i in 1..steps) {
            exoPlayer?.volume = (startVol + (stepSize * i)).coerceIn(0f, 1f)
            delay(delayTime)
        }
        exoPlayer?.volume = target
    }

    fun setVolume(volume: Float) {
        exoPlayer?.volume = volume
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
        // Media3 handles metadata via MediaItem and MediaSession automatically.
        // Parameters used to satisfy analyzer.
        val _song = song
        val _isPlaying = isPlaying
    }

    private fun startForegroundService() {
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun stopForegroundService() {
        stopForeground(STOP_FOREGROUND_DETACH)
    }

    private fun updateNotification() {
        notificationManager?.notify(NOTIFICATION_ID, buildNotification())
    }

    @OptIn(UnstableApi::class)
    private fun buildNotification(): android.app.Notification {
        val song = getCurrentSongForNotification()
        val isPlaying = exoPlayer?.isPlaying ?: false

        // Open the app when clicking the notification
        val launchIntent = packageManager.getLaunchIntentForPackage(packageName)
            ?: Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
        val pendingIntent = PendingIntent.getActivity(
            this, 0, launchIntent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val previousIntent = PendingIntent.getBroadcast(
            this, 1, Intent(ACTION_PREVIOUS),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val playPauseIntent = PendingIntent.getBroadcast(
            this, 2, Intent(ACTION_PLAY_PAUSE),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val nextIntent = PendingIntent.getBroadcast(
            this, 3, Intent(ACTION_NEXT),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val builder = NotificationCompat.Builder(this, NOTIFICATION_CHANNEL_ID)
            .setContentTitle(song?.title ?: "No song playing")
            .setContentText(song?.artist ?: "Unknown Artist")
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentIntent(pendingIntent)
            .setCategory(NotificationCompat.CATEGORY_TRANSPORT)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setSilent(true) // Don't beep on every state change
            .setOngoing(isPlaying) // Prevent swiping away while playing
            .addAction(android.R.drawable.ic_media_previous, "Previous", previousIntent)
            .addAction(
                if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
                if (isPlaying) "Pause" else "Play",
                playPauseIntent
            )
            .addAction(android.R.drawable.ic_media_next, "Next", nextIntent)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)

        mediaSession?.let {
            builder.setStyle(
                MediaStyleNotificationHelper.MediaStyle(it)
                    .setShowActionsInCompactView(0, 1, 2)
            )
        }

        return builder.build()
    }

    private fun requestAudioFocus() {
        val ignoreFocus = getSharedPreferences("MusicAppPrefs", Context.MODE_PRIVATE)
            .getBoolean("ignore_audio_focus_loss", false)
        if (!ignoreFocus) return // ExoPlayer handles it automatically

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val playbackAttributes = AndroidAudioAttributes.Builder()
                .setUsage(AndroidAudioAttributes.USAGE_MEDIA)
                .setContentType(AndroidAudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
            focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(playbackAttributes)
                .setAcceptsDelayedFocusGain(true)
                .setOnAudioFocusChangeListener(audioFocusChangeListener)
                .build()
            audioManager?.requestAudioFocus(focusRequest!!)
        } else {
            @Suppress("DEPRECATION")
            audioManager?.requestAudioFocus(
                audioFocusChangeListener,
                AudioManager.STREAM_MUSIC,
                AudioManager.AUDIOFOCUS_GAIN
            )
        }
    }

    private var currentSongForNotification: Song? = null
    fun setCurrentSongForNotification(song: Song?) {
        currentSongForNotification = song
        updateNotification()
    }

    private fun getCurrentSongForNotification(): Song? = currentSongForNotification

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

    override fun onTaskRemoved(rootIntent: Intent?) {
        // Stop service if music is not playing when app is swiped away
        if (exoPlayer?.isPlaying == false) {
            stopSelf()
        }
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        serviceScope.cancel()
        try {
            unregisterReceiver(actionReceiver)
        } catch (e: Exception) { e.printStackTrace() }

        try {
            exoPlayer?.run {
                stop()
                release()
            }
            exoPlayer = null
        } catch (e: Exception) { e.printStackTrace() }

        try {
            mediaSession?.release()
        } catch (e: Exception) { e.printStackTrace() }
        mediaSession = null

        stopForegroundService()
        super.onDestroy()
    }
}

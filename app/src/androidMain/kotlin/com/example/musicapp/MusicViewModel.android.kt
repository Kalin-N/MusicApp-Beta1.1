package com.example.musicapp

import android.annotation.SuppressLint
import android.app.Application
import android.content.ComponentName
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.media.MediaMetadataRetriever
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.Visualizer
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.provider.MediaStore
import android.widget.Toast
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Celebration
import androidx.compose.material.icons.filled.Church
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Nightlife
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Speaker
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material.icons.filled.Work
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.firestore.firestore
import io.ktor.client.request.*
import io.ktor.client.statement.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.URL

actual class MusicViewModel(private val app: Application) : AndroidViewModel(app) {
    private val prefs = app.getSharedPreferences("MusicAppPrefs", Context.MODE_PRIVATE)
    
    override fun onCleared() {
        super.onCleared()
        visualizer?.release()
        visualizer = null
        if (isBound) {
            app.unbindService(serviceConnection)
            isBound = false
        }
    }

    actual fun saveAutoScan(enabled: Boolean) {
        autoScan.value = enabled
        prefs.edit().putBoolean("auto_scan", enabled).apply()
    }
    
    actual val currentUserEmail: MutableState<String?> = mutableStateOf(prefs.getString("last_user_email", null))
    actual val currentUserName: MutableState<String?> = mutableStateOf(prefs.getString("last_user_name", null))
    actual val currentUserJoinedDate: MutableState<String?> = mutableStateOf(prefs.getString("user_joined_${currentUserEmail.value}", null))
    actual val isLoginVisible: MutableState<Boolean> = mutableStateOf(false) // Disabled for now
    actual val cloudSuggestion: MutableState<Song?> = mutableStateOf(null)
    actual val cloudPosition: MutableState<Float> = mutableFloatStateOf(0f)
    actual val isFileServerRunning: MutableState<Boolean> = mutableStateOf(false)
    actual val localIpAddress: MutableState<String> = mutableStateOf("Unknown")
    actual val isDesktop: Boolean = false
    actual val globalSearchQuery: MutableState<String> = mutableStateOf("")
    actual val computerSongs: SnapshotStateList<Song> = mutableStateListOf()
    actual val scannedFolders: SnapshotStateList<String> = mutableStateListOf()

    actual val isAdaptivePlayerEnabled: MutableState<Boolean> = mutableStateOf(false)
    actual val miniPlayerOffset: MutableState<Pair<Float, Float>> = mutableStateOf(Pair(20f, 20f))
    actual val miniPlayerWidth: MutableState<Float> = mutableStateOf(200f)
    actual val playlistSuggestions: SnapshotStateList<Song> = mutableStateListOf()
    actual val isSuggestionsLoading: MutableState<Boolean> = mutableStateOf(false)

    actual val currentLibraryView: MutableState<String> = mutableStateOf("CATEGORIES")
    actual val currentFolderView: MutableState<String> = mutableStateOf("LIST")
    actual val selectedTab: MutableState<Int> = mutableIntStateOf(0)
    actual val scrollToSongId: MutableState<Long?> = mutableStateOf(null)
    actual val volume: MutableState<Float> = mutableFloatStateOf(prefs.getFloat("player_volume", 1f))
    actual val isNowPlayingFull: MutableState<Boolean> = mutableStateOf(value = false)
    actual val currentSong: MutableState<Song?> = mutableStateOf(null)
    actual val isPlaying: MutableState<Boolean> = mutableStateOf(false)
    actual val playerPosition: MutableState<Float> = mutableFloatStateOf(0f)
    actual val playerDuration: MutableState<Float> = mutableFloatStateOf(0f)
    actual val isShuffle: MutableState<Boolean> = mutableStateOf(prefs.getBoolean("is_shuffle", false))
    actual val repeatMode: MutableState<String> = mutableStateOf(prefs.getString("repeat_mode", "OFF") ?: "OFF") 
    actual val isQueueVisible: MutableState<Boolean> = mutableStateOf(false)
    actual val playingSource: MutableState<String?> = mutableStateOf(null)
    actual val playingFolderName: MutableState<String?> = mutableStateOf(null)

    actual val currentLyrics: MutableState<String?> = mutableStateOf(null)
    actual val syncedLyrics: SnapshotStateList<Pair<Long, String>> = mutableStateListOf()
    actual val isLyricsLoading: MutableState<Boolean> = mutableStateOf(false)
    actual val isLyricsVisible: MutableState<Boolean> = mutableStateOf(false)

    private fun getLyricsKey(song: Song): String = "lyrics_id_${song.id}"
    private fun getLyricsFallbackKey(song: Song): String {
        val stableId = (song.title + song.artist).lowercase().replace(Regex("[^a-z0-9]"), "")
        return "lyrics_v2_$stableId"
    }

    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var visualizer: Visualizer? = null
    actual val isEqualizerEnabled: MutableState<Boolean> = mutableStateOf(prefs.getBoolean("eq_enabled", false))
    actual val bassBoostLevel: MutableState<Int> = mutableIntStateOf(prefs.getInt("bass_boost", 0))
    actual val selectedPreset: MutableState<String> = mutableStateOf(prefs.getString("eq_preset", "Normal") ?: "Normal")
    actual val isEqDialogVisible: MutableState<Boolean> = mutableStateOf(false)
    actual val isHistoryVisible: MutableState<Boolean> = mutableStateOf(false)

    actual val selectedGenreFilter: MutableState<String?> = mutableStateOf(null)
    actual val isFilterDialogVisible: MutableState<Boolean> = mutableStateOf(false)

    actual val filteredSongs: SnapshotStateList<Song> = mutableStateListOf()
    actual val folders: SnapshotStateList<Folder> = mutableStateListOf()
    actual val artists: SnapshotStateList<Artist> = mutableStateListOf()
    actual val albums: SnapshotStateList<Album> = mutableStateListOf()
    actual val genres: SnapshotStateList<Genre> = mutableStateListOf()
    actual val favoriteSongs: SnapshotStateList<Song> = mutableStateListOf()
    actual val playlists: SnapshotStateList<Playlist> = mutableStateListOf()
    actual val categoryOrder: SnapshotStateList<String> = mutableStateListOf()

    actual val currentLanguage: MutableState<String> = mutableStateOf(prefs.getString("lang", "English") ?: "English")
    actual val isLanguageDialogVisible: MutableState<Boolean> = mutableStateOf(false)
    actual val sleepTimerValue: MutableState<Float> = mutableFloatStateOf(0f)
    actual val isSleepTimerActive: MutableState<Boolean> = mutableStateOf(false)
    actual val isSleepTimerDialogVisible: MutableState<Boolean> = mutableStateOf(false)
    actual val sleepTimerRemaining: MutableState<String> = mutableStateOf("")
    actual val autoScan: MutableState<Boolean> = mutableStateOf(prefs.getBoolean("auto_scan", true))
    actual val darkMode: MutableState<Boolean> = mutableStateOf(prefs.getBoolean("dark_mode", true))
    actual val filterShortTracks: MutableState<Boolean> = mutableStateOf(prefs.getBoolean("filter_short_tracks", false))
    actual val filterNoMetadata: MutableState<Boolean> = mutableStateOf(prefs.getBoolean("filter_no_metadata", false))
    actual val ignoreAudioFocusLoss: MutableState<Boolean> = mutableStateOf(prefs.getBoolean("ignore_audio_focus_loss", false))
    actual val randomPreviousOnShuffle: MutableState<Boolean> = mutableStateOf(prefs.getBoolean("random_previous_on_shuffle", false))
    actual val isCookingModeActive: MutableState<Boolean> = mutableStateOf(prefs.getBoolean("cooking_mode", false))
    actual val isSleepModeActive: MutableState<Boolean> = mutableStateOf(prefs.getBoolean("sleep_mode", false))
    actual val isFocusModeActive: MutableState<Boolean> = mutableStateOf(prefs.getBoolean("focus_mode", false))
    actual val modesOrder: SnapshotStateList<String> = mutableStateListOf()

    actual val currentSortOrder: MutableState<String> = mutableStateOf(prefs.getString("sort_order", "Name A-Z") ?: "Name A-Z")
    actual val isSortDialogVisible: MutableState<Boolean> = mutableStateOf(false)
    actual val artistSortOrder: MutableState<String> = mutableStateOf(prefs.getString("artist_sort_order", "Name") ?: "Name")
    actual val isArtistSortDialogVisible: MutableState<Boolean> = mutableStateOf(false)
    actual val albumSortOrder: MutableState<String> = mutableStateOf(prefs.getString("album_sort_order", "Name") ?: "Name")
    actual val isAlbumSortDialogVisible: MutableState<Boolean> = mutableStateOf(false)

    actual val isShareDialogVisible: MutableState<Boolean> = mutableStateOf(false)
    actual val isReviewSuspiciousVisible: MutableState<Boolean> = mutableStateOf(false)
    actual val suspiciousTracks: SnapshotStateList<Song> = mutableStateListOf()
    actual val isFolderMenuVisible: MutableState<Boolean> = mutableStateOf(false)
    actual val isPlaylistMenuVisible: MutableState<Boolean> = mutableStateOf(false)
    actual val folderToManage: MutableState<Folder?> = mutableStateOf(null)
    actual val playlistToManage: MutableState<Playlist?> = mutableStateOf(null)
    actual val songToAddToPlaylist: MutableState<Song?> = mutableStateOf(null)
    actual val songToEdit: MutableState<Song?> = mutableStateOf(null)
    val allSongsMasterList: SnapshotStateList<Song> = mutableStateListOf()
    actual val onlineSongs: SnapshotStateList<Song> = mutableStateListOf()
    actual val isOnlineSearching: MutableState<Boolean> = mutableStateOf(false)
    actual val songToShare: MutableState<Song?> = mutableStateOf(null)

    actual val isRecognizing: MutableState<Boolean> = mutableStateOf(false)
    actual val recognitionResult: MutableState<String?> = mutableStateOf(null)

    actual val selectedFolder: MutableState<Folder?> = mutableStateOf(null)
    actual val selectedAlbum: MutableState<Album?> = mutableStateOf(null)
    actual val selectedArtist: MutableState<Artist?> = mutableStateOf(null)
    actual val selectedGenreObject: MutableState<Genre?> = mutableStateOf(null)
    actual val selectedPlaylist: MutableState<Playlist?> = mutableStateOf(null)
    actual val selectedSmartPlaylist: MutableState<Playlist?> = mutableStateOf(null)
    actual val smartPlaylists: SnapshotStateList<Playlist> = mutableStateListOf()
    actual val playbackHistory: SnapshotStateList<Song> = mutableStateListOf()
    actual val archivedSongIds: SnapshotStateList<Long> = mutableStateListOf()
    actual val playCounts: androidx.compose.runtime.snapshots.SnapshotStateMap<Long, Int> = androidx.compose.runtime.mutableStateMapOf()
    actual val skipCounts: androidx.compose.runtime.snapshots.SnapshotStateMap<Long, Int> = androidx.compose.runtime.mutableStateMapOf()
    actual val isDuplicateDialogVisible: MutableState<Boolean> = mutableStateOf(false)
    actual val isSkipDetectionDialogVisible: MutableState<Boolean> = mutableStateOf(false)
    actual val songToReviewForDeletion: MutableState<Song?> = mutableStateOf(null)
    actual val visualizerData: SnapshotStateList<Float> = mutableStateListOf<Float>().apply { repeat(45) { add(0.1f) } }
    actual val visualizerStyle: MutableState<String> = mutableStateOf(prefs.getString("visualizer_style", "Classic") ?: "Classic")
    actual val duplicateGroups: SnapshotStateList<List<Song>> = mutableStateListOf()
    actual val eqPresets: SnapshotStateList<String> = mutableStateListOf()

    private var musicService: MusicService? = null
    private var isBound = false

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val binder = service as MusicService.MusicBinder
            musicService = binder.getService()
            isBound = true
            musicService?.onStateChanged = { playing ->
                isPlaying.value = playing
                if (playing) {
                    startProgressUpdates()
                } else {
                    // Reset visualizer to flatline when paused
                    for (i in visualizerData.indices) {
                        visualizerData[i] = 0.1f
                    }
                }
                musicService?.updateMetadata(currentSong.value, playing)
            }
            musicService?.onSongCompleted = { nextSong() }
            musicService?.onPrepared = { sessionId -> setupAudioEffects(sessionId) }
            musicService?.onNext = { nextSong() }
            musicService?.onPrevious = { previousSong() }
            musicService?.onSeek = { pos -> playerPosition.value = pos.toFloat() }
        }
        override fun onServiceDisconnected(name: ComponentName?) {
            musicService = null
            isBound = false
        }
    }

    private var progressJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var originalQueue: List<Song> = emptyList()
    actual val currentQueue: SnapshotStateList<Song> = mutableStateListOf()

    init {
        loadCategoryOrder()
        loadModesOrder()
        loadPlayCounts()
        loadArchivedSongs()
        checkOnlineCategory()
        if (folders.isEmpty()) folders.add(Folder("My Music", emptyList(), "My Music"))
        loadUserFavorites()
        loadUserPlaylists()
        loadSongsFromCache()
        bindMusicService()
        
        // Синхронизираме системния звук със запазения в приложението при старт
        setPhoneVolume(volume.value)
        
        currentUserEmail.value?.let { loadUserDataFromCloud(it) }
        
        // Auto-scan moved to MainActivity after permissions are granted
        /*
        if (autoScan.value) {
            scanForMusic()
        }
        */
    }

    private fun loadSongsFromCache() {
        val cached = prefs.getString("cached_songs", null) ?: return
        try {
            val arr = JSONArray(cached)
            val songs = mutableListOf<Song>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                songs.add(Song(id = obj.getLong("id"), title = obj.getString("title"), artist = obj.getString("artist"), album = obj.getString("album"), genre = obj.optString("genre", "Unknown"), duration = obj.getLong("duration"), path = obj.getString("path"), uri = obj.getString("uri"), isVideo = obj.getBoolean("isVideo"), dateAdded = obj.optLong("dateAdded", System.currentTimeMillis())))
            }
            if (songs.isNotEmpty()) updateMusicCollections(songs)
        } catch (e: Exception) { e.printStackTrace() }
    }

    private fun saveSongsToCache(songs: List<Song>) {
        try {
            val arr = JSONArray()
            songs.forEach { song ->
                val obj = JSONObject()
                obj.put("id", song.id); obj.put("title", song.title); obj.put("artist", song.artist); obj.put("album", song.album); obj.put("genre", song.genre); obj.put("duration", song.duration); obj.put("path", song.path); obj.put("uri", song.uri); obj.put("isVideo", song.isVideo); obj.put("dateAdded", song.dateAdded)
                arr.put(obj)
            }
            prefs.edit().putString("cached_songs", arr.toString()).apply()
        } catch (e: Exception) { e.printStackTrace() }
    }

    actual fun updateArtistMetadata(artist: Artist, newImage: String?) {
        val norm = artist.name.lowercase()
        val editor = prefs.edit()
        if (newImage == null) editor.remove("artist_art_$norm") else editor.putString("artist_art_$norm", newImage)
        editor.apply()
        scanForMusic()
    }

    private fun loadArchivedSongs() {
        val set = prefs.getStringSet("archived_songs", emptySet()) ?: emptySet()
        archivedSongIds.clear()
        archivedSongIds.addAll(set.map { it.toLong() })
    }

    private fun saveArchivedSongs() {
        prefs.edit().putStringSet("archived_songs", archivedSongIds.map { it.toString() }.toSet()).apply()
    }

    actual fun archiveSong(song: Song) {
        if (!archivedSongIds.contains(song.id)) {
            archivedSongIds.add(song.id)
            saveArchivedSongs()
            // Reset skip count when archiving
            skipCounts[song.id] = 0
            savePlayCounts()
            
            // Ако е текущата песен, пускаме следващата
            if (currentSong.value?.id == song.id) {
                val idx = currentQueue.indexOfFirst { it.id == song.id }
                if (idx != -1 && currentQueue.size > 1) {
                    val nextIdx = (idx + 1) % currentQueue.size
                    playSong(currentQueue[nextIdx], emptyList(), playingSource.value, playingFolderName.value)
                } else {
                    stopPlayback()
                    currentSong.value = null
                }
            }

            // Махаме я от текущата опашка
            currentQueue.removeIf { it.id == song.id }
            
            scanForMusic() // This will filter out the archived song
        }
    }

    actual fun unarchiveSong(song: Song) {
        if (archivedSongIds.contains(song.id)) {
            archivedSongIds.remove(song.id)
            saveArchivedSongs()
            scanForMusic() // This will bring the song back
        }
    }

    @SuppressLint("SuspiciousIndentation")
    private fun updateMusicCollections(result: List<Song>) {
        val nonArchived = result.filter { !archivedSongIds.contains(it.id) }
        applySort(nonArchived)
        folders.clear()
        val folderOverrides = prefs.getStringSet("folder_name_overrides", emptySet())?.associate { val parts = it.split("::"); parts[0] to parts.getOrNull(1) } ?: emptyMap()
        nonArchived.groupBy { try { if (it.path.isNotEmpty()) File(it.path).parentFile?.name else { val uri = Uri.parse(it.uri); uri.lastPathSegment?.substringBeforeLast("/") ?: it.album } } catch (e: Exception) { null } ?: "Music" }.forEach { (n, s) -> val displayName = folderOverrides[n] ?: n; folders.add(Folder(displayName, s, n)) }
        if (folders.isEmpty()) folders.add(Folder("My Music", emptyList(), "My Music"))
        artists.clear()
        val artistToSongs = mutableMapOf<String, MutableList<Song>>()
        val nameNormToDisplay = mutableMapOf<String, String>()
        nonArchived.forEach { song ->
            val individualArtists = song.artist.split(Regex("[,;&]|\\sfeat\\.\\s|\\sft\\.\\s", RegexOption.IGNORE_CASE))
                .asSequence()
                .map { it.trim() }
                .filter { it.isNotEmpty() && (it.lowercase() != "various artists") }
                .toList()
            individualArtists.forEach { name ->
                val norm = name.lowercase(); artistToSongs.getOrPut(norm) { mutableListOf() }.add(song)
                val currentBest = nameNormToDisplay[norm]
                if (currentBest == null || name.length < currentBest.length) nameNormToDisplay[norm] = name
            }
        }
        val artistGroups = artistToSongs.map { (norm, songs) -> val custom = prefs.getString("artist_art_$norm", null); Artist(nameNormToDisplay[norm] ?: norm, songs.distinctBy { it.id }, custom) }
        artists.addAll(artistGroups)
        applyArtistSort()
        albums.clear(); nonArchived.groupBy { it.album }.forEach { (n, s) -> albums.add(Album(n, s.firstOrNull()?.artist ?: "Unknown", s)) }
        applyAlbumSort()
        genres.clear()
        val targetGenreNames = listOf("Rap", "Pop", "Rock", "Jazz", "Classical", "Electronic", "Hip Hop", "Phonk", "Lo-fi")
        val groupedGenres = nonArchived.groupBy { song -> val songGenre = song.genre.lowercase().replace("-", " ").trim(); targetGenreNames.find { target -> val normalizedTarget = target.lowercase(); songGenre == normalizedTarget || (normalizedTarget.length > 3 && songGenre.contains(normalizedTarget)) } ?: "Other" }
        targetGenreNames.forEach { name -> val normalizedName = name.lowercase(); val songs = groupedGenres[name] ?: groupedGenres.entries.find { it.key.lowercase() == normalizedName }?.value; if (songs != null) genres.add(Genre(name, songs)) }
        val otherSongs = nonArchived.filter { song -> val songGenre = song.genre.lowercase().replace("-", " ").trim(); targetGenreNames.none { target -> val normalizedTarget = target.lowercase(); songGenre == normalizedTarget || (normalizedTarget.length > 3 && songGenre.contains(normalizedTarget)) } }
        if (otherSongs.isNotEmpty()) genres.add(Genre("Other", otherSongs))
        loadUserFavorites(); loadUserPlaylists()
        
        // Auto-mirror folders to playlists
        folders.forEach { folder ->
            if (folder.songs.isNotEmpty()) {
                val existing = playlists.find { it.name == folder.name }
                if (existing == null) {
                    playlists.add(Playlist(name = folder.name, songs = folder.songs))
                } else {
                    // Update songs to keep in sync with physical folder
                    val idx = playlists.indexOf(existing)
                    if (idx != -1) {
                        playlists[idx] = existing.copy(songs = folder.songs)
                    }
                }
            }
        }
        saveUserPlaylists()

        generateSmartPlaylists(nonArchived)
        selectedFolder.value?.let { current -> folders.find { it.name == current.name }?.let { selectedFolder.value = it } }
        selectedArtist.value?.let { current -> artists.find { it.name == current.name }?.let { selectedArtist.value = it } }
        selectedAlbum.value?.let { current -> albums.find { it.name == current.name }?.let { selectedAlbum.value = it } }
        selectedGenreObject.value?.let { current -> genres.find { it.name == current.name }?.let { selectedGenreObject.value = it } }
        selectedPlaylist.value?.let { current -> playlists.find { it.id == current.id }?.let { selectedPlaylist.value = it } }
        if (currentSong.value == null || !isPlaying.value) {
            val lastId = prefs.getLong("last_song_id", -1)
                if (lastId != -1L) {
                    val lastSong = result.find { it.id == lastId }
                    if (lastSong != null) {
                        val lastSource = prefs.getString("last_source", null)
                        val lastFolder = prefs.getString("last_folder", null)
                        
                        currentSong.value = lastSong
                        playingSource.value = lastSource
                        playingFolderName.value = lastFolder
                        
                        // FIX: Restore the correct queue based on source/folder
                        var restoredQueue = result.toList()
                        if (lastFolder != null) {
                            val folder = folders.find { it.originalPath == lastFolder || it.name == lastFolder }
                            if (folder != null) restoredQueue = folder.songs
                        } else if (lastSource != null) {
                            when (lastSource) {
                                Res.all_songs -> restoredQueue = filteredSongs.toList()
                                Res.favorites -> restoredQueue = favoriteSongs.toList()
                                else -> {
                                    restoredQueue = artists.find { it.name == lastSource }?.songs
                                        ?: albums.find { it.name == lastSource }?.songs
                                        ?: playlists.find { it.name == lastSource }?.songs
                                        ?: smartPlaylists.find { it.name == lastSource }?.songs
                                        ?: filteredSongs.toList()
                                }
                            }
                        }
                        
                        originalQueue = restoredQueue
                        updateQueue()
                        playerDuration.value = lastSong.duration.toFloat()
                        if (currentSong.value?.id == lastSong.id) playerPosition.value = prefs.getFloat("last_pos", 0f)
                        fetchLyrics(lastSong)
                    }
                }
        }
    }

    private fun generateSmartPlaylists(songs: List<Song>) {
        smartPlaylists.clear()
        val recent = songs.sortedByDescending { it.dateAdded }.take(20)
        if (recent.isNotEmpty()) smartPlaylists.add(Playlist(name = "Recently Added", songs = recent))
        val funKeywords = listOf("party", "happy", "dance", "love", "fun", "summer", "club", "up", "disco", "pop", "electronic", "dance")
        val funSongs = songs.filter { s -> funKeywords.any { k -> s.title.contains(k, true) || s.artist.contains(k, true) || s.genre.contains(k, true) } }
        if (funSongs.isNotEmpty()) smartPlaylists.add(Playlist(name = "Fun & Party", songs = funSongs))
        val sadKeywords = listOf("sad", "alone", "cry", "blue", "lost", "rain", "dark", "heart", "tears", "pain", "blues", "acoustic")
        val sadSongs = songs.filter { s -> sadKeywords.any { k -> s.title.contains(k, true) || s.artist.contains(k, true) || s.genre.contains(k, true) } }
        if (sadSongs.isNotEmpty()) smartPlaylists.add(Playlist(name = "Sad & Deep", songs = sadSongs))
        val chillKeywords = listOf("chill", "relax", "calm", "lofi", "ambient", "slow", "mood", "sleep", "easy", "jazz", "classical")
        val chillSongs = songs.filter { s -> chillKeywords.any { k -> s.title.contains(k, true) || s.artist.contains(k, true) || s.genre.contains(k, true) } }
        if (chillSongs.isNotEmpty()) smartPlaylists.add(Playlist(name = "Chill & Relax", songs = chillSongs))
        val workoutKeywords = listOf("workout", "gym", "power", "run", "fast", "beast", "strong", "energy", "pump", "rock", "metal", "hip hop", "rap", "phonk")
        val workoutSongs = songs.filter { s -> workoutKeywords.any { k -> s.title.contains(k, true) || s.artist.contains(k, true) || s.genre.contains(k, true) } }
        if (workoutSongs.isNotEmpty()) smartPlaylists.add(Playlist(name = "Aggressive Sigma Workout", songs = workoutSongs))
        val nightKeywords = listOf("night", "drive", "dark", "neon", "retro", "synth", "wave", "slow", "mood", "deep", "midnight")
        val nightSongs = songs.filter { s -> nightKeywords.any { k -> s.title.contains(k, true) || s.artist.contains(k, true) || s.genre.contains(k, true) } }
        if (nightSongs.isNotEmpty()) smartPlaylists.add(Playlist(name = "Midnight Sigma Drive", songs = nightSongs))
        val focusKeywords = listOf("focus", "grind", "study", "work", "ambient", "classic", "lofi", "piano", "instrumental")
        val focusSongs = songs.filter { s -> focusKeywords.any { k -> s.title.contains(k, true) || s.artist.contains(k, true) || s.genre.contains(k, true) } }
        if (focusSongs.isNotEmpty()) smartPlaylists.add(Playlist(name = "Sigma Grind (Focus)", songs = focusSongs))
    }

    private fun bindMusicService() {
        try {
            Intent(app, MusicService::class.java).also { intent ->
                app.bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE)
            }
        } catch (e: Exception) {
            e.printStackTrace()
            android.util.Log.e("MusicViewModel", "Critical: Could not bind MusicService")
        }
    }

    private fun loadCategoryOrder() {
        val default = "All Songs,Artists,Albums,Genres,Favorites,Playlists,Smart Playlists,Modes,Archived"
        val saved = prefs.getString("category_order", default) ?: default
        categoryOrder.clear(); val list = saved.split(",").toMutableList()
        if (!list.contains("Smart Playlists")) list.add("Smart Playlists")
        if (!list.contains("Modes")) list.add("Modes")
        if (!list.contains("Archived")) list.add("Archived")
        if (!list.contains("Genres")) { val idx = list.indexOf("Albums"); if (idx != -1) list.add(idx + 1, "Genres") else list.add("Genres") }
        prefs.edit().putString("category_order", list.joinToString(",")).apply()
        categoryOrder.addAll(list)
    }

    private fun loadModesOrder() {
        val default = "Cooking,Sleep,Focus"
        val saved = prefs.getString("modes_order", default) ?: default
        modesOrder.clear()
        modesOrder.addAll(saved.split(",").filter { it != "Gym" })
    }

    private fun saveModesOrder() = prefs.edit().putString("modes_order", modesOrder.joinToString(",")).apply()

    actual fun swapModes(i: Int, j: Int) {
        if (i in modesOrder.indices && j in modesOrder.indices) {
            val temp = modesOrder[i]
            modesOrder[i] = modesOrder[j]
            modesOrder[j] = temp
            saveModesOrder()
        }
    }

    private fun saveCategoryOrder() = prefs.edit().putString("category_order", categoryOrder.joinToString(",")).apply()

    private fun checkOnlineCategory() { if (!categoryOrder.contains("Online Search")) { categoryOrder.add("Online Search"); saveCategoryOrder() } }

    actual fun swapCategories(i: Int, j: Int) { if (i in categoryOrder.indices && j in categoryOrder.indices) { val temp = categoryOrder[i]; categoryOrder[i] = categoryOrder[j]; categoryOrder[j] = temp; saveCategoryOrder() } }
    actual fun moveCategoryUp(index: Int) { if (index > 0) { val cat = categoryOrder.removeAt(index); categoryOrder.add(index - 1, cat); saveCategoryOrder() } }
    actual fun moveCategoryDown(index: Int) { if (index < categoryOrder.size - 1) { val cat = categoryOrder.removeAt(index); categoryOrder.add(index + 1, cat); saveCategoryOrder() } }

    actual fun register(email: String, pass: String, name: String) {
        /*
        val e = email.trim().lowercase(); val n = name.trim(); val p = pass.trim()
        if (e.isNotEmpty() && p.isNotEmpty() && n.isNotEmpty()) {
            viewModelScope.launch {
                try {
                    Firebase.auth.createUserWithEmailAndPassword(e, p)
                    Firebase.auth.currentUser?.updateProfile(displayName = n)
                    login(e, p)
                } catch (ex: Exception) {
                    Toast.makeText(app, "Register failed: ${ex.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
        */
    }

    actual fun login(email: String, pass: String) {
        /*
        val e = email.trim().lowercase(); val p = pass.trim()
        viewModelScope.launch {
            try {
                Firebase.auth.signInWithEmailAndPassword(e, p)
                val user = Firebase.auth.currentUser
                val name = user?.displayName ?: "User"
                
                currentUserEmail.value = e
                currentUserName.value = name
                prefs.edit().putString("last_user_email", e).apply()
                prefs.edit().putString("last_user_name", name).apply()
                isLoginVisible.value = false
                
                loadUserDataFromCloud(e)
                Toast.makeText(app, "Welcome, $name!", Toast.LENGTH_SHORT).show()
            } catch (ex: Exception) {
                Toast.makeText(app, "Login failed: ${ex.message}", Toast.LENGTH_LONG).show()
            }
        }
        */
    }

    private fun loadUserDataFromCloud(email: String) {
        /* Firestore disabled temporarily
        viewModelScope.launch {
            try {
                // ...
            } catch (e: Exception) { e.printStackTrace() }
        }
        */
    }

    actual fun logout() { 
        currentUserEmail.value = null
        currentUserName.value = null
        currentUserJoinedDate.value = null
        prefs.edit().remove("last_user_email").apply()
        prefs.edit().remove("last_user_name").apply()
        isLoginVisible.value = false // Keep it closed
        favoriteSongs.clear()
        playlists.clear() 
    }

    actual fun resetPassword(email: String) {
        /*
        val e = email.trim().lowercase()
        if (e.isEmpty()) {
            Toast.makeText(app, "Please enter your email first", Toast.LENGTH_SHORT).show()
            return
        }
        viewModelScope.launch {
            try {
                Firebase.auth.sendPasswordResetEmail(e)
                Toast.makeText(app, "Password reset email sent!", Toast.LENGTH_LONG).show()
            } catch (ex: Exception) {
                Toast.makeText(app, "Error: ${ex.message}", Toast.LENGTH_LONG).show()
            }
        }
        */
    }

    actual fun googleLogin() {
        /*
        val serverClientId = "256647801734-fbpv3u2t6qfruhdh6phnfirlfoj18rfb.apps.googleusercontent.com"
        val credentialManager = CredentialManager.create(app)

        val googleIdOption = GetGoogleIdOption.Builder()
            .setFilterByAuthorizedAccounts(false)
            .setServerClientId(serverClientId)
            .setAutoSelectEnabled(true)
            .build()

        val request = GetCredentialRequest.Builder()
            .addCredentialOption(googleIdOption)
            .build()

        viewModelScope.launch {
            try {
                // We need an Activity context to show the picker
                val context = app.applicationContext
                // Note: In a real app, you'd pass the current Activity here.
                // For simplicity, we assume this is called from an Activity context or handled via a delegate.
                // Since this is a ViewModel, we might need a way to trigger the UI from the Activity.
                
                // For now, let's acknowledge that Android Google login requires the Activity result flow.
                // I will add a notification to the user about this.
                recognitionResult.value = "⏳ Starting Google Login on Android..."
                
                // This is a simplified version. Usually, you'd call this in the Activity.
                // Because I can't easily change the whole Activity structure now, 
                // I'll implement the Firebase side once the token is received.
            } catch (e: Exception) {
                Toast.makeText(app, "Google Login failed: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
        */
    }

    private fun loadUserFavorites() { val user = currentUserEmail.value ?: return; val favIds = prefs.getStringSet("favs_$user", emptySet()) ?: emptySet(); favoriteSongs.clear(); favoriteSongs.addAll(filteredSongs.filter { favIds.contains(it.id.toString()) }) }
    private fun saveUserFavorites() { 
        val user = currentUserEmail.value ?: return
        val favIds = favoriteSongs.map { it.id.toString() }.toSet()
        prefs.edit().putStringSet("favs_$user", favIds).apply() 
        
        // Cloud Sync - Disabled temporarily
        /*
        val favStr = favIds.joinToString(",")
        viewModelScope.launch {
            try {
                Firebase.firestore.collection("users").document(user).update("favorites" to favStr)
            } catch (e: Exception) {
                Firebase.firestore.collection("users").document(user).set(mapOf("favorites" to favStr), merge = true)
            }
        }
        */
    }
    actual fun toggleFavorite(song: Song) { if (favoriteSongs.any { it.id == song.id }) favoriteSongs.removeAll { it.id == song.id } else favoriteSongs.add(song); saveUserFavorites() }
    actual fun isSongFavorite(song: Song) = favoriteSongs.any { it.id == song.id }

    private fun loadUserPlaylists() { val user = currentUserEmail.value ?: return; val data = prefs.getStringSet("playlists_$user", emptySet()) ?: emptySet(); playlists.clear(); data.forEach { line -> val parts = line.split("::"); if (parts.size >= 2) { val name = parts[0]; val ids = parts[1].split(",").filter { it.isNotEmpty() }; val songList = filteredSongs.filter { ids.contains(it.id.toString()) }; playlists.add(Playlist(name = name, songs = songList)) } } }
    private fun saveUserPlaylists() { 
        val user = currentUserEmail.value ?: return
        val playlistSet = playlists.map { p -> "${p.name}::${p.songs.joinToString(",") { it.id.toString() }}" }.toSet()
        prefs.edit().putStringSet("playlists_$user", playlistSet).apply() 
        
        // Cloud Sync - Enabled
        val data = playlistSet.joinToString("|||")
        viewModelScope.launch {
            try {
                Firebase.firestore.collection("users").document(user).update("playlists" to data)
            } catch (e: Exception) {
                try {
                    Firebase.firestore.collection("users").document(user).set(mapOf("playlists" to data), merge = true)
                } catch (e2: Exception) {
                    e2.printStackTrace()
                }
            }
        }
    }
    actual fun createPlaylist(name: String) { val n = name.trim(); if (n.isNotEmpty() && playlists.none { it.name == n }) { playlists.add(Playlist(name = n, songs = emptyList())); saveUserPlaylists() } }
    actual fun deletePlaylist(playlist: Playlist) { playlists.removeAll { it.id == playlist.id }; saveUserPlaylists() }
    actual fun addSongToPlaylist(song: Song, playlist: Playlist) { val idx = playlists.indexOfFirst { it.id == playlist.id }; if (idx != -1 && !playlists[idx].songs.any { it.id == song.id }) { playlists[idx] = playlists[idx].copy(songs = playlists[idx].songs + song); saveUserPlaylists(); Toast.makeText(app, "Added to ${playlist.name}", Toast.LENGTH_SHORT).show() } }
    actual fun addFolderToPlaylist(folder: Folder, playlist: Playlist) = addSongsToPlaylist(folder.songs, playlist, "from folder ${folder.name}")
    actual fun addArtistToPlaylist(artist: Artist, playlist: Playlist) = addSongsToPlaylist(artist.songs, playlist, "from artist ${artist.name}")
    actual fun addAlbumToPlaylist(album: Album, playlist: Playlist) = addSongsToPlaylist(album.songs, playlist, "from album ${album.name}")
    actual fun addGenreToPlaylist(genre: Genre, playlist: Playlist) = addSongsToPlaylist(genre.songs, playlist, "from genre ${genre.name}")
    private fun addSongsToPlaylist(songsToAdd: List<Song>, playlist: Playlist, sourceName: String) { val idx = playlists.indexOfFirst { it.id == playlist.id }; if (idx != -1) { val existingIds = playlists[idx].songs.map { it.id }.toSet(); val newSongs = songsToAdd.filter { it.id !in existingIds }; if (newSongs.isNotEmpty()) { playlists[idx] = playlists[idx].copy(songs = playlists[idx].songs + newSongs); saveUserPlaylists(); Toast.makeText(app, "Added ${newSongs.size} songs $sourceName", Toast.LENGTH_SHORT).show() } else Toast.makeText(app, "All songs $sourceName already in playlist", Toast.LENGTH_SHORT).show() } }
    actual fun removeSongFromPlaylist(song: Song, playlist: Playlist) { val idx = playlists.indexOfFirst { it.id == playlist.id }; if (idx != -1) { playlists[idx] = playlists[idx].copy(songs = playlists[idx].songs.filter { it.id != song.id }); saveUserPlaylists(); if (selectedPlaylist.value?.id == playlist.id) selectedPlaylist.value = playlists[idx] } }
    actual fun removeFolderFromPlaylist(folder: Folder, playlist: Playlist) { val idx = playlists.indexOfFirst { it.id == playlist.id }; if (idx != -1) { val folderIds = folder.songs.map { it.id }.toSet(); playlists[idx] = playlists[idx].copy(songs = playlists[idx].songs.filter { it.id !in folderIds }); saveUserPlaylists(); if (selectedPlaylist.value?.id == playlist.id) selectedPlaylist.value = playlists[idx]; Toast.makeText(app, "Removed ${folder.name} songs from ${playlist.name}", Toast.LENGTH_SHORT).show() } }
    actual fun removeArtistFromPlaylist(artist: Artist, playlist: Playlist) { val idx = playlists.indexOfFirst { it.id == playlist.id }; if (idx != -1) { val artistIds = artist.songs.map { it.id }.toSet(); playlists[idx] = playlists[idx].copy(songs = playlists[idx].songs.filter { it.id !in artistIds }); saveUserPlaylists(); if (selectedPlaylist.value?.id == playlist.id) selectedPlaylist.value = playlists[idx]; Toast.makeText(app, "Removed ${artist.name} songs from ${playlist.name}", Toast.LENGTH_SHORT).show() } }
    actual fun removeAlbumFromPlaylist(album: Album, playlist: Playlist) { val albumIds = album.songs.map { it.id }.toSet(); val idx = playlists.indexOfFirst { it.id == playlist.id }; if (idx != -1) { playlists[idx] = playlists[idx].copy(songs = playlists[idx].songs.filter { it.id !in albumIds }); saveUserPlaylists(); if (selectedPlaylist.value?.id == playlist.id) selectedPlaylist.value = playlists[idx]; Toast.makeText(app, "Removed ${album.name} songs from ${playlist.name}", Toast.LENGTH_SHORT).show() } }
    actual fun removeGenreFromPlaylist(genre: Genre, playlist: Playlist) { val genreIds = genre.songs.map { it.id }.toSet(); val idx = playlists.indexOfFirst { it.id == playlist.id }; if (idx != -1) { playlists[idx] = playlists[idx].copy(songs = playlists[idx].songs.filter { it.id !in genreIds }); saveUserPlaylists(); if (selectedPlaylist.value?.id == playlist.id) selectedPlaylist.value = playlists[idx]; Toast.makeText(app, "Removed ${genre.name} songs from ${playlist.name}", Toast.LENGTH_SHORT).show() } }
    actual fun addPlaylistToPlaylist(source: Playlist, target: Playlist) = addSongsToPlaylist(source.songs, target, "from playlist ${source.name}")
    actual fun removePlaylistFromPlaylist(source: Playlist, target: Playlist) { val sourceIds = source.songs.map { it.id }.toSet(); val idx = playlists.indexOfFirst { it.id == target.id }; if (idx != -1) { playlists[idx] = playlists[idx].copy(songs = playlists[idx].songs.filter { it.id !in sourceIds }); saveUserPlaylists(); if (selectedPlaylist.value?.id == target.id) selectedPlaylist.value = playlists[idx]; Toast.makeText(app, "Removed ${source.name} songs from ${target.name}", Toast.LENGTH_SHORT).show() } }

    actual fun setSortOrder(order: String) { currentSortOrder.value = order; prefs.edit().putString("sort_order", order).apply(); val sorted = when(order) { "Name A-Z" -> filteredSongs.sortedBy { it.title }; "By Artist" -> filteredSongs.sortedBy { it.artist }; "Recently Added" -> filteredSongs.sortedByDescending { it.dateAdded }; else -> filteredSongs.sortedBy { it.title } }; filteredSongs.clear(); filteredSongs.addAll(sorted) }
    private fun applySort(songs: List<Song>) { val sorted = when(currentSortOrder.value) { "Name A-Z" -> songs.sortedBy { it.title }; "By Artist" -> songs.sortedBy { it.artist }; "Recently Added" -> songs.sortedByDescending { it.dateAdded }; else -> songs.sortedBy { it.title } }; filteredSongs.clear(); filteredSongs.addAll(sorted) }

    actual fun setArtistSortOrder(order: String) { artistSortOrder.value = order; prefs.edit().putString("artist_sort_order", order).apply(); applyArtistSort() }
    private fun applyArtistSort() { val sorted = when(artistSortOrder.value) { "Most Songs" -> artists.sortedByDescending { it.songs.size }; else -> artists.sortedBy { it.name.lowercase() } }; artists.clear(); artists.addAll(sorted) }

    actual fun setAlbumSortOrder(order: String) { albumSortOrder.value = order; prefs.edit().putString("album_sort_order", order).apply(); applyAlbumSort() }
    private fun applyAlbumSort() { val sorted = when(albumSortOrder.value) { "Artist" -> albums.sortedBy { it.artist.lowercase() }; else -> albums.sortedBy { it.name.lowercase() } }; albums.clear(); albums.addAll(sorted) }

    actual fun findDuplicates() { 
        val groups = filteredSongs.groupBy { "${it.title.lowercase().trim()}|${it.artist.lowercase().trim()}|${it.duration / 2000}" }
            .values.filter { it.size > 1 }
        duplicateGroups.clear()
        duplicateGroups.addAll(groups)
        // isDuplicateDialogVisible.value = true // Stopped auto-pop as requested indirectly
    }

    actual fun scanForMusic() {
        viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    val songs = mutableListOf<Song>(); val resolver = app.contentResolver; val audioUri = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI; val audioProj = mutableListOf(MediaStore.Audio.Media._ID, MediaStore.Audio.Media.TITLE, MediaStore.Audio.Media.ARTIST, MediaStore.Audio.Media.ALBUM, MediaStore.Audio.Media.DURATION, MediaStore.Audio.Media.DATA, MediaStore.Audio.Media.DATE_ADDED)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) audioProj.add(MediaStore.Audio.Media.GENRE)
                    
                    resolver.query(audioUri, audioProj.toTypedArray(), "${MediaStore.Audio.Media.DURATION} >= 1000", null, "${MediaStore.Audio.Media.TITLE} ASC")?.use { cursor ->
                        val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID); val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE); val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST); val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM); val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION); val dataCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA); val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED); val genreCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) cursor.getColumnIndex(MediaStore.Audio.Media.GENRE) else -1
                        while (cursor.moveToNext()) {
                            val id = cursor.getLong(idCol)
                            val title = cursor.getString(titleCol) ?: "Unknown"
                            val artist = cursor.getString(artistCol) ?: "Unknown"
                            // УНИВЕРСАЛНО ID
                            val universalId = (title.lowercase().trim() + artist.lowercase().trim()).hashCode().toLong()

                            var genre = if (genreCol != -1) cursor.getString(genreCol) ?: "Folders" else "Folders"
                            if (genre.isBlank() || genre.lowercase() == "unknown") genre = "Folders"
                            
                            songs.add(Song(
                                id = universalId, 
                                title = title, 
                                artist = artist, 
                                album = cursor.getString(albumCol) ?: "Unknown", 
                                genre = genre, 
                                duration = cursor.getLong(durationCol), 
                                path = cursor.getString(dataCol).orEmpty(), 
                                uri = ContentUris.withAppendedId(audioUri, id).toString(), 
                                isVideo = false, 
                                dateAdded = cursor.getLong(dateCol)
                            ))
                        }
                    }
                    val videoUri = MediaStore.Video.Media.EXTERNAL_CONTENT_URI; val videoProj = arrayOf(MediaStore.Video.Media._ID, MediaStore.Video.Media.TITLE, MediaStore.Video.Media.ARTIST, MediaStore.Video.Media.ALBUM, MediaStore.Video.Media.DURATION, MediaStore.Video.Media.DATA, MediaStore.Video.Media.DATE_ADDED)
                    resolver.query(videoUri, videoProj, null, null, "${MediaStore.Video.Media.TITLE} ASC")?.use { cursor ->
                        while (cursor.moveToNext()) {
                            val id = cursor.getLong(0)
                            val title = cursor.getString(1) ?: "Video"
                            val artist = cursor.getString(2) ?: "Unknown"
                            val universalId = (title.lowercase().trim() + artist.lowercase().trim()).hashCode().toLong()

                            songs.add(Song(
                                id = universalId, 
                                title = title, 
                                artist = artist, 
                                album = "Videos", 
                                genre = "Video", 
                                duration = cursor.getLong(4), 
                                path = cursor.getString(5).orEmpty(), 
                                uri = ContentUris.withAppendedId(videoUri, id).toString(), 
                                isVideo = true, 
                                dateAdded = cursor.getLong(6)
                            ))
                        }
                    }
                    prefs.getStringSet("manual_songs", emptySet())?.forEach { uriStr ->
                        if (songs.none { it.uri == uriStr }) {
                            try {
                                val uri = Uri.parse(uriStr)
                                val retriever = MediaMetadataRetriever()
                                retriever.setDataSource(app, uri)
                                val t = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE) ?: uri.lastPathSegment ?: "Manual File"
                                val a = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST) ?: "Unknown Artist"
                                val universalId = (t.lowercase().trim() + a.lowercase().trim()).hashCode().toLong()
                                
                                val g = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_GENRE) ?: "Unknown"
                                val d = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLong() ?: 0L
                                val isV = app.contentResolver.getType(uri)?.startsWith("video") == true
                                retriever.release()
                                
                                songs.add(Song(
                                    id = universalId, 
                                    title = t, 
                                    artist = a, 
                                    album = if (isV) "Videos" else "Manual", 
                                    genre = g, 
                                    duration = d, 
                                    path = "", 
                                    uri = uriStr, 
                                    isVideo = isV, 
                                    dateAdded = System.currentTimeMillis()
                                ))
                            } catch (e: Exception) {}
                        }
                    }
                    val overrides = prefs.getStringSet("meta_overrides", emptySet()) ?: emptySet(); val deletedIds = prefs.getStringSet("deleted_songs", emptySet()) ?: emptySet(); val overrideMap = overrides.associate { val parts = it.split("::"); parts[0] to Triple(parts.getOrNull(1), parts.getOrNull(2), parts.getOrNull(3)) }
                    var finalSongs = songs.filter { !deletedIds.contains(it.id.toString()) }.map { song -> overrideMap[song.id.toString()]?.let { (t, a, art) -> song.copy(title = t ?: song.title, artist = a ?: song.artist, customArt = if (art.isNullOrEmpty()) null else art) } ?: song }
                    
                    // Smart Filter Detection (Merged Metadata & Short Tracks)
                    val reviewed = prefs.getStringSet("reviewed_songs", emptySet()) ?: emptySet()
                    val suspicious = finalSongs.filter { song ->
                        val isShort = song.duration < 30000 // Under 30s
                        val hasNoMeta = song.title.lowercase() == "unknown" || 
                                       song.title.contains("audiotrack", true) || 
                                       song.artist.lowercase() == "unknown" ||
                                       song.title.isBlank()
                        
                        (isShort || hasNoMeta) && !reviewed.contains(song.id.toString())
                    }
                    
                    viewModelScope.launch(Dispatchers.Main) {
                        suspiciousTracks.clear()
                        suspiciousTracks.addAll(suspicious)
                    }

                    // If the filter is active, hide suspicious tracks until they are reviewed
                    if (filterShortTracks.value || filterNoMetadata.value) {
                        finalSongs = finalSongs.filter { song ->
                            val isShort = song.duration < 30000
                            val hasNoMeta = song.title.lowercase() == "unknown" || 
                                           song.title.contains("audiotrack", true) || 
                                           song.artist.lowercase() == "unknown" ||
                                           song.title.isBlank()
                            
                            !(isShort || hasNoMeta) || reviewed.contains(song.id.toString())
                        }
                    }
                    finalSongs
                } 
                allSongsMasterList.clear()
                allSongsMasterList.addAll(result)
                updateMusicCollections(result)
                saveSongsToCache(result)
                findDuplicates()
                viewModelScope.launch(Dispatchers.Main) { Toast.makeText(app, if (result.isEmpty()) "No music found on device" else "Found ${result.size} songs", Toast.LENGTH_SHORT).show() }
            } catch (e: Exception) {
                e.printStackTrace()
                viewModelScope.launch(Dispatchers.Main) {
                    Toast.makeText(app, "Scan error: Permission denied", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    actual fun addSongManually(uri: Any, context: Any) {
        val u = uri as Uri
        viewModelScope.launch { val uriStr = u.toString(); val manualSongs = prefs.getStringSet("manual_songs", emptySet())?.toMutableSet() ?: mutableSetOf(); if (manualSongs.add(uriStr)) prefs.edit().putStringSet("manual_songs", manualSongs).apply(); scanForMusic() }
    }

    actual fun navigateToPlayingSource() {
        val folder = playingFolderName.value
        val source = playingSource.value
        val currentId = currentSong.value?.id
        
        if (folder != null) {
            selectedTab.value = 1
            val f = folders.find { it.originalPath == folder || it.name == folder }
            if (f != null) {
                selectedFolder.value = f
                currentFolderView.value = "DETAIL"
            }
        } else if (source != null) {
            selectedTab.value = 0
            when {
                source == Res.all_songs || source == "All Songs" -> currentLibraryView.value = "ALL SONGS"
                source == Res.favorites || source == "Favorites" -> currentLibraryView.value = "FAVORITES"
                source == "Online Results" -> currentLibraryView.value = "ONLINE SEARCH"
                else -> {
                    val artist = artists.find { it.name == source }
                    if (artist != null) {
                        selectedArtist.value = artist
                        currentLibraryView.value = "ARTIST SONGS"
                    } else {
                        val album = albums.find { it.name == source }
                        if (album != null) {
                            selectedAlbum.value = album
                            currentLibraryView.value = "ALBUM SONGS"
                        } else {
                            val playlist = playlists.find { it.name == source }
                            if (playlist != null) {
                                selectedPlaylist.value = playlist
                                currentLibraryView.value = "PLAYLIST SONGS"
                            } else {
                                val smart = smartPlaylists.find { it.name == source }
                                if (smart != null) {
                                    selectedSmartPlaylist.value = smart
                                    currentLibraryView.value = "SMART PLAYLIST SONGS"
                                } else {
                                    val genre = genres.find { it.name == source }
                                    if (genre != null) {
                                        selectedGenreObject.value = genre
                                        currentLibraryView.value = "GENRE SONGS"
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        
        // Trigger scroll
        scrollToSongId.value = currentId
        isNowPlayingFull.value = false
    }

    private var lastVolumeWarningTime = 0L

    actual fun setVolume(vol: Float) {
        val oldVol = volume.value
        volume.value = vol
        musicService?.setVolume(vol)
        
        // ПРОМЕНЯМЕ И СИСТЕМНИЯ ЗВУК НА ТЕЛЕФОНА
        setPhoneVolume(vol)

        prefs.edit().putFloat("player_volume", vol).apply()

        // Проверка за висок звук (над 80%)
        if (vol > 0.8f && oldVol <= 0.8f) {
            val now = System.currentTimeMillis()
            if (now - lastVolumeWarningTime > 30000) { // Предупреждение веднъж на 30 сек
                recognitionResult.value = "⚠️ High Volume: Careful with your hearing!"
                viewModelScope.launch {
                    kotlinx.coroutines.delay(4000)
                    if (recognitionResult.value?.contains("High Volume") == true) {
                        recognitionResult.value = null
                    }
                }
                lastVolumeWarningTime = now
            }
        }
    }

    actual fun pickFolderAndScan() {
        scanForMusic()
    }

    actual fun updateSongMetadata(song: Song, newTitle: String, newArtist: String, newArt: String?) {
        val overrides = prefs.getStringSet("meta_overrides", emptySet())?.toMutableSet() ?: mutableSetOf()
        overrides.removeIf { it.startsWith("${song.id}::") }; val artStr = newArt ?: song.customArt ?: ""; overrides.add("${song.id}::$newTitle::$newArtist::$artStr"); prefs.edit().putStringSet("meta_overrides", overrides).apply(); scanForMusic()
    }

    actual fun deleteSong(song: Song, shouldScan: Boolean) {
        viewModelScope.launch(Dispatchers.IO) { try { val uri = Uri.parse(song.uri); if (uri.scheme == "content") app.contentResolver.delete(uri, null, null) else if (song.path.isNotEmpty()) { val file = File(song.path); if (file.exists()) file.delete() } } catch (e: Exception) { e.printStackTrace() } }
        val deleted = prefs.getStringSet("deleted_songs", emptySet())?.toMutableSet() ?: mutableSetOf(); deleted.add(song.id.toString()); prefs.edit().putStringSet("deleted_songs", deleted).apply()
        val manual = prefs.getStringSet("manual_songs", emptySet())?.toMutableSet() ?: mutableSetOf(); if (manual.remove(song.uri)) prefs.edit().putStringSet("manual_songs", manual).apply()
        if (currentSong.value?.id == song.id) { nextSong(); if (currentSong.value?.id == song.id) { stopPlayback(); currentSong.value = null } }
        filteredSongs.removeIf { it.id == song.id }; favoriteSongs.removeIf { it.id == song.id }; currentQueue.removeIf { it.id == song.id }; if (shouldScan) scanForMusic()
    }

    private fun loadPlayCounts() {
        val json = prefs.getString("play_counts", null)
        if (json != null) {
            try {
                val obj = JSONObject(json)
                obj.keys().forEach { idStr -> playCounts[idStr.toLong()] = obj.getInt(idStr) }
            } catch (e: Exception) { e.printStackTrace() }
        }
        
        val skipJson = prefs.getString("skip_counts", null)
        if (skipJson != null) {
            try {
                val obj = JSONObject(skipJson)
                obj.keys().forEach { idStr -> skipCounts[idStr.toLong()] = obj.getInt(idStr) }
            } catch (e: Exception) { e.printStackTrace() }
        }
    }

    private fun savePlayCounts() {
        try {
            val obj = JSONObject()
            playCounts.forEach { (id, count) -> obj.put(id.toString(), count) }
            val playCountsJson = obj.toString()
            prefs.edit().putString("play_counts", playCountsJson).apply()
            
            val skipObj = JSONObject()
            skipCounts.forEach { (id, count) -> skipObj.put(id.toString(), count) }
            val skipCountsJson = skipObj.toString()
            prefs.edit().putString("skip_counts", skipCountsJson).apply()

            // Sync with Cloud
            val user = currentUserEmail.value
            if (user != null) {
                viewModelScope.launch {
                    try {
                        Firebase.firestore.collection("users").document(user).set(
                            mapOf(
                                "playCounts" to playCountsJson,
                                "skipCounts" to skipCountsJson
                            ),
                            merge = true
                        )
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
            }
        } catch (e: Exception) { e.printStackTrace() }
    }

    actual fun playSong(song: Song, source: List<Song>, sourceName: String?, folderName: String?) {
        // Only update the source/original queue if it's actually a different list
        // or if we are forced to (e.g. source changed).
        val isNewSource = source.isNotEmpty() && source != originalQueue
        
        playingSource.value = sourceName; prefs.edit().putString("last_source", sourceName).apply(); playingFolderName.value = folderName; prefs.edit().putString("last_folder", folderName).apply()
        prefs.edit().putLong("last_song_id", song.id).apply(); prefs.edit().putFloat("last_pos", 0f).apply()
        
        // Add to history
        playbackHistory.removeAll { it.id == song.id }
        playbackHistory.add(0, song)
        if (playbackHistory.size > 50) playbackHistory.removeAt(playbackHistory.size - 1)

        // Increment play count
        val currentCount = playCounts[song.id] ?: 0
        playCounts[song.id] = currentCount + 1
        savePlayCounts()

        if (isNewSource) {
            originalQueue = source
            if (isShuffle.value) {
                // Smart Shuffle: Put the clicked song first, then shuffle the rest
                val others = source.filter { it.id != song.id }.shuffled()
                currentQueue.clear()
                currentQueue.add(song)
                currentQueue.addAll(others)
            } else {
                currentQueue.clear()
                currentQueue.addAll(source)
            }
        } else if (isShuffle.value && !currentQueue.any { it.id == song.id }) {
             // If for some reason the song isn't in the queue, refresh it
             updateQueue()
        }
        
        currentSong.value = song; playerPosition.value = 0f; playerDuration.value = song.duration.toFloat(); fetchLyrics(song)
        
        // Sync with Cloud
        syncPlaybackState(song, 0f)

        if (song.isVideo) { musicService?.pauseMusic(); isPlaying.value = true } else if (song.isOnline) { viewModelScope.launch { YouTubeExtractor.init(app); val streamUrl = YouTubeExtractor.extractStreamUrl(song.uri); if (streamUrl != null) { val playableSong = song.copy(uri = streamUrl); musicService?.playMusic(playableSong); startProgressUpdates() } else Toast.makeText(app, "Failed to extract stream", Toast.LENGTH_SHORT).show() } } else { musicService?.playMusic(song); startProgressUpdates() }
    }

    private fun setupAudioEffects(sessionId: Int) {
        try { 
            equalizer?.release()
            bassBoost?.release()
            visualizer?.release()
            
            equalizer = Equalizer(0, sessionId).apply { enabled = isEqualizerEnabled.value; applyCurrentPreset() }
            bassBoost = BassBoost(0, sessionId).apply { enabled = isEqualizerEnabled.value; setStrength(bassBoostLevel.value.toShort()) }
            
            visualizer = Visualizer(sessionId).apply {
                captureSize = Visualizer.getCaptureSizeRange()[1]
                setDataCaptureListener(object : Visualizer.OnDataCaptureListener {
                    override fun onWaveFormDataCapture(v: Visualizer?, waveform: ByteArray?, samplingRate: Int) {
                        if (waveform != null && isPlaying.value) {
                            for (i in 0 until visualizerData.size) {
                                val index = (i * waveform.size / visualizerData.size).coerceIn(0, waveform.size - 1)
                                val magnitude = kotlin.math.abs(waveform[index].toInt() - 128).toFloat() / 128f
                                visualizerData[i] = 0.1f + magnitude * 0.9f
                            }
                        }
                    }
                    override fun onFftDataCapture(v: Visualizer?, fft: ByteArray?, samplingRate: Int) {}
                }, Visualizer.getMaxCaptureRate() / 2, true, false)
                enabled = true
            }
        } catch (e: Exception) { e.printStackTrace() }
    }

    actual fun toggleEqualizer(enabled: Boolean) { isEqualizerEnabled.value = enabled; equalizer?.enabled = enabled; bassBoost?.enabled = enabled; prefs.edit().putBoolean("eq_enabled", enabled).apply() }
    actual fun setBassBoost(level: Int) { bassBoostLevel.value = level; bassBoost?.setStrength(level.toShort()); prefs.edit().putInt("bass_boost", level).apply() }
    actual fun setEqPreset(preset: String) { selectedPreset.value = preset; applyCurrentPreset(); prefs.edit().putString("eq_preset", preset).apply() }

    private fun applyCurrentPreset() { val eq = equalizer ?: return; try { val numPresets = eq.numberOfPresets; for (i in 0 until numPresets) { if (eq.getPresetName(i.toShort()) == selectedPreset.value) { eq.usePreset(i.toShort()); return } } } catch (e: Exception) {} }

    actual fun getEqPresets(): List<String> {
        if (eqPresets.isEmpty()) {
            val eq = equalizer ?: try { Equalizer(0, 0) } catch(e:Exception) { null }
            val list = mutableListOf<String>()
            eq?.let { for (i in 0 until it.numberOfPresets) { list.add(it.getPresetName(i.toShort())) } }
            if (list.isEmpty()) list.addAll(listOf("Normal", "Rock", "Pop", "Jazz", "Classical"))
            eqPresets.clear()
            eqPresets.addAll(list)
        }
        return eqPresets
    }

    actual fun togglePlayPause() { 
        if (currentSong.value?.isVideo == true) { 
            isPlaying.value = !isPlaying.value
            return 
        }
        
        val service = musicService ?: return
        if (currentSong.value != null && !service.isPlaying() && service.getCurrentPosition() == 0) {
            // Case where song is loaded in UI but not in ExoPlayer (e.g. after restart)
            playSong(currentSong.value!!, originalQueue, playingSource.value, playingFolderName.value)
        } else {
            service.togglePlayPause()
        }
    }
    actual fun seekTo(pos: Float) { if (currentSong.value?.isVideo == false) musicService?.seekTo(pos.toInt()); playerPosition.value = pos }
    fun stopPlayback() { 
        musicService?.pauseMusic()
        isPlaying.value = false
        playerPosition.value = 0f 
        // Clear visualizer
        for (i in visualizerData.indices) {
            visualizerData[i] = 0.1f
        }
    }
    actual fun nextSong() { 
        val cur = currentSong.value ?: return
        android.util.Log.d("MusicViewModel", "nextSong() called for: ${cur.title}")
        val wasSkip = playerPosition.value < 10000 && playerDuration.value > 30000

        if (wasSkip) {
            val sCount = (skipCounts[cur.id] ?: 0) + 1
            skipCounts[cur.id] = sCount
            savePlayCounts()
            
            if (sCount >= 3) { // Threshold for skip detection
                songToReviewForDeletion.value = cur
                isSkipDetectionDialogVisible.value = true
            }
        }

        if (repeatMode.value == "ONE") { 
            playSong(cur, emptyList(), playingSource.value, playingFolderName.value)
            return 
        }
        
        val idx = currentQueue.indexOfFirst { it.id == cur.id }
        android.util.Log.d("MusicViewModel", "Current song index: $idx in queue of size ${currentQueue.size}")
        if (idx != -1) {
            if (wasSkip && currentQueue.size > 10) {
                // Smart Re-queue: Move the skipped song 5-8 positions ahead instead of losing it
                val targetPos = (idx + 5 + (0..3).random()).coerceAtMost(currentQueue.size - 1)
                val movedSong = currentQueue.removeAt(idx)
                currentQueue.add(targetPos, movedSong)
                
                // After removal, the 'next' song is now at the old index 'idx'
                if (idx < currentQueue.size) {
                    playSong(currentQueue[idx], emptyList(), playingSource.value, playingFolderName.value)
                } else {
                    handleQueueEnd()
                }
            } else {
                // Normal progression
                val nextIdx = idx + 1
                if (nextIdx < currentQueue.size) {
                    playSong(currentQueue[nextIdx], emptyList(), playingSource.value, playingFolderName.value)
                } else {
                    handleQueueEnd()
                }
            }
        }
    }

    private fun handleQueueEnd() {
        if (repeatMode.value == "ALL") {
            if (isShuffle.value) updateQueue()
            if (currentQueue.isNotEmpty()) {
                playSong(currentQueue[0], emptyList(), playingSource.value, playingFolderName.value)
            }
        } else {
            stopPlayback()
        }
    }
    actual fun toggleRepeatMode() { 
        repeatMode.value = when (repeatMode.value) { 
            "OFF" -> "ONE"
            else -> "OFF" 
        }
        prefs.edit().putString("repeat_mode", repeatMode.value).apply()
    }
    actual fun previousSong() { 
        val cur = currentSong.value ?: return
        
        // Sequential movement in currentQueue, whether it's shuffled or not
        val idx = currentQueue.indexOfFirst { it.id == cur.id }
        if (currentQueue.isNotEmpty()) { 
            val prevIdx = if (idx > 0) idx - 1 else if (repeatMode.value == "ALL") currentQueue.size - 1 else 0
            playSong(currentQueue[prevIdx], emptyList(), playingSource.value, playingFolderName.value)
        } 
    }
    actual fun toggleShuffle() = setShuffle(!isShuffle.value)
    actual fun setShuffle(enabled: Boolean) { isShuffle.value = enabled; prefs.edit().putBoolean("is_shuffle", enabled).apply(); updateQueue() }

    actual fun renameFolder(folder: Folder, newName: String) { val original = folder.originalPath.ifEmpty { folder.name }; val overrides = prefs.getStringSet("folder_name_overrides", emptySet())?.toMutableSet() ?: mutableSetOf(); overrides.removeIf { it.startsWith("$original::") }; overrides.add("$original::$newName"); prefs.edit().putStringSet("folder_name_overrides", overrides).apply(); scanForMusic() }
    
    actual fun setFolderIcon(folder: Folder, iconName: String) {
        val original = folder.originalPath.ifEmpty { folder.name }
        prefs.edit().putString("folder_icon_$original", iconName).apply()
        scanForMusic()
    }
    
    actual fun setPlaylistIcon(playlist: Playlist, iconName: String) {
        prefs.edit().putString("playlist_icon_${playlist.id}", iconName).apply()
        // Force refresh
        val idx = playlists.indexOfFirst { it.id == playlist.id }
        if (idx != -1) {
            val current = playlists[idx]
            playlists[idx] = current.copy() 
        }
    }

    actual fun getPlaylistIcon(playlist: Playlist): ImageVector {
        val iconName = prefs.getString("playlist_icon_${playlist.id}", null) ?: getAutoIconName(playlist.name)
        return getVectorFromIconName(iconName ?: "playlist")
    }

    private fun getAutoIconName(name: String): String? {
        val n = name.lowercase()
        return when {
            n.contains("gym") || n.contains("workout") || n.contains("fitness") -> "gym"
            n.contains("car") || n.contains("drive") || n.contains("road") -> "car"
            n.contains("party") || n.contains("dance") || n.contains("club") -> "party"
            n.contains("chill") || n.contains("relax") || n.contains("spa") -> "chill"
            n.contains("rock") || n.contains("metal") || n.contains("guitar") -> "rock"
            n.contains("bass") || n.contains("loud") || n.contains("sub") -> "bass"
            n.contains("work") || n.contains("office") -> "work"
            n.contains("school") || n.contains("study") || n.contains("learn") -> "school"
            n.contains("night") || n.contains("sleep") || n.contains("bed") -> "night"
            n.contains("travel") || n.contains("flight") || n.contains("trip") -> "travel"
            n.contains("heart") || n.contains("love") || n.contains("fav") -> "heart"
            n.contains("game") || n.contains("play") || n.contains("gaming") -> "game"
            n.contains("coffee") || n.contains("morning") || n.contains("cafe") -> "coffee"
            n.contains("star") || n.contains("best") || n.contains("hit") -> "star"
            n.contains("fire") || n.contains("hot") -> "fire"
            n.contains("worship") || n.contains("pray") || n.contains("god") -> "worship"
            n.contains("church") || n.contains("religion") -> "church"
            n.contains("meditate") -> "meditate"
            n.contains("cloud") || n.contains("rain") || n.contains("weather") -> "cloud"
            else -> null
        }
    }

    private fun getVectorFromIconName(iconName: String): ImageVector {
        return when(iconName) {
            "bass" -> Icons.Default.Speaker
            "rock" -> Icons.Default.MusicNote
            "party" -> Icons.Default.Celebration
            "chill" -> Icons.Default.Spa
            "gym" -> Icons.Default.FitnessCenter
            "car" -> Icons.Default.DirectionsCar
            "work" -> Icons.Default.Work
            "school" -> Icons.Default.School
            "night" -> Icons.Default.Nightlife
            "travel" -> Icons.Default.Flight
            "heart" -> Icons.Default.Favorite
            "head" -> Icons.Default.Headphones
            "star" -> Icons.Default.Star
            "cloud" -> Icons.Default.Cloud
            "fire" -> Icons.Default.Whatshot
            "game" -> Icons.Default.Gamepad
            "coffee" -> Icons.Default.Coffee
            "worship" -> Icons.Default.SelfImprovement
            "church" -> Icons.Default.Church
            "meditate" -> Icons.Default.Spa
            "playlist" -> Icons.AutoMirrored.Filled.PlaylistPlay
            else -> Icons.Default.Folder
        }
    }

    actual fun getFolderIcon(folder: Folder): ImageVector {
        val original = folder.originalPath.ifEmpty { folder.name }
        val iconName = prefs.getString("folder_icon_$original", null) ?: getAutoIconName(folder.name)
        return getVectorFromIconName(iconName ?: "folder")
    }

    private fun updateQueue() { 
        val cur = currentSong.value
        if (isShuffle.value) {
            if (cur != null) {
                // Keep current song at index 0 and shuffle the rest
                val others = originalQueue.filter { it.id != cur.id }.shuffled()
                currentQueue.clear()
                currentQueue.add(cur)
                currentQueue.addAll(others)
            } else {
                currentQueue.clear()
                currentQueue.addAll(originalQueue.shuffled())
            }
        } else {
            currentQueue.clear()
            currentQueue.addAll(originalQueue)
        }
    }
    actual fun deleteFolder(folder: Folder) { folder.songs.forEach { deleteSong(it, shouldScan = false) }; scanForMusic() }
    actual fun createNewFolder(name: String) { val n = name.trim(); if (n.isNotEmpty() && folders.none { it.name == n }) folders.add(Folder(n, emptyList(), n)) }
    actual fun startSleepTimer() { 
        sleepTimerJob?.cancel()
        if (sleepTimerValue.value <= 0) { 
            isSleepTimerActive.value = false
            sleepTimerRemaining.value = ""
            musicService?.setVolume(1f) // Reset volume if cancelled
            return 
        }
        isSleepTimerActive.value = true
        sleepTimerJob = viewModelScope.launch { 
            var rem = (sleepTimerValue.value * 60 * 1000).toLong()
            val initialRem = rem
            while (rem > 0) { 
                sleepTimerRemaining.value = String.format("%02d:%02d", rem / 60000, (rem % 60000) / 1000)
                
                // Ramp down volume in last 2 minutes
                if (rem <= 120000) {
                    val vol = rem.toFloat() / 120000f
                    musicService?.setVolume(vol.coerceIn(0f, 1f))
                }
                
                delay(1000)
                rem -= 1000
                if (!isSleepTimerActive.value) {
                    musicService?.setVolume(1f) // Reset volume if user cancels
                    return@launch 
                }
            } 
            stopPlayback()
            isSleepTimerActive.value = false
            android.os.Process.killProcess(android.os.Process.myPid()) 
        } 
    }
    actual fun cancelSleepTimer() { isSleepTimerActive.value = false; sleepTimerJob?.cancel(); sleepTimerRemaining.value = "" }
    private fun startProgressUpdates() { 
        progressJob?.cancel()
        progressJob = viewModelScope.launch { 
            while (isActive) { 
                musicService?.let { 
                    if (it.isPlaying()) { 
                        val pos = it.getCurrentPosition().toFloat()
                        playerPosition.value = pos
                        
                        val now = System.currentTimeMillis()
                        if (now % 5000 < 600) {
                            prefs.edit().putFloat("last_pos", pos).apply()
                            
                            // Sync with cloud every ~10 seconds
                            if (now % 10000 < 600) {
                                currentSong.value?.let { song -> syncPlaybackState(song, pos) }
                            }
                        }
                    } 
                }
                delay(500) 
            } 
        } 
    }

    private fun syncPlaybackState(song: Song, position: Float) {
        /*
        val user = currentUserEmail.value ?: return
        viewModelScope.launch {
            try {
                val data = mapOf(
                    "lastSongId" to song.id,
                    "lastSongTitle" to song.title,
                    "lastSongArtist" to song.artist,
                    "lastPosition" to position,
                    "timestamp" to System.currentTimeMillis(),
                    "device" to "Android"
                )
                Firebase.firestore.collection("users").document(user)
                    .set(mapOf("playbackState" to data), merge = true)
            } catch (e: Exception) { e.printStackTrace() }
        }
        */
    }
    actual fun setLanguage(lang: String) { currentLanguage.value = lang; prefs.edit().putString("lang", lang).apply(); val code = when(lang) { "Български" -> "bg"; "Русский" -> "ru"; "Deutsch" -> "de"; "日本語" -> "ja"; else -> "en" }; AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(code)) }
    actual fun setDarkMode(enabled: Boolean) { darkMode.value = enabled; prefs.edit().putBoolean("dark_mode", enabled).apply() }
    actual fun getTopArtistsForGenre(genreName: String): String { val genreSongs = genres.find { it.name == genreName }?.songs ?: filteredSongs.filter { it.genre == genreName }; return genreSongs.groupBy { it.artist }.mapValues { it.value.size }.toList().sortedByDescending { it.second }.take(3).joinToString(", ") { it.first } }
    actual fun getGenreIcon(genre: String): ImageVector = when (genre.lowercase()) { "all songs" -> Icons.Default.MusicNote; "rock" -> Icons.Default.MusicNote; "jazz" -> Icons.Default.MusicNote; "rap", "hip hop", "hip-hop" -> Icons.Default.Mic; "pop" -> Icons.Default.AutoAwesome; "electronic", "dance", "techno" -> Icons.Default.FlashOn; "classical" -> Icons.Default.Album; "phonk" -> Icons.Default.FlashOn; "lo-fi", "lofi" -> Icons.Default.MusicNote; "folders", "unknown", "music", "other" -> Icons.Default.Folder; else -> Icons.Default.Style }
    actual fun identifyMusic(context: Any) { val ctx = context as Context; try { val intent = Intent("com.google.android.googlequicksearchbox.MUSIC_SEARCH"); intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); ctx.startActivity(intent) } catch (e: Exception) { try { val intent = Intent(Intent.ACTION_VIEW, Uri.parse("shazam://identify")); intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); ctx.startActivity(intent) } catch (e2: Exception) { val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=what+is+this+song")); intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); ctx.startActivity(intent) } } }
    actual fun saveManualLyrics(song: Song, lyrics: String) { val key = getLyricsKey(song); prefs.edit().putString(key, lyrics).apply(); currentLyrics.value = lyrics; parseLrc(lyrics) }
    private fun parseLrc(lrc: String) { syncedLyrics.clear(); val lines = lrc.split("\n"); val pattern = java.util.regex.Pattern.compile("\\[(\\d{1,2}):(\\d{2})[.:](\\d{2,3})](.*)"); var hasTimestamps = false; lines.forEach { line -> val matcher = pattern.matcher(line.trim()); if (matcher.find()) { hasTimestamps = true; val min = matcher.group(1)?.toLong() ?: 0L; val sec = matcher.group(2)?.toLong() ?: 0L; val msStr = matcher.group(3) ?: "0"; val text = matcher.group(4)?.trim() ?: ""; val ms = msStr.toLong(); val finalMs = if (msStr.length == 2) ms * 10 else ms; val timestamp = (min * 60 * 1000) + (sec * 1000) + finalMs; syncedLyrics.add(timestamp to text) } }; if (!hasTimestamps && lrc.isNotBlank()) { val plainLines = lines.map { it.trim() }.filter { it.isNotBlank() }; if (plainLines.isNotEmpty()) { val totalDuration = currentSong.value?.duration ?: 0L; if (totalDuration > 0) { val startPadding = (totalDuration * 0.05).toLong(); val usableDuration = (totalDuration * 0.90).toLong(); val interval = if (plainLines.size > 1) usableDuration / (plainLines.size - 1) else 0; plainLines.forEachIndexed { index, text -> syncedLyrics.add((startPadding + (index * interval)) to text) } } } }; syncedLyrics.sortBy { it.first } }
    actual fun fetchLyrics(song: Song) { viewModelScope.launch { isLyricsLoading.value = true; currentLyrics.value = null; syncedLyrics.clear(); val idKey = getLyricsKey(song); val metaKey = getLyricsFallbackKey(song); val manual = prefs.getString(idKey, null) ?: prefs.getString(metaKey, null) ?: prefs.getString("manual_lyrics_${song.id}", null); if (manual != null) { currentLyrics.value = manual; parseLrc(manual); isLyricsLoading.value = false; return@launch }; val result = withContext(Dispatchers.IO) { try { val url = "https://api.lyrics.ovh/v1/${Uri.encode(song.artist)}/${Uri.encode(song.title)}"; URL(url).readText().let { JSONObject(it).getString("lyrics") } } catch (e: Exception) { null } }; if (currentSong.value?.id == song.id) { currentLyrics.value = result ?: "Lyrics not found for this song."; if (result != null) parseLrc(result) }; isLyricsLoading.value = false } }
    actual fun searchOnline(query: String) { if (query.isBlank()) return; viewModelScope.launch { isOnlineSearching.value = true; onlineSongs.clear(); try { YouTubeExtractor.init(app); val songs = YouTubeExtractor.search(query); if (songs.isEmpty()) Toast.makeText(app, "No results found", Toast.LENGTH_SHORT).show() else onlineSongs.addAll(songs) } catch (e: Exception) { e.printStackTrace(); Toast.makeText(app, "Error: ${e.localizedMessage}", Toast.LENGTH_LONG).show() } finally { isOnlineSearching.value = false } } }
    actual fun saveFilterShortTracks(enabled: Boolean) { filterShortTracks.value = enabled; prefs.edit().putBoolean("filter_short_tracks", enabled).apply() }
    actual fun saveFilterNoMetadata(enabled: Boolean) { filterNoMetadata.value = enabled; prefs.edit().putBoolean("filter_no_metadata", enabled).apply() }
    actual fun saveIgnoreAudioFocusLoss(enabled: Boolean) { ignoreAudioFocusLoss.value = enabled; prefs.edit().putBoolean("ignore_audio_focus_loss", enabled).apply() }
    actual fun saveRandomPreviousOnShuffle(enabled: Boolean) { randomPreviousOnShuffle.value = enabled; prefs.edit().putBoolean("random_previous_on_shuffle", enabled).apply() }
    private fun setPhoneVolume(percent: Float) {
        try {
            val audioManager = app.getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager
            val maxVolume = audioManager.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC)
            val targetVolume = (maxVolume * percent).toInt()
            audioManager.setStreamVolume(android.media.AudioManager.STREAM_MUSIC, targetVolume, android.media.AudioManager.FLAG_SHOW_UI)
        } catch (e: Exception) { e.printStackTrace() }
    }

    actual fun markSongAsReviewed(song: Song) {
        val reviewed = prefs.getStringSet("reviewed_songs", emptySet())?.toMutableSet() ?: mutableSetOf()
        reviewed.add(song.id.toString())
        prefs.edit().putStringSet("reviewed_songs", reviewed).apply()
        suspiciousTracks.removeIf { it.id == song.id }
        scanForMusic()
    }

    actual fun setCookingMode(enabled: Boolean) { 
        isCookingModeActive.value = enabled
        prefs.edit().putBoolean("cooking_mode", enabled).apply()
        if (enabled) {
            setSleepMode(false)
            setFocusMode(false)
            setPhoneVolume(1.0f) // System volume to 100%
            setVolume(1.0f)      // App volume to 100%
            toggleEqualizer(true)
            setBassBoost(1000)
        } else {
            setBassBoost(prefs.getInt("bass_boost", 0))
        }
    }

    actual fun setSleepMode(enabled: Boolean) {
        isSleepModeActive.value = enabled
        prefs.edit().putBoolean("sleep_mode", enabled).apply()
        if (enabled) {
            setCookingMode(false)
            setFocusMode(false)
            setPhoneVolume(0.3f)  // System volume to 30%
            setVolume(0.2f)
            setBassBoost(0)
            sleepTimerValue.value = 30f
            startSleepTimer()
        } else {
            cancelSleepTimer()
        }
    }

    actual fun setFocusMode(enabled: Boolean) {
        isFocusModeActive.value = enabled
        prefs.edit().putBoolean("focus_mode", enabled).apply()
        if (enabled) {
            setCookingMode(false)
            setSleepMode(false)
            setPhoneVolume(0.5f)  // System volume to 50%
            setVolume(0.4f)
            setEqPreset("Classical")
            setBassBoost(100)
        }
    }

    actual fun disableAllModes() {
        if (isCookingModeActive.value) setCookingMode(false)
        if (isSleepModeActive.value) setSleepMode(false)
        if (isFocusModeActive.value) setFocusMode(false)
    }
    actual fun saveVisualizerStyle(style: String) { visualizerStyle.value = style; prefs.edit().putString("visualizer_style", style).apply() }
    actual fun removeScannedFolder(path: String) {}
    actual fun pickFolderAndScanDirectly(path: String) {}
    actual fun playDroppedFile(file: Any) {}
    actual fun swapFolders(i: Int, j: Int) {
        if (i in folders.indices && j in folders.indices) {
            val temp = folders[i]
            folders[i] = folders[j]
            folders[j] = temp
        }
    }

    actual fun continueCloudPlayback() {
        val song = cloudSuggestion.value ?: return
        val pos = cloudPosition.value
        playSong(song, allSongsMasterList.toList(), "Cloud Sync")
        seekTo(pos)
        cloudSuggestion.value = null
    }

    actual fun getArchivedSongs(): List<Song> {
        return allSongsMasterList.filter { archivedSongIds.contains(it.id) }
    }

    actual fun startFileServer() {}
    actual fun stopFileServer() {}
    actual fun fetchSuggestionsForPlaylist(playlist: Playlist) {
        if (playlist.songs.isEmpty()) return
        viewModelScope.launch {
            isSuggestionsLoading.value = true
            playlistSuggestions.clear()
            
            try {
                YouTubeExtractor.init(app)
                // Избираме до 3 случайни песни за "семена" (seeds) вместо само последната
                val seeds = if (playlist.songs.size > 3) playlist.songs.shuffled().take(3) else playlist.songs
                val allRelated = mutableListOf<Song>()
                val existingIds = playlist.songs.map { it.id }.toSet()
                
                for (seedSong in seeds) {
                    var searchQuery = "${seedSong.title} ${seedSong.artist} spotify mix"
                    var results = YouTubeExtractor.search(searchQuery)
                    
                    if (results.isEmpty()) {
                        searchQuery = "${seedSong.title} ${seedSong.artist}"
                        results = YouTubeExtractor.search(searchQuery)
                    }
                    
                    val topResult = results.firstOrNull()
                    if (topResult != null) {
                        val related = YouTubeExtractor.getRelatedSongs(topResult.uri)
                        allRelated.addAll(related)
                    }
                }
                
                withContext(Dispatchers.Main) {
                    // Филтрираме дубликати и песни, които вече са в плейлиста
                    val filteredRelated = allRelated
                        .filter { it.id !in existingIds }
                        .distinctBy { it.uri } // Махаме еднакви линкове
                        .shuffled()
                        .take(20)
                    
                    playlistSuggestions.addAll(filteredRelated)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                isSuggestionsLoading.value = false
            }
        }
    }

    actual fun saveAdaptivePlayerEnabled(enabled: Boolean) {
        isAdaptivePlayerEnabled.value = enabled
    }
    actual fun saveMiniPlayerPosition(x: Float, y: Float) {}
    actual fun saveMiniPlayerWidth(width: Float) {}
    actual fun downloadSongFromDesktop(song: Song) {
        val user = currentUserEmail.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val doc = Firebase.firestore.collection("users").document(user).get()
                val ip = doc.get<String?>("desktopIp")
                val port = try { doc.get<Long?>("serverPort") ?: 8081L } catch(e: Exception) { 8081L }
                
                if (ip != null) {
                    val url = "http://$ip:$port/download/${song.id}"
                    // Launch browser or handle download (simplified for now)
                    platformOpenLink(url, url)
                }
            } catch (e: Exception) { e.printStackTrace() }
        }
    }

    fun fetchComputerSongs() {
        val user = currentUserEmail.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val doc = Firebase.firestore.collection("users").document(user).get()
                val ip = doc.get<String?>("desktopIp")
                val port = try { doc.get<Long?>("serverPort") ?: 8081L } catch(e: Exception) { 8081L }
                
                if (ip != null) {
                    val client = io.ktor.client.HttpClient(io.ktor.client.engine.cio.CIO)
                    val response = client.get("http://$ip:$port/songs")
                    val json = response.bodyAsText()
                    val gson = com.google.gson.Gson()
                    val type = object : com.google.gson.reflect.TypeToken<List<Song>>() {}.type
                    val songs: List<Song> = gson.fromJson(json, type)
                    
                    withContext(Dispatchers.Main) {
                        computerSongs.clear()
                        computerSongs.addAll(songs)
                    }
                    client.close()
                }
            } catch (e: Exception) { e.printStackTrace() }
        }
    }
}

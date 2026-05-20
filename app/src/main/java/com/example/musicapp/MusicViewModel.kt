package com.example.musicapp

import android.app.Application
import android.content.ComponentName
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.media.MediaMetadataRetriever
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.provider.MediaStore
import android.widget.Toast
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.core.os.LocaleListCompat
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.Style
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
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

class MusicViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = application.getSharedPreferences("MusicAppPrefs", Context.MODE_PRIVATE)
    fun saveAutoScan(enabled: Boolean) {
        autoScan.value = enabled
        prefs.edit()
            .putBoolean("auto_scan", enabled)
            .apply()
    }
    val currentUserEmail = mutableStateOf<String?>(prefs.getString("last_user_email", null))
    val currentUserName = mutableStateOf<String?>(prefs.getString("last_user_name", null))
    val isLoginVisible = mutableStateOf(currentUserEmail.value == null)

    val currentLibraryView = mutableStateOf("CATEGORIES")
    val currentFolderView = mutableStateOf("LIST")
    val isNowPlayingFull = mutableStateOf(false)
    val currentSong = mutableStateOf<Song?>(null)
    val isPlaying = mutableStateOf(false)
    val playerPosition = mutableFloatStateOf(0f)
    val playerDuration = mutableFloatStateOf(0f)
    val isShuffle = mutableStateOf(prefs.getBoolean("is_shuffle", false))
    val repeatMode = mutableStateOf("OFF") // OFF, ALL, ONE
    val isQueueVisible = mutableStateOf(false)
    val playingSource = mutableStateOf<String?>(null)
    val playingFolderName = mutableStateOf<String?>(null)

    // Lyrics
    val currentLyrics = mutableStateOf<String?>(null)
    val syncedLyrics = mutableStateListOf<Pair<Long, String>>()
    val isLyricsLoading = mutableStateOf(false)
    val isLyricsVisible = mutableStateOf(false)

    private fun getLyricsKey(song: Song): String {
        return "lyrics_id_${song.id}"
    }

    private fun getLyricsFallbackKey(song: Song): String {
        val stableId = (song.title + song.artist).lowercase().replace(Regex("[^a-z0-9]"), "")
        return "lyrics_v2_$stableId"
    }

    // Equalizer
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    val isEqualizerEnabled = mutableStateOf(prefs.getBoolean("eq_enabled", false))
    val bassBoostLevel = mutableIntStateOf(prefs.getInt("bass_boost", 0))
    val selectedPreset = mutableStateOf(prefs.getString("eq_preset", "Normal") ?: "Normal")
    val isEqDialogVisible = mutableStateOf(false)

    // Filtering & Search
    val selectedGenreFilter = mutableStateOf<String?>(null)
    val availableGenres = mutableStateListOf<String>()
    val isFilterDialogVisible = mutableStateOf(false)

    // Данни
    val filteredSongs = mutableStateListOf<Song>()
    val folders = mutableStateListOf<Folder>()
    val artists = mutableStateListOf<Artist>()
    val albums = mutableStateListOf<Album>()
    val genres = mutableStateListOf<Genre>()
    val favoriteSongs = mutableStateListOf<Song>()
    val playlists = mutableStateListOf<Playlist>()

    init {
        val lang = prefs.getString("lang", "English") ?: "English"
        val code = when(lang) {
            "Български" -> "bg"
            "Русский" -> "ru"
            "Deutsch" -> "de"
            "日本語" -> "ja"
            else -> "en"
        }
        val appLocale: LocaleListCompat = LocaleListCompat.forLanguageTags(code)
        AppCompatDelegate.setApplicationLocales(appLocale)
    }

    // Category Order
    val categoryOrder = mutableStateListOf<String>()

    // Настройки
    val currentLanguage = mutableStateOf(prefs.getString("lang", "English") ?: "English")
    val isLanguageDialogVisible = mutableStateOf(false)
    val sleepTimerValue = mutableFloatStateOf(0f)
    val isSleepTimerActive = mutableStateOf(false)
    val sleepTimerRemaining = mutableStateOf("")
    val autoScan = mutableStateOf(prefs.getBoolean("auto_scan", true))
    val darkMode = mutableStateOf(prefs.getBoolean("dark_mode", true))
    val filterShortTracks = mutableStateOf(prefs.getBoolean("filter_short_tracks", false))
    val filterNoMetadata = mutableStateOf(prefs.getBoolean("filter_no_metadata", false))

    fun saveFilterShortTracks(enabled: Boolean) {
        filterShortTracks.value = enabled
        prefs.edit().putBoolean("filter_short_tracks", enabled).apply()
    }

    fun saveFilterNoMetadata(enabled: Boolean) {
        filterNoMetadata.value = enabled
        prefs.edit().putBoolean("filter_no_metadata", enabled).apply()
    }

    // Sorting
    val currentSortOrder = mutableStateOf(prefs.getString("sort_order", "Title") ?: "Title")
    val isSortDialogVisible = mutableStateOf(false)
    val artistSortOrder = mutableStateOf(prefs.getString("artist_sort_order", "Name") ?: "Name")
    val isArtistSortDialogVisible = mutableStateOf(false)

    fun setArtistSortOrder(order: String) {
        artistSortOrder.value = order
        prefs.edit().putString("artist_sort_order", order).apply()
        applyArtistSort()
    }

    private fun applyArtistSort() {
        val sorted = when(artistSortOrder.value) {
            "Most Songs" -> artists.sortedByDescending { it.songs.size }
            else -> artists.sortedBy { it.name }
        }
        artists.clear()
        artists.addAll(sorted)
    }

    // Sharing
    val isShareDialogVisible = mutableStateOf(false)
    val songToShare = mutableStateOf<Song?>(null)

    // Shazam Logic
    val isRecognizing = mutableStateOf(false)
    val recognitionResult = mutableStateOf<String?>(null)

    val selectedFolder = mutableStateOf<Folder?>(null)
    val selectedAlbum = mutableStateOf<Album?>(null)
    val selectedArtist = mutableStateOf<Artist?>(null)
    val selectedGenre = mutableStateOf<String?>(null)
    val selectedGenreObject = mutableStateOf<Genre?>(null)
    val selectedPlaylist = mutableStateOf<Playlist?>(null)
    val selectedSmartPlaylist = mutableStateOf<Playlist?>(null)

    val smartPlaylists = mutableStateListOf<Playlist>()

    private var musicService: MusicService? = null
    private var isBound = false

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val binder = service as MusicService.MusicBinder
            musicService = binder.getService()
            isBound = true
            
            musicService?.onStateChanged = { playing ->
                isPlaying.value = playing
                if (playing) startProgressUpdates()
                musicService?.updateMetadata(currentSong.value, playing)
            }
            musicService?.onSongCompleted = {
                nextSong()
            }
            musicService?.onPrepared = { sessionId ->
                setupAudioEffects(sessionId)
            }
            musicService?.onNext = { nextSong() }
            musicService?.onPrevious = { previousSong() }
            musicService?.onSeek = { pos ->
                playerPosition.floatValue = pos.toFloat()
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            musicService = null
            isBound = false
        }
    }

    private var progressJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var originalQueue: List<Song> = emptyList()
    var currentQueue = mutableStateListOf<Song>()

    init {
        loadCategoryOrder()
        if (folders.isEmpty()) folders.add(Folder("My Music", emptyList()))
        loadUserFavorites()
        loadUserPlaylists()
        loadSongsFromCache()
        bindMusicService()
    }

    private fun loadSongsFromCache() {
        val cached = prefs.getString("cached_songs", null) ?: return
        try {
            val arr = JSONArray(cached)
            val songs = mutableListOf<Song>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                songs.add(
                    Song(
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
                )
            }
            if (songs.isNotEmpty()) {
                updateMusicCollections(songs)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun saveSongsToCache(songs: List<Song>) {
        try {
            val arr = JSONArray()
            songs.forEach { song ->
                val obj = JSONObject()
                obj.put("id", song.id)
                obj.put("title", song.title)
                obj.put("artist", song.artist)
                obj.put("album", song.album)
                obj.put("genre", song.genre)
                obj.put("duration", song.duration)
                obj.put("path", song.path)
                obj.put("uri", song.uri)
                obj.put("isVideo", song.isVideo)
                obj.put("dateAdded", song.dateAdded)
                arr.put(obj)
            }
            prefs.edit().putString("cached_songs", arr.toString()).apply()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun updateArtistMetadata(artist: Artist, newImage: String?) {
        val norm = artist.name.lowercase()
        val editor = prefs.edit()
        if (newImage == null) {
            editor.remove("artist_art_$norm")
        } else {
            editor.putString("artist_art_$norm", newImage)
        }
        editor.apply()
        scanForMusic()
    }

    private fun updateMusicCollections(result: List<Song>) {
        applySort(result)
        folders.clear()
        
        val folderOverrides = prefs.getStringSet("folder_name_overrides", emptySet())?.associate {
            val parts = it.split("::")
            parts[0] to parts.getOrNull(1)
        } ?: emptyMap()

        result.groupBy { 
            try { 
                if (it.path.isNotEmpty()) {
                    File(it.path).parentFile?.name 
                } else {
                    val uri = Uri.parse(it.uri)
                    uri.lastPathSegment?.substringBeforeLast("/") ?: it.album
                }
            } catch (e: Exception) { null } ?: "Music" 
        }.forEach { (n, s) -> 
            val displayName = folderOverrides[n] ?: n
            folders.add(Folder(displayName, s, n)) 
        }
        
        if (folders.isEmpty()) folders.add(Folder("My Music", emptyList(), "My Music"))
        
        artists.clear()
        val artistToSongs = mutableMapOf<String, MutableList<Song>>()
        val nameNormToDisplay = mutableMapOf<String, String>()

        result.forEach { song ->
            val individualArtists = song.artist.split(Regex("[,;&]|\\sfeat\\.\\s|\\sft\\.\\s", RegexOption.IGNORE_CASE))
                .map { it.trim() }
                .filter { it.isNotEmpty() && it.lowercase() != "various artists" }

            individualArtists.forEach { name ->
                val norm = name.lowercase()
                artistToSongs.getOrPut(norm) { mutableListOf() }.add(song)
                val currentBest = nameNormToDisplay[norm]
                if (currentBest == null || name.length < currentBest.length) {
                     nameNormToDisplay[norm] = name
                }
            }
        }

        val artistGroups = artistToSongs.map { (norm, songs) ->
            val custom = prefs.getString("artist_art_$norm", null)
            Artist(nameNormToDisplay[norm] ?: norm, songs.distinctBy { it.id }, custom)
        }

        val sortedArtists = when(artistSortOrder.value) {
            "Most Songs" -> artistGroups.sortedByDescending { it.songs.size }
            else -> artistGroups.sortedBy { it.name.lowercase() }
        }
        artists.addAll(sortedArtists)
        
        albums.clear()
        result.groupBy { it.album }.forEach { (n, s) -> 
            albums.add(Album(n, s.firstOrNull()?.artist ?: "Unknown", s)) 
        }

        genres.clear()
        val targetGenreNames = listOf("Rap", "Pop", "Rock", "Jazz", "Classical", "Electronic", "Hip Hop", "Phonk", "Lo-fi")
        val groupedGenres = result.groupBy { song ->
            val songGenre = song.genre.lowercase().replace("-", " ").trim()
            targetGenreNames.find { target ->
                val normalizedTarget = target.lowercase()
                songGenre == normalizedTarget || (normalizedTarget.length > 3 && songGenre.contains(normalizedTarget))
            } ?: "Other"
        }
        
        targetGenreNames.forEach { name ->
            val normalizedName = name.lowercase()
            val songs = groupedGenres[name] ?: groupedGenres.entries.find { it.key.lowercase() == normalizedName }?.value
            if (songs != null) {
                genres.add(Genre(name, songs))
            }
        }

        val otherSongs = result.filter { song ->
            val songGenre = song.genre.lowercase().replace("-", " ").trim()
            targetGenreNames.none { target ->
                val normalizedTarget = target.lowercase()
                songGenre == normalizedTarget || (normalizedTarget.length > 3 && songGenre.contains(normalizedTarget))
            }
        }
        if (otherSongs.isNotEmpty()) {
            genres.add(Genre("Other", otherSongs))
        }

        loadUserFavorites()
        loadUserPlaylists()
        generateSmartPlaylists(result)
        
        availableGenres.clear()
        val genreList = result.map { 
            if (it.genre.isBlank() || it.genre.lowercase() == "unknown") "Folders" else it.genre 
        }.distinct().sorted().toMutableList()
        availableGenres.addAll(genreList)

        selectedFolder.value?.let { current ->
            folders.find { it.name == current.name }?.let { selectedFolder.value = it }
        }
        selectedArtist.value?.let { current ->
            artists.find { it.name == current.name }?.let { selectedArtist.value = it }
        }
        selectedAlbum.value?.let { current ->
            albums.find { it.name == current.name }?.let { selectedAlbum.value = it }
        }
        selectedGenreObject.value?.let { current ->
            genres.find { it.name == current.name }?.let { selectedGenreObject.value = it }
        }
        selectedPlaylist.value?.let { current ->
            playlists.find { it.id == current.id }?.let { selectedPlaylist.value = it }
        }

        // --- ВОЗСТАНОВЯВАНЕ НА ПОСЛЕДНА ПЕСЕН ---
        if (currentSong.value == null || !isPlaying.value) {
            val lastId = prefs.getLong("last_song_id", -1)
            if (lastId != -1L) {
                val lastSong = result.find { it.id == lastId }
                if (lastSong != null) {
                    currentSong.value = lastSong
                    playingSource.value = prefs.getString("last_source", null)
                    playingFolderName.value = prefs.getString("last_folder", null)
                    originalQueue = result.toList()
                    updateQueue()
                    playerDuration.floatValue = lastSong.duration.toFloat()
                    if (currentSong.value?.id != lastSong.id) {
                        playerPosition.floatValue = prefs.getFloat("last_pos", 0f)
                    }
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
        Intent(getApplication(), MusicService::class.java).also { intent ->
            getApplication<Application>().bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE)
        }
    }

    override fun onCleared() {
        super.onCleared()
        if (isBound) {
            getApplication<Application>().unbindService(serviceConnection)
            isBound = false
        }
    }

    private fun loadCategoryOrder() {
        val default = "All Songs,Artists,Albums,Genres,Favorites,Playlists,Smart Playlists"
        val saved = prefs.getString("category_order", default) ?: default
        categoryOrder.clear()
        val list = saved.split(",").toMutableList()
        if (!list.contains("Smart Playlists")) list.add("Smart Playlists")
        if (!list.contains("Genres")) {
            val idx = list.indexOf("Albums")
            if (idx != -1) list.add(idx + 1, "Genres") else list.add("Genres")
        }
        prefs.edit().putString("category_order", list.joinToString(",")).apply()
        categoryOrder.addAll(list)
    }

    private fun saveCategoryOrder() {
        prefs.edit().putString("category_order", categoryOrder.joinToString(",")).apply()
    }

    fun moveCategoryUp(index: Int) {
        if (index > 0) {
            val cat = categoryOrder.removeAt(index)
            categoryOrder.add(index - 1, cat)
            saveCategoryOrder()
        }
    }

    fun moveCategoryDown(index: Int) {
        if (index < categoryOrder.size - 1) {
            val cat = categoryOrder.removeAt(index)
            categoryOrder.add(index + 1, cat)
            saveCategoryOrder()
        }
    }

    fun register(email: String, pass: String, name: String) {
        val e = email.trim().lowercase()
        val n = name.trim()
        if (e.isNotEmpty() && pass.isNotEmpty() && n.isNotEmpty()) {
            if (prefs.contains("user_pass_$e")) {
                Toast.makeText(getApplication(), "User already exists!", Toast.LENGTH_SHORT).show()
                return
            }
            val allPrefs = prefs.all
            for (key in allPrefs.keys) {
                if (key.startsWith("user_name_") && allPrefs[key] == n) {
                    Toast.makeText(getApplication(), "Name '$n' is already taken!", Toast.LENGTH_SHORT).show()
                    return
                }
            }
            prefs.edit().putString("user_pass_$e", pass).apply()
            prefs.edit().putString("user_name_$e", n).apply()
            login(e, pass)
        }
    }

    fun login(email: String, pass: String) {
        val e = email.trim().lowercase()
        val storedPass = prefs.getString("user_pass_$e", null)
        if (storedPass == pass) {
            val name = prefs.getString("user_name_$e", "User") ?: "User"
            currentUserEmail.value = e
            currentUserName.value = name
            prefs.edit().putString("last_user_email", e).apply()
            prefs.edit().putString("last_user_name", name).apply()
            isLoginVisible.value = false
            loadUserFavorites()
            loadUserPlaylists()
            Toast.makeText(getApplication(), "Welcome, $name!", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(getApplication(), "Invalid email or password", Toast.LENGTH_SHORT).show()
        }
    }

    fun logout() {
        currentUserEmail.value = null
        currentUserName.value = null
        prefs.edit().remove("last_user_email").apply()
        prefs.edit().remove("last_user_name").apply()
        isLoginVisible.value = true
        favoriteSongs.clear()
        playlists.clear()
    }

    private fun loadUserFavorites() {
        val user = currentUserEmail.value ?: return
        val favIds = prefs.getStringSet("favs_$user", emptySet()) ?: emptySet()
        favoriteSongs.clear()
        favoriteSongs.addAll(filteredSongs.filter { favIds.contains(it.id.toString()) })
    }

    private fun saveUserFavorites() {
        val user = currentUserEmail.value ?: return
        val favIds = favoriteSongs.map { it.id.toString() }.toSet()
        prefs.edit().putStringSet("favs_$user", favIds).apply()
    }

    fun toggleFavorite(song: Song) {
        if (favoriteSongs.any { it.id == song.id }) {
            favoriteSongs.removeAll { it.id == song.id }
        } else {
            favoriteSongs.add(song)
        }
        saveUserFavorites()
    }

    fun isSongFavorite(song: Song) = favoriteSongs.any { it.id == song.id }

    private fun loadUserPlaylists() {
        val user = currentUserEmail.value ?: return
        val data = prefs.getStringSet("playlists_$user", emptySet()) ?: emptySet()
        playlists.clear()
        data.forEach { line ->
            val parts = line.split("::")
            if (parts.size >= 2) {
                val name = parts[0]
                val ids = parts[1].split(",").filter { it.isNotEmpty() }
                val songList = filteredSongs.filter { ids.contains(it.id.toString()) }
                playlists.add(Playlist(name = name, songs = songList))
            }
        }
    }

    private fun saveUserPlaylists() {
        val user = currentUserEmail.value ?: return
        val set = playlists.map { p -> "${p.name}::${p.songs.joinToString(",") { it.id.toString() }}" }.toSet()
        prefs.edit().putStringSet("playlists_$user", set).apply()
    }

    fun createPlaylist(name: String) {
        val n = name.trim()
        if (n.isNotEmpty() && playlists.none { it.name == n }) {
            playlists.add(Playlist(name = n, songs = emptyList()))
            saveUserPlaylists()
        }
    }

    fun deletePlaylist(playlist: Playlist) {
        playlists.removeAll { it.id == playlist.id }
        saveUserPlaylists()
    }

    fun addSongToPlaylist(song: Song, playlist: Playlist) {
        val idx = playlists.indexOfFirst { it.id == playlist.id }
        if (idx != -1 && !playlists[idx].songs.any { it.id == song.id }) {
            playlists[idx] = playlists[idx].copy(songs = playlists[idx].songs + song)
            saveUserPlaylists()
            Toast.makeText(getApplication(), "Added to ${playlist.name}", Toast.LENGTH_SHORT).show()
        }
    }

    fun addFolderToPlaylist(folder: Folder, playlist: Playlist) {
        addSongsToPlaylist(folder.songs, playlist, "from folder ${folder.name}")
    }

    fun addArtistToPlaylist(artist: Artist, playlist: Playlist) {
        addSongsToPlaylist(artist.songs, playlist, "from artist ${artist.name}")
    }

    fun addAlbumToPlaylist(album: Album, playlist: Playlist) {
        addSongsToPlaylist(album.songs, playlist, "from album ${album.name}")
    }

    fun addGenreToPlaylist(genre: Genre, playlist: Playlist) {
        addSongsToPlaylist(genre.songs, playlist, "from genre ${genre.name}")
    }

    private fun addSongsToPlaylist(songsToAdd: List<Song>, playlist: Playlist, sourceName: String) {
        val idx = playlists.indexOfFirst { it.id == playlist.id }
        if (idx != -1) {
            val existingIds = playlists[idx].songs.map { it.id }.toSet()
            val newSongs = songsToAdd.filter { it.id !in existingIds }
            if (newSongs.isNotEmpty()) {
                playlists[idx] = playlists[idx].copy(songs = playlists[idx].songs + newSongs)
                saveUserPlaylists()
                Toast.makeText(getApplication(), "Added ${newSongs.size} songs $sourceName", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(getApplication(), "All songs $sourceName already in playlist", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun removeSongFromPlaylist(song: Song, playlist: Playlist) {
        val idx = playlists.indexOfFirst { it.id == playlist.id }
        if (idx != -1) {
            playlists[idx] = playlists[idx].copy(songs = playlists[idx].songs.filter { it.id != song.id })
            saveUserPlaylists()
            if (selectedPlaylist.value?.id == playlist.id) selectedPlaylist.value = playlists[idx]
        }
    }

    fun removeFolderFromPlaylist(folder: Folder, playlist: Playlist) {
        val idx = playlists.indexOfFirst { it.id == playlist.id }
        if (idx != -1) {
            val folderIds = folder.songs.map { it.id }.toSet()
            playlists[idx] = playlists[idx].copy(songs = playlists[idx].songs.filter { it.id !in folderIds })
            saveUserPlaylists()
            if (selectedPlaylist.value?.id == playlist.id) selectedPlaylist.value = playlists[idx]
            Toast.makeText(getApplication(), "Removed ${folder.name} songs from ${playlist.name}", Toast.LENGTH_SHORT).show()
        }
    }

    fun removeArtistFromPlaylist(artist: Artist, playlist: Playlist) {
        val idx = playlists.indexOfFirst { it.id == playlist.id }
        if (idx != -1) {
            val artistIds = artist.songs.map { it.id }.toSet()
            playlists[idx] = playlists[idx].copy(songs = playlists[idx].songs.filter { it.id !in artistIds })
            saveUserPlaylists()
            if (selectedPlaylist.value?.id == playlist.id) selectedPlaylist.value = playlists[idx]
            Toast.makeText(getApplication(), "Removed ${artist.name} songs from ${playlist.name}", Toast.LENGTH_SHORT).show()
        }
    }

    fun removeAlbumFromPlaylist(album: Album, playlist: Playlist) {
        val idx = playlists.indexOfFirst { it.id == playlist.id }
        if (idx != -1) {
            val albumIds = album.songs.map { it.id }.toSet()
            playlists[idx] = playlists[idx].copy(songs = playlists[idx].songs.filter { it.id !in albumIds })
            saveUserPlaylists()
            if (selectedPlaylist.value?.id == playlist.id) selectedPlaylist.value = playlists[idx]
            Toast.makeText(getApplication(), "Removed ${album.name} songs from ${playlist.name}", Toast.LENGTH_SHORT).show()
        }
    }

    fun removeGenreFromPlaylist(genre: Genre, playlist: Playlist) {
        val idx = playlists.indexOfFirst { it.id == playlist.id }
        if (idx != -1) {
            val genreIds = genre.songs.map { it.id }.toSet()
            playlists[idx] = playlists[idx].copy(songs = playlists[idx].songs.filter { it.id !in genreIds })
            saveUserPlaylists()
            if (selectedPlaylist.value?.id == playlist.id) selectedPlaylist.value = playlists[idx]
            Toast.makeText(getApplication(), "Removed ${genre.name} songs from ${playlist.name}", Toast.LENGTH_SHORT).show()
        }
    }

    // --- МУЗИКАЛНА ЛОГИКА ---
    fun setSortOrder(order: String) {
        currentSortOrder.value = order
        prefs.edit().putString("sort_order", order).apply()
        val sorted = when(order) {
            "Title" -> filteredSongs.sortedBy { it.title }
            "Artist" -> filteredSongs.sortedBy { it.artist }
            "Genre" -> filteredSongs.sortedBy { it.genre }
            "Date Added" -> filteredSongs.sortedByDescending { it.dateAdded }
            "Duration" -> filteredSongs.sortedBy { it.duration }
            else -> filteredSongs.sortedBy { it.title }
        }
        filteredSongs.clear()
        filteredSongs.addAll(sorted)
    }

    private fun applySort(songs: List<Song>) {
        val sorted = when(currentSortOrder.value) {
            "Title" -> songs.sortedBy { it.title }
            "Artist" -> songs.sortedBy { it.artist }
            "Genre" -> songs.sortedBy { it.genre }
            "Date Added" -> songs.sortedByDescending { it.dateAdded }
            "Duration" -> songs.sortedBy { it.duration }
            else -> songs.sortedBy { it.title }
        }
        filteredSongs.clear()
        filteredSongs.addAll(sorted)
    }

    val duplicateGroups = mutableStateListOf<List<Song>>()
    val isDuplicateDialogVisible = mutableStateOf(false)

    fun findDuplicates() {
        val groups = filteredSongs.groupBy { 
            "${it.title.lowercase().trim()}|${it.artist.lowercase().trim()}|${it.duration / 2000}" 
        }.values.filter { it.size > 1 }
        duplicateGroups.clear()
        duplicateGroups.addAll(groups)
        if (duplicateGroups.isNotEmpty()) isDuplicateDialogVisible.value = true
    }

    fun scanForMusic() {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                val songs = mutableListOf<Song>()
                val resolver = getApplication<Application>().contentResolver
                val audioUri = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
                val audioProj = mutableListOf(MediaStore.Audio.Media._ID, MediaStore.Audio.Media.TITLE, MediaStore.Audio.Media.ARTIST, MediaStore.Audio.Media.ALBUM, MediaStore.Audio.Media.DURATION, MediaStore.Audio.Media.DATA, MediaStore.Audio.Media.DATE_ADDED)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) audioProj.add(MediaStore.Audio.Media.GENRE)
                val selection = "${MediaStore.Audio.Media.DURATION} >= 1000"
                resolver.query(audioUri, audioProj.toTypedArray(), selection, null, "${MediaStore.Audio.Media.TITLE} ASC")?.use { cursor ->
                    val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                    val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                    val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                    val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                    val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                    val dataCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
                    val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
                    val genreCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) cursor.getColumnIndex(MediaStore.Audio.Media.GENRE) else -1
                    while (cursor.moveToNext()) {
                        val id = cursor.getLong(idCol)
                        var genre = if (genreCol != -1) cursor.getString(genreCol) ?: "Folders" else "Folders"
                        if (genre.isBlank() || genre.lowercase() == "unknown") genre = "Folders"
                        songs.add(Song(id, cursor.getString(titleCol) ?: "Unknown", cursor.getString(artistCol) ?: "Unknown", cursor.getString(albumCol) ?: "Unknown", genre, cursor.getLong(durationCol), cursor.getString(dataCol).orEmpty(), ContentUris.withAppendedId(audioUri, id).toString(), false, cursor.getLong(dateCol)))
                    }
                }
                val videoUri = MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                val videoProj = arrayOf(MediaStore.Video.Media._ID, MediaStore.Video.Media.TITLE, MediaStore.Video.Media.ARTIST, MediaStore.Video.Media.ALBUM, MediaStore.Video.Media.DURATION, MediaStore.Video.Media.DATA, MediaStore.Video.Media.DATE_ADDED)
                resolver.query(videoUri, videoProj, null, null, "${MediaStore.Video.Media.TITLE} ASC")?.use { cursor ->
                    while (cursor.moveToNext()) {
                        val id = cursor.getLong(0)
                        songs.add(Song(id, cursor.getString(1) ?: "Video", cursor.getString(2) ?: "Unknown", "Videos", "Video", cursor.getLong(4), cursor.getString(5).orEmpty(), ContentUris.withAppendedId(videoUri, id).toString(), true, cursor.getLong(6)))
                    }
                }
                val manualUris = prefs.getStringSet("manual_songs", emptySet()) ?: emptySet()
                manualUris.forEach { uriStr ->
                    if (songs.none { it.uri == uriStr }) {
                        try {
                            val uri = Uri.parse(uriStr)
                            val retriever = MediaMetadataRetriever()
                            retriever.setDataSource(getApplication(), uri)
                            val t = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE) ?: uri.lastPathSegment ?: "Manual File"
                            val a = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST) ?: "Unknown Artist"
                            val g = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_GENRE) ?: "Unknown"
                            val d = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLong() ?: 0L
                            val isV = getApplication<Application>().contentResolver.getType(uri)?.startsWith("video") == true
                            retriever.release()
                            songs.add(Song(uriStr.hashCode().toLong(), t, a, if (isV) "Videos" else "Manual", g, d, "", uriStr, isV, System.currentTimeMillis()))
                        } catch (e: Exception) {}
                    }
                }
                val overrides = prefs.getStringSet("meta_overrides", emptySet()) ?: emptySet()
                val deletedIds = prefs.getStringSet("deleted_songs", emptySet()) ?: emptySet()
                val overrideMap = overrides.associate { val parts = it.split("::"); parts[0] to Triple(parts.getOrNull(1), parts.getOrNull(2), parts.getOrNull(3)) }
                var finalSongs = songs.filter { !deletedIds.contains(it.id.toString()) }.map { song -> overrideMap[song.id.toString()]?.let { (t, a, art) -> song.copy(title = t ?: song.title, artist = a ?: song.artist, customArt = if (art.isNullOrEmpty()) null else art) } ?: song }
                if (filterShortTracks.value) finalSongs = finalSongs.filter { it.duration >= 30000 }
                if (filterNoMetadata.value) finalSongs = finalSongs.filter { it.title.lowercase() != "unknown" && it.artist.lowercase() != "unknown" && it.title.isNotBlank() && !it.title.contains("audiotrack", true) }
                finalSongs
            }
            updateMusicCollections(result)
            saveSongsToCache(result)
            findDuplicates()
        }
    }

    fun addSongManually(uri: Uri, context: Context) {
        viewModelScope.launch {
            val uriStr = uri.toString()
            val manualSongs = prefs.getStringSet("manual_songs", emptySet())?.toMutableSet() ?: mutableSetOf()
            if (manualSongs.add(uriStr)) prefs.edit().putStringSet("manual_songs", manualSongs).apply()
            scanForMusic()
        }
    }

    fun updateSongMetadata(song: Song, newTitle: String, newArtist: String, newArt: String? = null) {
        val overrides = prefs.getStringSet("meta_overrides", emptySet())?.toMutableSet() ?: mutableSetOf()
        overrides.removeIf { it.startsWith("${song.id}::") }
        val artStr = newArt ?: song.customArt ?: ""
        overrides.add("${song.id}::$newTitle::$newArtist::$artStr")
        prefs.edit().putStringSet("meta_overrides", overrides).apply()
        scanForMusic()
    }

    fun deleteSong(song: Song, shouldScan: Boolean = true) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val uri = Uri.parse(song.uri)
                if (uri.scheme == "content") getApplication<Application>().contentResolver.delete(uri, null, null)
                else if (song.path.isNotEmpty()) { val file = File(song.path); if (file.exists()) file.delete() }
            } catch (e: Exception) { e.printStackTrace() }
        }
        val deleted = prefs.getStringSet("deleted_songs", emptySet())?.toMutableSet() ?: mutableSetOf()
        deleted.add(song.id.toString())
        prefs.edit().putStringSet("deleted_songs", deleted).apply()
        val manual = prefs.getStringSet("manual_songs", emptySet())?.toMutableSet() ?: mutableSetOf()
        if (manual.remove(song.uri)) prefs.edit().putStringSet("manual_songs", manual).apply()
        if (currentSong.value?.id == song.id) { nextSong(); if (currentSong.value?.id == song.id) { stopPlayback(); currentSong.value = null } }
        filteredSongs.removeIf { it.id == song.id }
        favoriteSongs.removeIf { it.id == song.id }
        currentQueue.removeIf { it.id == song.id }
        if (shouldScan) scanForMusic()
    }

    fun playSong(song: Song, sourceQueue: List<Song> = filteredSongs, sourceName: String? = null, folderName: String? = null) {
        if (sourceName != null) {
            playingSource.value = sourceName
            prefs.edit().putString("last_source", sourceName).apply()
        }
        if (folderName != null) {
            playingFolderName.value = folderName
            prefs.edit().putString("last_folder", folderName).apply()
        }
        prefs.edit().putLong("last_song_id", song.id).apply()
        prefs.edit().putFloat("last_pos", 0f).apply()
        originalQueue = sourceQueue; updateQueue(); currentSong.value = song; playerPosition.floatValue = 0f; playerDuration.floatValue = song.duration.toFloat()
        fetchLyrics(song)
        if (song.isVideo) { musicService?.pauseMusic(); isPlaying.value = true }
        else { musicService?.playMusic(song); startProgressUpdates() }
    }

    private fun setupAudioEffects(sessionId: Int) {
        try {
            equalizer?.release(); bassBoost?.release()
            equalizer = Equalizer(0, sessionId).apply { enabled = isEqualizerEnabled.value; applyCurrentPreset() }
            bassBoost = BassBoost(0, sessionId).apply { enabled = isEqualizerEnabled.value; setStrength(bassBoostLevel.intValue.toShort()) }
        } catch (e: Exception) { e.printStackTrace() }
    }

    fun toggleEqualizer(enabled: Boolean) { isEqualizerEnabled.value = enabled; equalizer?.enabled = enabled; bassBoost?.enabled = enabled; prefs.edit().putBoolean("eq_enabled", enabled).apply() }
    fun setBassBoost(level: Int) { bassBoostLevel.intValue = level; bassBoost?.setStrength(level.toShort()); prefs.edit().putInt("bass_boost", level).apply() }
    fun setEqPreset(preset: String) { selectedPreset.value = preset; applyCurrentPreset(); prefs.edit().putString("eq_preset", preset).apply() }

    private fun applyCurrentPreset() {
        val eq = equalizer ?: return
        try {
            val numPresets = eq.numberOfPresets
            for (i in 0 until numPresets) { if (eq.getPresetName(i.toShort()) == selectedPreset.value) { eq.usePreset(i.toShort()); return } }
            if (selectedPreset.value == "Normal") eq.usePreset(0)
        } catch (e: Exception) {}
    }

    fun getEqPresets(): List<String> {
        val eq = equalizer ?: try { Equalizer(0, 0) } catch(e:Exception) { null }
        val list = mutableListOf<String>()
        eq?.let { for (i in 0 until it.numberOfPresets) { list.add(it.getPresetName(i.toShort())) } }
        if (list.isEmpty()) return listOf("Normal", "Rock", "Pop", "Jazz", "Classical")
        return list
    }

    fun togglePlayPause() { if (currentSong.value?.isVideo == true) { isPlaying.value = !isPlaying.value; return }; musicService?.togglePlayPause() }
    fun seekTo(pos: Float) { if (currentSong.value?.isVideo == false) musicService?.seekTo(pos.toInt()); playerPosition.floatValue = pos }
    fun stopPlayback() { musicService?.pauseMusic(); isPlaying.value = false; playerPosition.floatValue = 0f }
    fun nextSong() {
        val cur = currentSong.value ?: return
        if (currentQueue.isEmpty()) { originalQueue = filteredSongs.toList(); updateQueue() }
        if (repeatMode.value == "ONE") { playSong(cur, originalQueue); return }
        val idx = currentQueue.indexOfFirst { it.id == cur.id }
        if (currentQueue.isNotEmpty()) {
            val nextIdx = idx + 1
            if (nextIdx < currentQueue.size) playSong(currentQueue[nextIdx], originalQueue)
            else { if (repeatMode.value == "ALL") playSong(currentQueue[0], originalQueue) else stopPlayback() }
        }
    }

    fun toggleRepeatMode() { repeatMode.value = when (repeatMode.value) { "OFF" -> "ALL"; "ALL" -> "ONE"; else -> "OFF" } }
    fun previousSong() {
        val cur = currentSong.value ?: return
        if (currentQueue.isEmpty()) { originalQueue = filteredSongs.toList(); updateQueue() }
        val idx = currentQueue.indexOfFirst { it.id == cur.id }
        if (currentQueue.isNotEmpty()) { val prevIdx = if (idx >= 0) (idx - 1 + currentQueue.size) % currentQueue.size else 0; playSong(currentQueue[prevIdx], originalQueue) }
    }
    fun toggleShuffle() { 
        setShuffle(!isShuffle.value)
    }
    fun setShuffle(enabled: Boolean) {
        isShuffle.value = enabled
        prefs.edit().putBoolean("is_shuffle", enabled).apply()
        updateQueue()
    }

    fun renameFolder(folder: Folder, newName: String) {
        val original = if (folder.originalPath.isNotEmpty()) folder.originalPath else folder.name
        val overrides = prefs.getStringSet("folder_name_overrides", emptySet())?.toMutableSet() ?: mutableSetOf()
        overrides.removeIf { it.startsWith("$original::") }
        overrides.add("$original::$newName")
        prefs.edit().putStringSet("folder_name_overrides", overrides).apply()
        scanForMusic()
    }

    private fun updateQueue() { currentQueue.clear(); currentQueue.addAll(if (isShuffle.value) originalQueue.shuffled() else originalQueue) }
    fun deleteFolder(folder: Folder) { folder.songs.forEach { deleteSong(it, shouldScan = false) }; scanForMusic() }
    fun createNewFolder(name: String) { val n = name.trim(); if (n.isNotEmpty() && folders.none { it.name == n }) folders.add(Folder(n, emptyList(), n)) }
    fun startSleepTimer() {
        sleepTimerJob?.cancel()
        if (sleepTimerValue.floatValue <= 0) { isSleepTimerActive.value = false; sleepTimerRemaining.value = ""; return }
        isSleepTimerActive.value = true
        sleepTimerJob = viewModelScope.launch {
            var rem = (sleepTimerValue.floatValue * 60 * 1000).toLong()
            while (rem > 0) {
                sleepTimerRemaining.value = String.format("%02d:%02d", rem / 60000, (rem % 60000) / 1000)
                delay(1000); rem -= 1000
                if (!isSleepTimerActive.value) return@launch
            }
            stopPlayback(); isSleepTimerActive.value = false; android.os.Process.killProcess(android.os.Process.myPid())
        }
    }
    fun cancelSleepTimer() { isSleepTimerActive.value = false; sleepTimerJob?.cancel(); sleepTimerRemaining.value = "" }
    private fun startProgressUpdates() {
        progressJob?.cancel()
        progressJob = viewModelScope.launch {
            while (isActive) {
                musicService?.let {
                    if (it.isPlaying()) {
                        val pos = it.getCurrentPosition().toFloat()
                        playerPosition.floatValue = pos
                        // Save progress every 5 seconds to avoid excessive writes but keep it fresh
                        if (System.currentTimeMillis() % 5000 < 600) {
                             prefs.edit().putFloat("last_pos", pos).apply()
                        }
                    }
                }
                delay(500)
            }
        }
    }
    fun setLanguage(lang: String) {
        currentLanguage.value = lang; prefs.edit().putString("lang", lang).apply()
        val code = when(lang) { "Български" -> "bg"; "Русский" -> "ru"; "Deutsch" -> "de"; "日本語" -> "ja"; else -> "en" }
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(code))
    }
    fun setDarkMode(enabled: Boolean) { darkMode.value = enabled; prefs.edit().putBoolean("dark_mode", enabled).apply() }
    fun getTopArtistsForGenre(genreName: String): String {
        val genreSongs = genres.find { it.name == genreName }?.songs ?: filteredSongs.filter { it.genre == genreName }
        return genreSongs.groupBy { it.artist }.mapValues { it.value.size }.toList().sortedByDescending { it.second }.take(3).joinToString(", ") { it.first }
    }
    fun getGenreIcon(genre: String): ImageVector {
        return when (genre.lowercase()) {
            "all songs" -> Icons.Default.MusicNote
            "rock" -> Icons.Default.MusicNote
            "jazz" -> Icons.Default.MusicNote
            "rap", "hip hop", "hip-hop" -> Icons.Default.Mic
            "pop" -> Icons.Default.AutoAwesome
            "electronic", "dance", "techno" -> Icons.Default.FlashOn
            "classical" -> Icons.Default.Album
            "phonk" -> Icons.Default.FlashOn
            "lo-fi", "lofi" -> Icons.Default.MusicNote
            "folders", "unknown", "music", "other" -> Icons.Default.Folder
            else -> Icons.Default.Style
        }
    }
    fun identifyMusic(context: Context) {
        try { val intent = Intent("com.google.android.googlequicksearchbox.MUSIC_SEARCH"); intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); context.startActivity(intent) }
        catch (e: Exception) {
            try { val intent = Intent(Intent.ACTION_VIEW, Uri.parse("shazam://identify")); intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); context.startActivity(intent) }
            catch (e2: Exception) { val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=what+is+this+song")); intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); context.startActivity(intent) }
        }
    }
    fun saveManualLyrics(song: Song, lyrics: String) { val key = getLyricsKey(song); prefs.edit().putString(key, lyrics).apply(); currentLyrics.value = lyrics; parseLrc(lyrics) }
    private fun parseLrc(lrc: String) {
        syncedLyrics.clear()
        val lines = lrc.split("\n")
        val pattern = java.util.regex.Pattern.compile("\\[(\\d{1,2}):(\\d{2})[\\.:](\\d{2,3})\\](.*)")
        var hasTimestamps = false
        lines.forEach { line ->
            val matcher = pattern.matcher(line.trim())
            if (matcher.find()) {
                hasTimestamps = true
                val min = matcher.group(1)?.toLong() ?: 0L
                val sec = matcher.group(2)?.toLong() ?: 0L
                val msStr = matcher.group(3) ?: "0"
                val text = matcher.group(4)?.trim() ?: ""
                val ms = msStr.toLong()
                val finalMs = if (msStr.length == 2) ms * 10 else ms
                val timestamp = (min * 60 * 1000) + (sec * 1000) + finalMs
                syncedLyrics.add(timestamp to text)
            }
        }
        if (!hasTimestamps && lrc.isNotBlank()) {
            val plainLines = lines.map { it.trim() }.filter { it.isNotBlank() }
            if (plainLines.isNotEmpty()) {
                val totalDuration = currentSong.value?.duration ?: 0L
                if (totalDuration > 0) {
                    val startPadding = (totalDuration * 0.05).toLong()
                    val usableDuration = (totalDuration * 0.90).toLong()
                    val interval = if (plainLines.size > 1) usableDuration / (plainLines.size - 1) else 0
                    plainLines.forEachIndexed { index, text -> syncedLyrics.add((startPadding + (index * interval)) to text) }
                }
            }
        }
        syncedLyrics.sortBy { it.first }
    }
    fun fetchLyrics(song: Song) {
        viewModelScope.launch {
            isLyricsLoading.value = true; currentLyrics.value = null; syncedLyrics.clear()
            val idKey = getLyricsKey(song)
            val metaKey = getLyricsFallbackKey(song)
            val manual = prefs.getString(idKey, null) ?: prefs.getString(metaKey, null) ?: prefs.getString("manual_lyrics_${song.id}", null)
            if (manual != null) { currentLyrics.value = manual; parseLrc(manual); isLyricsLoading.value = false; return@launch }
            val result = withContext(Dispatchers.IO) { try { val url = "https://api.lyrics.ovh/v1/${Uri.encode(song.artist)}/${Uri.encode(song.title)}"; URL(url).readText().let { JSONObject(it).getString("lyrics") } } catch (e: Exception) { null } }
            if (currentSong.value?.id == song.id) { currentLyrics.value = result ?: "Lyrics not found for this song."; if (result != null) parseLrc(result) }
            isLyricsLoading.value = false
        }
    }
}

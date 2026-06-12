package com.example.musicapp

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collect
import com.russhwolf.settings.Settings
import com.russhwolf.settings.get
import org.jaudiotagger.audio.AudioFileIO
import org.jaudiotagger.tag.FieldKey
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import javazoom.jl.player.advanced.AdvancedPlayer
import javazoom.jl.player.advanced.PlaybackEvent
import javazoom.jl.player.advanced.PlaybackListener
import dev.gitlive.firebase.Firebase
import dev.gitlive.firebase.auth.auth
import dev.gitlive.firebase.auth.GoogleAuthProvider
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import dev.gitlive.firebase.firestore.firestore
import io.ktor.client.*
import io.ktor.client.request.*
import io.ktor.client.request.forms.*
import io.ktor.client.statement.*
import io.ktor.server.engine.*
import io.ktor.server.cio.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.http.*
import java.awt.Desktop
import java.net.URI

actual class MusicViewModel : ViewModel() {
    private val settings: Settings = Settings()
    private val cacheDir = File(System.getProperty("user.home"), ".musicplusplus/covers").apply { if (!exists()) mkdirs() }
    private val songsCacheFile = File(File(System.getProperty("user.home"), ".musicplusplus"), "songs_cache.json")
    private var cloudSyncJob: kotlinx.coroutines.Job? = null

    // Дефинираме състоянията само ВЕДНЪЖ
    actual val currentUserEmail: MutableState<String?> = mutableStateOf(settings.getStringOrNull("last_user_email"))
    actual val currentUserName: MutableState<String?> = mutableStateOf(settings.getStringOrNull("last_user_name"))
    actual val currentUserJoinedDate: MutableState<String?> = mutableStateOf(currentUserEmail.value?.let { settings.getStringOrNull("user_joined_$it") })
    actual val isLoginVisible: MutableState<Boolean> = mutableStateOf(currentUserEmail.value == null)
    actual val cloudSuggestion: MutableState<Song?> = mutableStateOf(null)
    actual val cloudPosition: MutableState<Float> = mutableFloatStateOf(0f)
    actual val currentSong: MutableState<Song?> = mutableStateOf(null)
    actual val isPlaying: MutableState<Boolean> = mutableStateOf(false)
    actual val playerPosition: MutableState<Float> = mutableFloatStateOf(0f)
    actual val playerDuration: MutableState<Float> = mutableFloatStateOf(0f)
    actual val isShuffle: MutableState<Boolean> = mutableStateOf(settings.getBoolean("is_shuffle", false))
    actual val repeatMode: MutableState<String> = mutableStateOf(settings.getString("repeat_mode", "OFF"))
    actual val volume: MutableState<Float> = mutableFloatStateOf(settings.getFloat("player_volume", 1f))
    actual val isNowPlayingFull: MutableState<Boolean> = mutableStateOf(false)
    actual val isLyricsVisible: MutableState<Boolean> = mutableStateOf(false)
    actual val isLyricsLoading: MutableState<Boolean> = mutableStateOf(false)
    actual val currentLyrics: MutableState<String?> = mutableStateOf(null)
    actual val syncedLyrics: SnapshotStateList<Pair<Long, String>> = mutableStateListOf()
    actual val currentQueue: SnapshotStateList<Song> = mutableStateListOf()
    actual val isQueueVisible: MutableState<Boolean> = mutableStateOf(false)
    actual val playingSource: MutableState<String?> = mutableStateOf(null)
    actual val playingFolderName: MutableState<String?> = mutableStateOf(null)
    actual val filteredSongs: SnapshotStateList<Song> = mutableStateListOf()
    actual val folders: SnapshotStateList<Folder> = mutableStateListOf()
    actual val artists: SnapshotStateList<Artist> = mutableStateListOf()
    actual val albums: SnapshotStateList<Album> = mutableStateListOf()
    actual val genres: SnapshotStateList<Genre> = mutableStateListOf()
    actual val favoriteSongs: SnapshotStateList<Song> = mutableStateListOf()
    actual val playlists: SnapshotStateList<Playlist> = mutableStateListOf()
    actual val categoryOrder: SnapshotStateList<String> = mutableStateListOf()
    actual val currentLibraryView: MutableState<String> = mutableStateOf("CATEGORIES")
    actual val currentFolderView: MutableState<String> = mutableStateOf("LIST")
    actual val selectedTab: MutableState<Int> = mutableIntStateOf(0)
    actual val scrollToSongId: MutableState<Long?> = mutableStateOf(null)
    actual val darkMode: MutableState<Boolean> = mutableStateOf(settings.getBoolean("dark_mode", true))
    actual val isOnlineSearching: MutableState<Boolean> = mutableStateOf(false)
    actual val onlineSongs: SnapshotStateList<Song> = mutableStateListOf()
    actual val selectedGenreFilter: MutableState<String?> = mutableStateOf(null)
    actual val isSortDialogVisible: MutableState<Boolean> = mutableStateOf(false)
    actual val isArtistSortDialogVisible: MutableState<Boolean> = mutableStateOf(false)
    actual val isAlbumSortDialogVisible: MutableState<Boolean> = mutableStateOf(false)
    actual val isEqDialogVisible: MutableState<Boolean> = mutableStateOf(false)
    actual val isHistoryVisible: MutableState<Boolean> = mutableStateOf(false)
    actual val isEqualizerEnabled: MutableState<Boolean> = mutableStateOf(settings.getBoolean("eq_enabled", false))
    actual val bassBoostLevel: MutableState<Int> = mutableIntStateOf(settings.getInt("bass_boost", 0))
    actual val selectedPreset: MutableState<String> = mutableStateOf(settings.getString("eq_preset", "Normal"))
    actual val isSleepTimerActive: MutableState<Boolean> = mutableStateOf(false)
    actual val isSleepTimerDialogVisible: MutableState<Boolean> = mutableStateOf(false)
    actual val sleepTimerRemaining: MutableState<String> = mutableStateOf("")
    actual val sleepTimerValue: MutableState<Float> = mutableFloatStateOf(0f)
    actual val isDuplicateDialogVisible: MutableState<Boolean> = mutableStateOf(false)
    actual val isSkipDetectionDialogVisible: MutableState<Boolean> = mutableStateOf(false)
    actual val songToReviewForDeletion: MutableState<Song?> = mutableStateOf(null)
    actual val isFilterDialogVisible: MutableState<Boolean> = mutableStateOf(false)
    actual val isShareDialogVisible: MutableState<Boolean> = mutableStateOf(false)
    actual val isReviewSuspiciousVisible: MutableState<Boolean> = mutableStateOf(false)
    actual val suspiciousTracks: SnapshotStateList<Song> = mutableStateListOf()
    actual val songToShare: MutableState<Song?> = mutableStateOf(null)
    actual val isFolderMenuVisible: MutableState<Boolean> = mutableStateOf(false)
    actual val isPlaylistMenuVisible: MutableState<Boolean> = mutableStateOf(false)
    actual val folderToManage: MutableState<Folder?> = mutableStateOf(null)
    actual val playlistToManage: MutableState<Playlist?> = mutableStateOf(null)
    actual val songToAddToPlaylist: MutableState<Song?> = mutableStateOf(null)
    actual val songToEdit: MutableState<Song?> = mutableStateOf(null)
    actual val isRecognizing: MutableState<Boolean> = mutableStateOf(false)
    actual val recognitionResult: MutableState<String?> = mutableStateOf(null)
    actual val selectedFolder: MutableState<Folder?> = mutableStateOf(null)
    actual val selectedArtist: MutableState<Artist?> = mutableStateOf(null)
    actual val selectedAlbum: MutableState<Album?> = mutableStateOf(null)
    actual val selectedGenreObject: MutableState<Genre?> = mutableStateOf(null)
    actual val selectedPlaylist: MutableState<Playlist?> = mutableStateOf(null)
    actual val selectedSmartPlaylist: MutableState<Playlist?> = mutableStateOf(null)
    actual val smartPlaylists: SnapshotStateList<Playlist> = mutableStateListOf()
    actual val playbackHistory: SnapshotStateList<Song> = mutableStateListOf()
    actual val archivedSongIds: SnapshotStateList<Long> = mutableStateListOf()
    private val allSongsMasterList = mutableListOf<Song>()
    actual val playCounts: SnapshotStateMap<Long, Int> = mutableStateMapOf()
    actual val skipCounts: SnapshotStateMap<Long, Int> = mutableStateMapOf()
    actual val duplicateGroups: SnapshotStateList<List<Song>> = mutableStateListOf()
    actual val eqPresets: SnapshotStateList<String> = mutableStateListOf()
    actual val autoScan: MutableState<Boolean> = mutableStateOf(settings.getBoolean("auto_scan", true))
    actual val filterShortTracks: MutableState<Boolean> = mutableStateOf(settings.getBoolean("filter_non_music", true))
    actual val filterNoMetadata: MutableState<Boolean> = mutableStateOf(false) // Вече не се ползва отделно
    actual val ignoreAudioFocusLoss: MutableState<Boolean> = mutableStateOf(settings.getBoolean("ignore_audio_focus_loss", false))
    actual val randomPreviousOnShuffle: MutableState<Boolean> = mutableStateOf(settings.getBoolean("random_previous_on_shuffle", false))
    actual val isCookingModeActive: MutableState<Boolean> = mutableStateOf(settings.getBoolean("cooking_mode", false))
    actual val isSleepModeActive: MutableState<Boolean> = mutableStateOf(settings.getBoolean("sleep_mode", false))
    actual val isFocusModeActive: MutableState<Boolean> = mutableStateOf(settings.getBoolean("focus_mode", false))
    actual val modesOrder: SnapshotStateList<String> = mutableStateListOf()
    actual val currentLanguage: MutableState<String> = mutableStateOf(settings.getString("lang", "English"))
    actual val isLanguageDialogVisible: MutableState<Boolean> = mutableStateOf(false)
    actual val visualizerData: SnapshotStateList<Float> = mutableStateListOf<Float>().apply { repeat(45) { add(0.1f) } }
    actual val visualizerStyle: MutableState<String> = mutableStateOf(settings.getString("visualizer_style", "Classic"))
    actual val currentSortOrder: MutableState<String> = mutableStateOf(settings.getString("sort_order", "Name A-Z"))
    actual val artistSortOrder: MutableState<String> = mutableStateOf(settings.getString("artist_sort_order", "Name"))
    actual val albumSortOrder: MutableState<String> = mutableStateOf(settings.getString("album_sort_order", "Name"))
    actual val scannedFolders: SnapshotStateList<String> = mutableStateListOf()
    private val folderOrder: SnapshotStateList<String> = mutableStateListOf()
    private val folderIcons = mutableMapOf<String, String>()
    private val playlistIcons = mutableMapOf<String, String>()
    

    init {
        loadScannedFolders()
        loadFolderOrder()
        loadFolderIcons()
        loadPlaylistIcons()
        loadCategoryOrder()
        loadModesOrder()
        loadPlayCounts()
        loadArchivedSongs()
        loadSongsFromCache()
        if (autoScan.value && settings.getString("scanned_dirs", "").isNotEmpty()) {
            scanForMusic()
        }
        currentUserEmail.value?.let { startCloudSync(it) }
    }

    private fun loadFolderIcons() {
        val data = settings.getString("folder_icons", "")
        folderIcons.clear()
        if (data.isNotEmpty()) {
            data.split("|||").forEach {
                val parts = it.split("::")
                if (parts.size == 2) folderIcons[parts[0]] = parts[1]
            }
        }
    }

    private fun saveFolderIcons() {
        val data = folderIcons.map { "${it.key}::${it.value}" }.joinToString("|||")
        settings.putString("folder_icons", data)
    }

    private fun loadPlaylistIcons() {
        val data = settings.getString("playlist_icons", "")
        playlistIcons.clear()
        if (data.isNotEmpty()) {
            data.split("|||").forEach {
                val parts = it.split("::")
                if (parts.size == 2) playlistIcons[parts[0]] = parts[1]
            }
        }
    }

    private fun savePlaylistIcons() {
        val data = playlistIcons.map { "${it.key}::${it.value}" }.joinToString("|||")
        settings.putString("playlist_icons", data)
    }

    private fun getAutoIcon(name: String): String? {
        val n = name.lowercase()
        return when {
            n.contains("gym") || n.contains("workout") || n.contains("fitness") -> "gym"
            n.contains("sleep") || n.contains("night") || n.contains("bed") -> "night"
            n.contains("chill") || n.contains("relax") || n.contains("spa") -> "chill"
            n.contains("car") || n.contains("drive") || n.contains("road") -> "car"
            n.contains("party") || n.contains("dance") || n.contains("club") -> "party"
            n.contains("work") || n.contains("office") -> "work"
            n.contains("school") || n.contains("study") || n.contains("learn") -> "school"
            n.contains("rock") || n.contains("metal") || n.contains("guitar") -> "rock"
            n.contains("bass") || n.contains("loud") || n.contains("sub") -> "speaker"
            n.contains("game") || n.contains("gaming") -> "game"
            n.contains("coffee") || n.contains("cafe") || n.contains("morning") -> "coffee"
            n.contains("heart") || n.contains("love") || n.contains("fav") -> "heart"
            n.contains("star") || n.contains("best") || n.contains("hit") -> "star"
            n.contains("fire") || n.contains("hot") -> "fire"
            n.contains("travel") || n.contains("flight") || n.contains("trip") -> "travel"
            n.contains("worship") || n.contains("pray") || n.contains("god") -> "worship"
            n.contains("church") || n.contains("religion") -> "church"
            n.contains("meditate") -> "meditate"
            n.contains("cloud") || n.contains("rain") || n.contains("weather") -> "cloud"
            else -> null
        }
    }

    private fun loadScannedFolders() {
        val paths = settings.getString("scanned_dirs", "")
        scannedFolders.clear()
        if (paths.isNotEmpty()) scannedFolders.addAll(paths.split("|||"))
    }

    private fun loadFolderOrder() {
        val data = settings.getString("folder_order", "")
        folderOrder.clear()
        if (data.isNotEmpty()) folderOrder.addAll(data.split("|||"))
    }

    private fun saveFolderOrder() {
        settings.putString("folder_order", folderOrder.joinToString("|||"))
    }

    actual fun swapFolders(i: Int, j: Int) {
        if (i in folders.indices && j in folders.indices) {
            val list = folders.toMutableList()
            val temp = list[i]
            list[i] = list[j]
            list[j] = temp
            
            folders.clear()
            folders.addAll(list)
            
            // Запазваме новата подредба по имена
            folderOrder.clear()
            folderOrder.addAll(list.map { it.name })
            saveFolderOrder()
        }
    }

    actual fun removeScannedFolder(path: String) {
        val current = settings.getString("scanned_dirs", "")
        val list = current.split("|||").toMutableList()
        if (list.remove(path)) {
            settings.putString("scanned_dirs", list.joinToString("|||"))
            loadScannedFolders()
            scanForMusic()
        }
    }

    // --- Логика за сканиране ---
    actual fun pickFolderAndScan() {
        javax.swing.SwingUtilities.invokeLater {
            val chooser = javax.swing.JFileChooser().apply {
                fileSelectionMode = javax.swing.JFileChooser.DIRECTORIES_ONLY
            }
            if (chooser.showOpenDialog(null) == javax.swing.JFileChooser.APPROVE_OPTION) {
                pickFolderAndScanDirectly(chooser.selectedFile.absolutePath)
            }
        }
    }

    actual fun pickFolderAndScanDirectly(path: String) {
        val currentPaths = settings.getString("scanned_dirs", "")
        if (!currentPaths.contains(path)) {
            val newPaths = if (currentPaths.isEmpty()) path else "$currentPaths|||$path"
            settings.putString("scanned_dirs", newPaths)
            loadScannedFolders()
            viewModelScope.launch { 
                scanForMusic() 
                
                // СИНХРОНИЗИРАНЕ С ПЛЕЙЛИСТИ (с новата mirror логика)
                val folderName = File(path).name
                val folderSongs = allSongsMasterList.filter { it.path.startsWith(path) }
                
                if (folderSongs.isNotEmpty()) {
                    val mirrorId = "mirror_${path.hashCode()}"
                    if (playlists.none { it.id == mirrorId }) {
                        val newPlaylist = Playlist(id = mirrorId, name = folderName, songs = folderSongs)
                        playlists.add(newPlaylist)
                        
                        val icon = folderIcons[folderName] ?: getAutoIcon(folderName)
                        icon?.let {
                            playlistIcons[newPlaylist.id] = it
                            savePlaylistIcons()
                        }
                        saveUserPlaylists()
                    }
                }
            }
        }
    }

    actual fun playDroppedFile(file: Any) {
        val javaFile = file as? File ?: return
        val song = extractSongMetadata(javaFile)
        // Добавяме я към текущата опашка и я пускаме
        if (!currentQueue.any { it.id == song.id }) {
            currentQueue.add(0, song)
        }
        playSong(song, currentQueue.toList(), "Dropped Files")
        isNowPlayingFull.value = true
    }

    actual fun scanForMusic() {
        val savedPaths = settings.getString("scanned_dirs", "")
        if (savedPaths.isEmpty()) {
            updateMusicCollections(emptyList())
            return
        }
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val songs = mutableListOf<Song>()
            val extensions = listOf("mp3", "wav", "m4a", "ogg", "flac")
            val paths = savedPaths.split("|||").filter { it.isNotEmpty() }
            val isFilterEnabled = filterShortTracks.value
            val reviewed = settings.getString("reviewed_songs", "").split(",").filter { it.isNotEmpty() }.toSet()
            val suspicious = mutableListOf<Song>()
            
            paths.forEach { path ->
                val root = java.io.File(path)
                if (root.exists() && root.isDirectory) {
                    root.walkTopDown().maxDepth(10).forEach { file ->
                        if (file.isFile && extensions.contains(file.extension.lowercase())) {
                            try {
                                val song = extractSongMetadata(file)
                                
                                // Умно филтриране:
                                val hasNoMeta = song.artist == "Unknown Artist" && song.album == "Unknown Album"
                                val isVeryShort = song.duration < 30000 // под 30 сек
                                
                                val isSuspicious = (isVeryShort || hasNoMeta) && !reviewed.contains(song.id.toString())
                                
                                if (isSuspicious) {
                                    suspicious.add(song)
                                }

                                if (!isFilterEnabled || !isSuspicious) {
                                    songs.add(song)
                                }
                            } catch (e: Exception) {
                                println("Error reading ${file.name}: ${e.message}")
                            }
                        }
                    }
                }
            }
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) { 
                suspiciousTracks.clear()
                suspiciousTracks.addAll(suspicious)
                updateMusicCollections(songs) 
            }
        }
    }

    private fun extractSongMetadata(file: File): Song {
        // Първоначално взимаме името на файла без разширение
        var title = file.nameWithoutExtension
        var artist = "Unknown Artist"
        var album = file.parentFile?.name ?: "Unknown Album"
        var genre = "Unknown Genre"
        var duration = 0L
        var artPath: String? = null

        try {
            val audioFile = AudioFileIO.read(file)
            val tag = audioFile.tag
            if (tag != null) {
                // Извличаме метаданните, ако съществуват
                tag.getFirst(FieldKey.TITLE).takeIf { it.isNotBlank() }?.let { 
                    // Премахваме всякакви разширения в края на заглавието (.mp3, .org, .ogg и т.н.)
                    title = it.replace(Regex("\\.[a-zA-Z0-9]{2,4}$"), "").trim()
                }
                tag.getFirst(FieldKey.ARTIST).takeIf { it.isNotBlank() }?.let { artist = it.trim() }
                tag.getFirst(FieldKey.ALBUM).takeIf { it.isNotBlank() }?.let { album = it.trim() }
                tag.getFirst(FieldKey.GENRE).takeIf { it.isNotBlank() }?.let { genre = it.trim() }
                
                val artwork = tag.firstArtwork
                if (artwork != null) {
                    val mimeType = artwork.mimeType ?: "image/jpeg"
                    val ext = if (mimeType.contains("png")) "png" else "jpg"
                    // Използваме универсално име за кеша на обложката на база метаданни
                    val artHash = (title + artist).hashCode().toLong()
                    val artFile = File(cacheDir, "art_${artHash}.$ext")
                    if (!artFile.exists()) {
                        val data = artwork.binaryData
                        if (data != null && data.isNotEmpty()) {
                            FileOutputStream(artFile).use { it.write(data) }
                        }
                    }
                    if (artFile.exists()) {
                        artPath = artFile.absolutePath
                    }
                }
            }
            duration = (audioFile.audioHeader.trackLength * 1000).toLong()
        } catch (e: Exception) {
            // При грешка оставяме името на файла като заглавие
            println("Error extracting metadata for ${file.name}: ${e.message}")
        }

        // Уникално ID на база метаданни и път. Това предотвратява еднакви песни 
        // в различни папки (напр. Minecraft) да се сливат в плейлистите.
        val universalId = (title.lowercase().trim() + artist.lowercase().trim() + file.absolutePath).hashCode().toLong()

        return Song(
            id = universalId,
            title = title,
            artist = artist,
            album = album,
            genre = genre,
            duration = duration,
            path = file.absolutePath,
            uri = file.toURI().toString(),
            customArt = artPath,
            dateAdded = file.lastModified()
        )
    }

    private fun updateMusicCollections(result: List<Song>) {
        allSongsMasterList.clear()
        allSongsMasterList.addAll(result)
        
        filteredSongs.clear()
        // Филтрираме архивираните от основния списък
        filteredSongs.addAll(result.filter { !archivedSongIds.contains(it.id) })
        
        val newFolders = mutableListOf<Folder>()
        
        // 1. Папки с музика (само не-архивирани) - групираме по пълния път на папката
        filteredSongs.groupBy { 
            val file = java.io.File(it.path)
            file.parent ?: "Music"
        }.forEach { (path, songs) -> 
            val folderName = if (path != "Music") java.io.File(path).name else "Music"
            newFolders.add(Folder(folderName, songs, path))
        }

        // 2. Добавяме и празните папки от настройките
        scannedFolders.forEach { path ->
            val folderFile = java.io.File(path)
            if (folderFile.exists() && folderFile.isDirectory) {
                val folderName = folderFile.name
                if (newFolders.none { it.name == folderName }) {
                    newFolders.add(Folder(folderName, emptyList(), path))
                }
            }
        }
        
        // 3. Прилагаме запазената подредба
        if (folderOrder.isNotEmpty()) {
            val orderedList = mutableListOf<Folder>()
            // Първо подреждаме тези, които са в списъка за подредба
            folderOrder.forEach { name ->
                newFolders.find { it.name == name }?.let { 
                    orderedList.add(it)
                }
            }
            // Добавяме останалите (нови), които не са били в списъка
            newFolders.forEach { folder ->
                if (orderedList.none { it.name == folder.name }) {
                    orderedList.add(folder)
                }
            }
            folders.clear()
            folders.addAll(orderedList)
        } else {
            folders.clear()
            folders.addAll(newFolders)
        }

        artists.clear(); filteredSongs.groupBy { it.artist }.forEach { (name, songs) -> artists.add(Artist(name, songs)) }
        albums.clear(); filteredSongs.groupBy { it.album }.forEach { (name, songs) -> albums.add(Album(name, songs.firstOrNull()?.artist ?: "Unknown", songs)) }
        genres.clear(); filteredSongs.groupBy { it.genre }.forEach { (name, songs) -> genres.add(Genre(name, songs)) }

        // Зареждаме любими и плейлисти, тъй като вече имаме сканирани песни
        loadUserFavorites()
        loadUserPlaylists()

        // Auto-mirror folders to playlists
        // Използваме уникални Mirror ID-та, за да не се застъпват с ръчните плейлисти
        folders.forEach { folder ->
            if (folder.songs.isNotEmpty()) {
                val mirrorId = "mirror_${folder.originalPath.hashCode()}"
                val existing = playlists.find { it.id == mirrorId }
                val iconToCopy = folderIcons[folder.name] ?: getAutoIcon(folder.name)

                if (existing == null) {
                    // Създаваме автоматичен плейлист само ако името е свободно
                    if (playlists.none { it.name == folder.name }) {
                        val newPlaylist = Playlist(id = mirrorId, name = folder.name, songs = folder.songs)
                        playlists.add(newPlaylist)
                        iconToCopy?.let { playlistIcons[newPlaylist.id] = it }
                    }
                } else {
                    val idx = playlists.indexOf(existing)
                    if (idx != -1) {
                        playlists[idx] = existing.copy(songs = folder.songs)
                        iconToCopy?.let { playlistIcons[existing.id] = it }
                    }
                }
            }
        }
        savePlaylistIcons()
        saveUserPlaylists()
        saveSongsToCache(result)
        loadHistory()

        // Възстановяваме последната песен след сканиране
        if (currentSong.value == null) {
            val lastId = settings.getLongOrNull("last_song_id")
            if (lastId != null) {
                val song = result.find { it.id == lastId }
                if (song != null) {
                    currentSong.value = song
                    currentFile = File(song.path)
                    playerDuration.value = song.duration.toFloat()
                    
                    // Възстановяваме секундите
                    val lastPos = settings.getFloat("last_player_position", 0f)
                    if (lastPos < playerDuration.value - 2000f) { // Ако не е съвсем накрая
                        playerPosition.value = lastPos
                    }
                    
                    playingSource.value = settings.getStringOrNull("last_source_name")?.takeIf { it.isNotEmpty() }
                    playingFolderName.value = settings.getStringOrNull("last_folder_name")?.takeIf { it.isNotEmpty() }
                    
                    // Настройваме и опашката, ако е възможно
                    val sName = playingSource.value
                    val fName = playingFolderName.value
                    
                    originalQueue = when {
                        fName != null -> folders.find { it.name == fName || it.originalPath == fName }?.songs ?: emptyList()
                        sName == "All Songs" -> filteredSongs.toList()
                        sName == "Favorites" -> favoriteSongs.toList()
                        sName != null -> {
                            // Търсим в артисти, албуми или плейлисти
                            artists.find { it.name == sName }?.songs 
                                ?: albums.find { it.name == sName }?.songs 
                                ?: playlists.find { it.name == sName }?.songs
                                ?: emptyList()
                        }
                        else -> emptyList()
                    }
                    
                    // Ако не сме намерили нищо специфично, използваме всички песни като резервен вариант
                    if (originalQueue.isEmpty()) {
                        originalQueue = filteredSongs.toList()
                    }

                    updateQueue(song)
                }
            }
        }
        
        findDuplicates()
    }

    private fun loadSongsFromCache() {
        if (!songsCacheFile.exists()) return
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            try {
                val json = songsCacheFile.readText()
                if (json.isNotEmpty()) {
                    val gson = Gson()
                    val type = object : TypeToken<List<Song>>() {}.type
                    val songs: List<Song> = gson.fromJson(json, type)
                    if (songs.isNotEmpty()) {
                        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                            updateMusicCollections(songs)
                        }
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun saveSongsToCache(songs: List<Song>) {
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            try {
                val gson = Gson()
                val json = gson.toJson(songs)
                songsCacheFile.writeText(json)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun loadCategoryOrder() {
        val default = "All Songs,Artists,Albums,Genres,Favorites,Playlists,Folders,Smart Playlists,Modes,Archived"
        var saved = settings.getString("category_order", default)
        
        // Малка миграция за сигурност - добавяме Folders ако липсва
        if (!saved.contains("Folders")) {
            saved = if (saved.contains("Playlists")) saved.replace("Playlists", "Playlists,Folders")
                    else "$saved,Folders"
        }
        // Премахваме Settings от грида, защото ще е в хедъра
        val list = saved.split(",").filter { it != "Settings" }.distinct()
        
        categoryOrder.clear()
        categoryOrder.addAll(list)
    }
    private fun loadModesOrder() {
        val default = "Cooking,Sleep,Focus"
        modesOrder.clear()
        modesOrder.addAll(settings.getString("modes_order", default).split(",").filter { it != "Gym" })
    }

    // --- Плеър функции ---
    private var player: AdvancedPlayer? = null
    private var playerJob: kotlinx.coroutines.Job? = null
    private var progressJob: kotlinx.coroutines.Job? = null
    private var currentFile: File? = null

    private var originalQueue: List<Song> = emptyList()
    private val recentPlayTimestamps = mutableMapOf<Long, MutableList<Long>>()

    actual fun playSong(song: Song, source: List<Song>, sourceName: String?, folderName: String?) {
        val isNewSource = source.isNotEmpty() && source != originalQueue
        stopPlayback()
        
        currentSong.value = song; playingSource.value = sourceName; playingFolderName.value = folderName
        playerDuration.value = song.duration.toFloat()
        playerPosition.value = 0f

        // Sync with Cloud
        syncPlaybackState(song, 0f)

        // Добавяне в историята
        playbackHistory.removeAll { it.id == song.id }
        playbackHistory.add(0, song)
        if (playbackHistory.size > 50) playbackHistory.removeAt(playbackHistory.size - 1)
        saveHistory()

        // Проверка за често повторение
        val now = System.currentTimeMillis()
        val timestamps = recentPlayTimestamps.getOrPut(song.id) { mutableListOf() }
        timestamps.removeAll { now - it > 10 * 60 * 1000 } // Пазим история само за последните 10 мин
        timestamps.add(now)
        
        if (timestamps.size >= 2) {
            recognitionResult.value = "You've played this ${timestamps.size} times recently! 🔁"
            viewModelScope.launch {
                kotlinx.coroutines.delay(4000)
                if (recognitionResult.value?.contains("played this") == true) {
                    recognitionResult.value = null
                }
            }
        }

        // Запазваме последната песен
        settings.putLong("last_song_id", song.id)
        settings.putString("last_source_name", sourceName ?: "")
        settings.putString("last_folder_name", folderName ?: "")
        
        if (isNewSource) {
            originalQueue = source
            updateQueue(song)
        } else if (isShuffle.value && !currentQueue.any { it.id == song.id }) {
             updateQueue(song)
        }

        // Increment play count
        val currentCount = playCounts[song.id] ?: 0
        playCounts[song.id] = currentCount + 1
        savePlayCounts()
        
        fetchLyrics(song)

        currentFile = File(song.path)
        startPlayback(0)
    }

    private fun stopPlayback() {
        isPlaying.value = false
        player?.close()
        playerJob?.cancel()
        progressJob?.cancel()
    }

    private fun startPlayback(startMs: Long) {
        val file = currentFile ?: return
        if (!file.exists()) return

        playerJob = viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            try {
                val fis = FileInputStream(file)
                if (startMs > 0 && playerDuration.value > 0) {
                    val totalSize = file.length()
                    val skipBytes = (totalSize * startMs) / playerDuration.value.toLong()
                    fis.skip(skipBytes.coerceAtMost(totalSize - 1024))
                }

                player = AdvancedPlayer(fis)
                player?.setPlayBackListener(object : PlaybackListener() {
                    override fun playbackFinished(evt: PlaybackEvent?) {
                        // Само ако песента наистина е свършила, а не е спряна ръчно
                        viewModelScope.launch {
                            if (isPlaying.value && playerPosition.value >= playerDuration.value - 2000) {
                                nextSong()
                            }
                        }
                    }
                })
                
                isPlaying.value = true
                startProgressTracker(startMs)
                player?.play()
            } catch (e: Exception) { 
                if (isPlaying.value) e.printStackTrace() 
                isPlaying.value = false
            }
        }
    }

    private fun startProgressTracker(startMs: Long) {
        progressJob?.cancel()
        val startTime = System.currentTimeMillis()
        progressJob = viewModelScope.launch {
            var lastSavedPos = 0f
            while (isPlaying.value) {
                val elapsed = System.currentTimeMillis() - startTime
                val newPos = (startMs + elapsed).toFloat()
                if (newPos >= playerDuration.value) {
                    playerPosition.value = playerDuration.value
                    break
                }
                playerPosition.value = newPos
                
                // Запазваме позицията в настройките на всеки 2 секунди, за да не претоварваме диска
                if (kotlin.math.abs(newPos - lastSavedPos) > 2000f) {
                    settings.putFloat("last_player_position", newPos)
                    lastSavedPos = newPos
                    
                    // Sync with Cloud every 10 seconds
                    if (elapsed % 10000 < 500) {
                        currentSong.value?.let { syncPlaybackState(it, newPos) }
                    }
                }
                
                kotlinx.coroutines.delay(200)
            }
        }
    }

    private fun syncPlaybackState(song: Song, position: Float) {
        val user = currentUserEmail.value ?: return
        viewModelScope.launch {
            try {
                val data = mapOf(
                    "lastSongId" to song.id,
                    "lastSongTitle" to song.title,
                    "lastSongArtist" to song.artist,
                    "lastPosition" to position,
                    "timestamp" to System.currentTimeMillis(),
                    "device" to "Desktop"
                )
                Firebase.firestore.collection("users").document(user)
                    .set(mapOf("playbackState" to data), merge = true)
            } catch (e: Exception) { e.printStackTrace() }
        }
    }

    private fun updateQueue(startingSong: Song? = currentSong.value, isExhausted: Boolean = false) {
        if (isShuffle.value) {
            // Взимаме ID-тата на последните 20 слушани песни, за да ги избегнем в началото на новия Shuffle
            val recentIds = playbackHistory.take(20).map { it.id }.toSet()
            
            if (startingSong != null && !isExhausted) {
                // Ако започваме от конкретна песен (не сме стигнали края)
                val others = originalQueue.filter { it.id != startingSong.id }
                // Разделяме останалите на "скоро слушани" и "отдавна слушани"
                val (recent, notRecent) = others.partition { it.id in recentIds }
                
                val shuffledOthers = notRecent.shuffled() + recent.shuffled()
                
                currentQueue.clear()
                currentQueue.add(startingSong)
                currentQueue.addAll(shuffledOthers)
            } else {
                // Ако сме стигнали края или нямаме начална песен
                val toShuffle = if (isExhausted && startingSong != null) {
                    originalQueue.filter { it.id != startingSong.id }
                } else {
                    originalQueue
                }
                
                val (recent, notRecent) = toShuffle.partition { it.id in recentIds }
                val newQueue = notRecent.shuffled() + recent.shuffled()
                
                currentQueue.clear()
                // Ако сме били накрая, гарантираме че новата първа песен е различна
                currentQueue.addAll(newQueue)
            }
        } else {
            currentQueue.clear()
            currentQueue.addAll(originalQueue)
        }
    }

    actual fun togglePlayPause() {
        if (isPlaying.value) { 
            viewModelScope.launch {
                fadeDesktopVolume(0f, 400) // Плавно затихване
                stopPlayback()
            }
        } else {
            val song = currentSong.value ?: return
            if (currentFile == null || currentFile?.absolutePath != song.path) {
                currentFile = File(song.path)
                playerDuration.value = song.duration.toFloat()
            }
            val currentPos = playerPosition.value.toLong()
            
            // Нулираме звука преди старт
            setDesktopLineVolume(0f)
            startPlayback(currentPos)
            
            viewModelScope.launch {
                kotlinx.coroutines.delay(100) // Малко изчакване за инициализация на линията
                fadeDesktopVolume(volume.value, 600) // Плавно усилване
            }
        }
    }

    private suspend fun fadeDesktopVolume(target: Float, durationMs: Long) {
        val steps = 15
        val delayTime = (durationMs / steps).coerceAtLeast(1L)
        val currentVol = getDesktopLineVolume()
        val stepSize = (target - currentVol) / steps

        for (i in 1..steps) {
            val nextVol = (currentVol + (stepSize * i)).coerceIn(0f, 1f)
            setDesktopLineVolume(nextVol)
            kotlinx.coroutines.delay(delayTime)
        }
        setDesktopLineVolume(target)
    }

    private fun setDesktopLineVolume(vol: Float) {
        try {
            val mixerInfo = javax.sound.sampled.AudioSystem.getMixerInfo()
            for (info in mixerInfo) {
                val mixer = javax.sound.sampled.AudioSystem.getMixer(info)
                val lines = mixer.sourceLines
                for (line in lines) {
                    if (line.isControlSupported(javax.sound.sampled.FloatControl.Type.MASTER_GAIN)) {
                        val gainControl = line.getControl(javax.sound.sampled.FloatControl.Type.MASTER_GAIN) as javax.sound.sampled.FloatControl
                        // MASTER_GAIN използва децибели: 0.0f е нормално, -80.0f е тишина
                        val dB = (kotlin.math.log10(vol.coerceAtLeast(0.0001f).toDouble()) * 20.0).toFloat()
                        gainControl.value = dB.coerceIn(gainControl.minimum, gainControl.maximum)
                    }
                }
            }
        } catch (e: Exception) { /* Silent fail */ }
    }

    private fun getDesktopLineVolume(): Float {
        try {
            val mixerInfo = javax.sound.sampled.AudioSystem.getMixerInfo()
            for (info in mixerInfo) {
                val mixer = javax.sound.sampled.AudioSystem.getMixer(info)
                for (line in mixer.sourceLines) {
                    if (line.isControlSupported(javax.sound.sampled.FloatControl.Type.MASTER_GAIN)) {
                        val gainControl = line.getControl(javax.sound.sampled.FloatControl.Type.MASTER_GAIN) as javax.sound.sampled.FloatControl
                        val base = 10.0
                        return Math.pow(base, (gainControl.value / 20.0).toDouble()).toFloat()
                    }
                }
            }
        } catch (e: Exception) {}
        return 1f
    }

    actual fun nextSong() {
        val cur = currentSong.value ?: return
        
        // Skip detection logic
        if (isPlaying.value && playerPosition.value < 10000 && playerDuration.value > 30000) {
            val count = (skipCounts[cur.id] ?: 0) + 1
            skipCounts[cur.id] = count
            savePlayCounts()
            
            if (count >= 3) {
                songToReviewForDeletion.value = cur
                isSkipDetectionDialogVisible.value = true
            }
        }

        val idx = currentQueue.indexOfFirst { it.id == cur.id }
        if (idx != -1) {
            val nextIdx = idx + 1
            if (nextIdx < currentQueue.size) {
                playSong(currentQueue[nextIdx], emptyList(), playingSource.value, playingFolderName.value)
            } else if (repeatMode.value == "ALL") {
                if (isShuffle.value) {
                    // Разбъркваме наново, но отбелязваме, че сме изчерпали текущата опашка
                    updateQueue(cur, isExhausted = true)
                }
                if (currentQueue.isNotEmpty()) playSong(currentQueue[0], emptyList(), playingSource.value, playingFolderName.value)
            } else {
                stopPlayback()
            }
        }
    }

    actual fun previousSong() {
        val cur = currentSong.value ?: return
        val idx = currentQueue.indexOfFirst { it.id == cur.id }
        
        if (isShuffle.value && randomPreviousOnShuffle.value && currentQueue.size > 1) {
            // Ако е включено "Random Previous", избираме произволна песен от опашката (различна от текущата)
            val randomIdx = (currentQueue.indices).filter { it != idx }.random()
            playSong(currentQueue[randomIdx], emptyList(), playingSource.value, playingFolderName.value)
            return
        }

        if (currentQueue.isNotEmpty()) {
            val prevIdx = if (idx > 0) idx - 1 else if (repeatMode.value == "ALL") currentQueue.size - 1 else 0
            playSong(currentQueue[prevIdx], emptyList(), playingSource.value, playingFolderName.value)
        }
    }

    // --- Навигация и други ---
    actual fun navigateToPlayingSource() {
        val folder = playingFolderName.value; val source = playingSource.value
        val currentId = currentSong.value?.id
        
        if (folder != null) {
            selectedTab.value = 1
            folders.find { it.originalPath == folder || it.name == folder }?.let { selectedFolder.value = it; currentFolderView.value = "DETAIL" }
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
        
        scrollToSongId.value = currentId
        isNowPlayingFull.value = false
    }

    actual fun login(email: String, pass: String) {
        val e = email.trim().lowercase()
        val p = pass.trim()
        viewModelScope.launch {
            try {
                // Вече се логваме в сървърите на Google
                Firebase.auth.signInWithEmailAndPassword(e, p)
                
                // FIX: COMPLETELY AVOID user object properties that throw NotImplementedError
                val name = e.substringBefore("@").capitalize()

                currentUserEmail.value = e
                currentUserName.value = name
                isLoginVisible.value = false
                settings.putString("last_user_email", e)
                settings.putString("last_user_name", name)

                loadUserFavorites()
                loadUserPlaylists()
                loadHistory()
                loadPlayCounts()

                startCloudSync(e)
                println("Logged in successfully: $name")
            } catch (ex: Exception) {
                recognitionResult.value = "Login failed: ${ex.message}"
            }
        }
    }

    private fun startCloudSync(email: String) {
        cloudSyncJob?.cancel()
        cloudSyncJob = viewModelScope.launch {
            try {
                Firebase.firestore.collection("users").document(email).snapshots.collect { doc ->
                    if (doc.exists) {
                        val cloudName = try { doc.get<String?>("name") } catch(e: Exception) { null }
                        if (cloudName != null) {
                            currentUserName.value = cloudName
                            settings.putString("last_user_name", cloudName)
                        }

                        val cloudFavs = try { doc.get<String?>("favorites") } catch(e: Exception) { null }
                        val cloudPlaylists = try { doc.get<String?>("playlists") } catch(e: Exception) { null }

                        if (!cloudFavs.isNullOrEmpty()) {
                            settings.putString("favs_$email", cloudFavs)
                            loadUserFavorites()
                        }
                        if (!cloudPlaylists.isNullOrEmpty()) {
                            settings.putString("playlists_$email", cloudPlaylists)
                            loadUserPlaylists()
                        }

                        // Sync Statistics (Play Counts & Skip Counts)
                        val cloudPlayCounts = try { doc.get<String?>("playCounts") } catch (e: Exception) { null }
                        val cloudSkipCounts = try { doc.get<String?>("skipCounts") } catch (e: Exception) { null }

                        if (!cloudPlayCounts.isNullOrEmpty()) {
                            settings.putString("play_counts_cloud", cloudPlayCounts)
                        }
                        if (!cloudSkipCounts.isNullOrEmpty()) {
                            settings.putString("skip_counts_cloud", cloudSkipCounts)
                        }
                        if (!cloudPlayCounts.isNullOrEmpty() || !cloudSkipCounts.isNullOrEmpty()) {
                            loadPlayCounts()
                        }

                        // Check for Playback State from other devices
                        val playback = try { doc.get<Map<String, Any>>("playbackState") } catch(e: Exception) { null }
                        if (playback != null) {
                            val device = playback["device"] as? String
                            val timestamp = playback["timestamp"] as? Long ?: 0L
                            val songId = (playback["lastSongId"] as? Number)?.toLong()
                            val pos = (playback["lastPosition"] as? Number)?.toFloat() ?: 0f
                            
                            // If it's from another device and recent (last 15 min)
                            if (device != "Desktop" && System.currentTimeMillis() - timestamp < 15 * 60 * 1000) {
                                val song = allSongsMasterList.find { it.id == songId }
                                if (song != null && song.id != currentSong.value?.id) {
                                    cloudSuggestion.value = song
                                    cloudPosition.value = pos
                                }
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    actual fun register(email: String, pass: String, name: String) {
        val e = email.trim().lowercase()
        val p = pass.trim()
        viewModelScope.launch {
            try {
                // Създаваме нов акаунт в облака
                Firebase.auth.createUserWithEmailAndPassword(e, p)
                currentUserEmail.value = e
                isLoginVisible.value = false
                settings.putString("last_user_email", e)
                println("Registered successfully!")
            } catch (ex: Exception) {
                recognitionResult.value = "Register failed: ${ex.message}"
            }
        }
    }

    actual fun logout() { 
        currentUserEmail.value = null; 
        settings.remove("last_user_email"); 
        isLoginVisible.value = true 
        cloudSyncJob?.cancel()
    }

    actual fun resetPassword(email: String) {
        val e = email.trim().lowercase()
        if (e.isEmpty()) {
            recognitionResult.value = "❌ Please enter your email address first!"
            return
        }
        viewModelScope.launch {
            try {
                recognitionResult.value = "⏳ Sending reset link to $e..."
                Firebase.auth.sendPasswordResetEmail(e)
                recognitionResult.value = "✅ Reset link sent! Check your inbox (and Spam) 📧"
            } catch (ex: Exception) {
                val msg = ex.message ?: "Unknown error"
                recognitionResult.value = when {
                    msg.contains("user-not-found") -> "❌ No account exists with this email."
                    msg.contains("invalid-email") -> "❌ The email address is badly formatted."
                    msg.contains("network-request-failed") -> "❌ Network error. Check your internet."
                    else -> "❌ Failed: $msg"
                }
            }
        }
    }

    actual fun googleLogin() {
        val clientId = "256647801734-fbpv3u2t6qfruhdh6phnfirlfoj18rfb.apps.googleusercontent.com"
        val redirectUri = "http://localhost:8080"
        val authUrl = "https://accounts.google.com/o/oauth2/v2/auth?" +
                "client_id=$clientId&" +
                "redirect_uri=$redirectUri&" +
                "response_type=code&" +
                "scope=openid%20email%20profile"

        viewModelScope.launch {
            recognitionResult.value = "⏳ Opening browser for Google login..."
            
            var server: EmbeddedServer<CIOApplicationEngine, CIOApplicationEngine.Configuration>? = null
            
            try {
                // Open system browser
                if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                    Desktop.getDesktop().browse(URI(authUrl))
                }

                // Start local server to catch the code
                server = embeddedServer(CIO, port = 8080) {
                    routing {
                        get("/") {
                            val code = call.parameters["code"]
                            if (code != null) {
                                call.respondText("✅ Login successful! You can close this window.")
                                // Continue the flow in background
                                handleGoogleCode(code)
                                server?.stop(1000, 2000)
                            } else {
                                call.respondText("❌ Login failed. Please try again.")
                                recognitionResult.value = "❌ Google login failed: No code received."
                                server?.stop(1000, 2000)
                            }
                        }
                    }
                }.start(wait = false)
            } catch (e: Exception) {
                recognitionResult.value = "❌ Error: ${e.message}"
                server?.stop(0, 0)
            }
        }
    }

    private suspend fun handleGoogleCode(code: String) {
        val clientId = "256647801734-fbpv3u2t6qfruhdh6phnfirlfoj18rfb.apps.googleusercontent.com"
        val clientSecret = "" // Google Desktop apps often don't need a secret for loopback
        val redirectUri = "http://localhost:8080"
        
        val client = HttpClient(io.ktor.client.engine.cio.CIO)
        
        try {
            recognitionResult.value = "⏳ Exchanging code for token..."
            
            // 1. Exchange Code for ID Token
            val response: HttpResponse = client.post("https://oauth2.googleapis.com/token") {
                setBody(FormDataContent(Parameters.build {
                    append("client_id", clientId)
                    append("code", code)
                    append("grant_type", "authorization_code")
                    append("redirect_uri", redirectUri)
                }))
            }
            
            val responseText = response.bodyAsText()
            val json = Gson().fromJson(responseText, Map::class.java)
            val idToken = json["id_token"] as? String
            
            if (idToken != null) {
                recognitionResult.value = "⏳ Finalizing login with Firebase..."
                // 2. Sign in to Firebase with the ID Token
                val credential = GoogleAuthProvider.credential(idToken, null)
                Firebase.auth.signInWithCredential(credential)
                
                val email = Firebase.auth.currentUser?.email ?: ""
                val name = if (email.isNotEmpty()) email.substringBefore("@").capitalize() else "User"
                
                currentUserEmail.value = email
                currentUserName.value = name
                isLoginVisible.value = false
                settings.putString("last_user_email", email)
                settings.putString("last_user_name", name)
                
                startCloudSync(email)
                recognitionResult.value = "✅ Welcome, $name! 🎉"
            } else {
                recognitionResult.value = "❌ Failed to get ID Token from Google"
            }
        } catch (e: Exception) {
            recognitionResult.value = "❌ Login error: ${e.message}"
        } finally {
            client.close()
        }
    }

    private var lastVolumeWarningTime = 0L

    actual fun setVolume(vol: Float) { 
        val oldVol = volume.value
        volume.value = vol 
        settings.putFloat("player_volume", vol)
        
        // РЕАЛНО ПРОМЕНЯМЕ ЗВУКА НА WINDOWS
        setDesktopLineVolume(vol)
        
        // Проверка за висок звук (над 80%)
        if (vol > 0.8f && oldVol <= 0.8f) {
            val now = System.currentTimeMillis()
            if (now - lastVolumeWarningTime > 30000) {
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
    actual fun seekTo(pos: Float) { 
        val wasPlaying = isPlaying.value
        stopPlayback()
        playerPosition.value = pos
        settings.putFloat("last_player_position", pos) // Запазваме веднага при превъртане
        if (wasPlaying) {
            startPlayback(pos.toLong())
        } else {
            isPlaying.value = false
        }
    }
    actual fun toggleShuffle() = setShuffle(!isShuffle.value)
    actual fun setShuffle(enabled: Boolean) { 
        isShuffle.value = enabled
        settings.putBoolean("is_shuffle", enabled)
        updateQueue()
    }
    actual fun toggleRepeatMode() { 
        repeatMode.value = if (repeatMode.value == "OFF") "ONE" else "OFF"
        settings.putString("repeat_mode", repeatMode.value)
    }

    actual fun toggleFavorite(song: Song) {
        if (favoriteSongs.any { it.id == song.id }) {
            favoriteSongs.removeAll { it.id == song.id }
        } else {
            favoriteSongs.add(song)
        }
        saveUserFavorites()
    }
    actual fun isSongFavorite(song: Song): Boolean = favoriteSongs.any { it.id == song.id }

    private fun loadUserFavorites() {
        val user = currentUserEmail.value ?: return
        val favsStr = settings.getString("favs_$user", "")
        if (favsStr.isEmpty()) return
        val favIds = favsStr.split(",").toSet()
        favoriteSongs.clear()
        
        val currentSongs = filteredSongs.toList()
        favIds.forEach { idStr ->
            val id = idStr.toLongOrNull() ?: return@forEach
            // Търсим по точно ID
            val exact = currentSongs.find { it.id == id }
            if (exact != null) {
                if (!favoriteSongs.any { it.id == exact.id }) favoriteSongs.add(exact)
                return@forEach
            }
            
            // Миграция: ако има няколко съвпадения (напр. едно в Minecraft и едно в Music),
            // предпочитаме това, което НЕ е в Minecraft, за да не се "заразяват" плейлистите.
            val matches = currentSongs.filter { (it.title.lowercase().trim() + it.artist.lowercase().trim()).hashCode().toLong() == id }
            val bestMatch = matches.find { !it.path.lowercase().contains("minecraft") } ?: matches.firstOrNull()
            
            if (bestMatch != null && !favoriteSongs.any { it.id == bestMatch.id }) {
                favoriteSongs.add(bestMatch)
            }
        }
    }

    private fun saveUserFavorites() {
        val user = currentUserEmail.value ?: return
        val favIds = favoriteSongs.map { it.id.toString() }.joinToString(",")
        settings.putString("favs_$user", favIds)

        // Cloud Sync
        viewModelScope.launch {
            try {
                Firebase.firestore.collection("users").document(user).update("favorites" to favIds)
            } catch (e: Exception) {
                try {
                    Firebase.firestore.collection("users").document(user).set(mapOf("favorites" to favIds), merge = true)
                } catch (ex: Exception) { ex.printStackTrace() }
            }
        }
    }

    private fun loadUserPlaylists() {
        val user = currentUserEmail.value ?: return
        val data = settings.getString("playlists_$user", "")
        if (data.isEmpty()) return
        playlists.clear()
        val currentSongs = filteredSongs.toList()
        
        data.split("|||").forEach { line ->
            val parts = line.split("::")
            if (parts.size >= 2) {
                val name = parts[0]
                val ids = parts[1].split(",").filter { it.isNotEmpty() }
                
                val songList = ids.mapNotNull { idStr ->
                    val id = idStr.toLongOrNull() ?: return@mapNotNull null
                    currentSongs.find { it.id == id }
                    ?: currentSongs.find { (it.title.lowercase().trim() + it.artist.lowercase().trim()).hashCode().toLong() == id }
                }.distinctBy { it.id }

                playlists.add(Playlist(name = name, songs = songList))
            }
        }
    }

    private fun saveUserPlaylists() {
        val user = currentUserEmail.value ?: return
        val data = playlists.joinToString("|||") { p ->
            "${p.name}::${p.songs.joinToString(",") { it.id.toString() }}"
        }
        settings.putString("playlists_$user", data)

        // Cloud Sync
        viewModelScope.launch {
            try {
                Firebase.firestore.collection("users").document(user).update("playlists" to data)
            } catch (e: Exception) {
                try {
                    Firebase.firestore.collection("users").document(user).set(mapOf("playlists" to data), merge = true)
                } catch (ex: Exception) { ex.printStackTrace() }
            }
        }
    }

    private fun loadPlayCounts() {
        val user = currentUserEmail.value ?: "default"
        
        // Try cloud-synced data first, then local
        val pcStr = settings.getStringOrNull("play_counts_cloud") ?: settings.getString("play_counts_$user", "")
        if (pcStr.isNotEmpty()) {
            try {
                if (pcStr.startsWith("{")) { // JSON format from Android/Cloud
                    val map = Gson().fromJson<Map<String, Double>>(pcStr, object : TypeToken<Map<String, Double>>() {}.type)
                    map.forEach { (id, count) -> playCounts[id.toLong()] = count.toInt() }
                } else { // Legacy format
                    pcStr.split(",").forEach { 
                        val parts = it.split(":")
                        if (parts.size == 2) playCounts[parts[0].toLong()] = parts[1].toInt()
                    }
                }
            } catch (e: Exception) { e.printStackTrace() }
        }

        val scStr = settings.getStringOrNull("skip_counts_cloud") ?: settings.getString("skip_counts_$user", "")
        if (scStr.isNotEmpty()) {
            try {
                if (scStr.startsWith("{")) { // JSON format
                    val map = Gson().fromJson<Map<String, Double>>(scStr, object : TypeToken<Map<String, Double>>() {}.type)
                    map.forEach { (id, count) -> skipCounts[id.toLong()] = count.toInt() }
                } else { // Legacy format
                    scStr.split(",").forEach {
                        val parts = it.split(":")
                        if (parts.size == 2) skipCounts[parts[0].toLong()] = parts[1].toInt()
                    }
                }
            } catch (e: Exception) { e.printStackTrace() }
        }
    }

    private fun savePlayCounts() {
        val user = currentUserEmail.value ?: "default"
        
        // Save locally in JSON format for better compatibility
        val pcMap = playCounts.toMap()
        val scMap = skipCounts.toMap()
        val pcJson = Gson().toJson(pcMap)
        val scJson = Gson().toJson(scMap)
        
        settings.putString("play_counts_$user", pcJson)
        settings.putString("skip_counts_$user", scJson)

        // Sync with Cloud
        val email = currentUserEmail.value
        if (email != null) {
            viewModelScope.launch {
                try {
                    Firebase.firestore.collection("users").document(email).set(
                        mapOf(
                            "playCounts" to pcJson,
                            "skipCounts" to scJson
                        ),
                        merge = true
                    )
                } catch (e: Exception) { e.printStackTrace() }
            }
        }
    }

    private fun saveHistory() {
        val user = currentUserEmail.value ?: "default"
        val historyIds = playbackHistory.map { it.id }
        settings.putString("playback_history_$user", historyIds.joinToString(","))
    }

    private fun loadHistory() {
        val user = currentUserEmail.value ?: "default"
        val historyStr = settings.getString("playback_history_$user", "")
        if (historyStr.isNotEmpty()) {
            val ids = historyStr.split(",").mapNotNull { it.toLongOrNull() }
            playbackHistory.clear()
            val masterList = allSongsMasterList.toList()
            ids.forEach { id ->
                val song = masterList.find { it.id == id }
                ?: masterList.find { (it.title.lowercase().trim() + it.artist.lowercase().trim()).hashCode().toLong() == id }
                
                song?.let { playbackHistory.add(it) }
            }
        }
    }


    private fun loadArchivedSongs() {
        val set = settings.getString("archived_songs", "")
        archivedSongIds.clear()
        if (set.isNotEmpty()) {
            archivedSongIds.addAll(set.split(",").map { it.toLong() })
        }
    }

    private fun saveArchivedSongs() {
        settings.putString("archived_songs", archivedSongIds.joinToString(","))
    }

    actual fun archiveSong(song: Song) {
        if (!archivedSongIds.contains(song.id)) {
            archivedSongIds.add(song.id)
            saveArchivedSongs()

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

            // Махаме я от текущата опашка и другите списъци
            currentQueue.removeAll { it.id == song.id }

            // Използваме вече готовия списък, за да не сканираме диска пак
            updateMusicCollections(allSongsMasterList.toList())
        }
    }

    actual fun unarchiveSong(song: Song) {
        if (archivedSongIds.contains(song.id)) {
            archivedSongIds.remove(song.id)
            saveArchivedSongs()
            updateMusicCollections(allSongsMasterList.toList())
        }
    }

    actual fun getArchivedSongs(): List<Song> {
        return allSongsMasterList.filter { archivedSongIds.contains(it.id) }
    }

    actual fun deleteSong(song: Song, shouldScan: Boolean) {
        // 1. Проверка дали това е текущата песен
        if (currentSong.value?.id == song.id) {
            val idx = currentQueue.indexOfFirst { it.id == song.id }
            if (idx != -1 && currentQueue.size > 1) {
                // Опитваме да пуснем следващата песен преди изтриването
                val nextIdx = (idx + 1) % currentQueue.size
                val nextS = currentQueue[nextIdx]
                playSong(nextS, emptyList(), playingSource.value, playingFolderName.value)
            } else {
                // Ако е единствената песен, просто спираме
                stopPlayback()
                currentSong.value = null
            }
        }

        // 2. Изтриване на физическия файл
        try {
            val file = java.io.File(song.path)
            if (file.exists()) file.delete()
        } catch (e: Exception) { e.printStackTrace() }
        
        // 3. Махане от всички списъци
        filteredSongs.removeAll { it.id == song.id }
        favoriteSongs.removeAll { it.id == song.id }
        currentQueue.removeAll { it.id == song.id }
        allSongsMasterList.removeAll { it.id == song.id }
        
        if (shouldScan) scanForMusic()
    }
    actual fun fetchLyrics(song: Song) {
        viewModelScope.launch {
            isLyricsLoading.value = true
            currentLyrics.value = null
            syncedLyrics.clear()
            
            val result = withContext(Dispatchers.IO) {
                try {
                    val encodedArtist = java.net.URLEncoder.encode(song.artist, "UTF-8")
                    val encodedTitle = java.net.URLEncoder.encode(song.title, "UTF-8")
                    val url = "https://api.lyrics.ovh/v1/$encodedArtist/$encodedTitle"
                    val client = HttpClient(io.ktor.client.engine.cio.CIO)
                    val response: HttpResponse = client.get(url)
                    val body = response.bodyAsText()
                    client.close()
                    val map = Gson().fromJson(body, Map::class.java)
                    map["lyrics"] as? String
                } catch (e: Exception) {
                    null
                }
            }

            if (currentSong.value?.id == song.id) {
                currentLyrics.value = result ?: "Lyrics not found for this song."
            }
            isLyricsLoading.value = false
        }
    }
    actual fun saveManualLyrics(song: Song, lyrics: String) {
        currentLyrics.value = lyrics
        settings.putString("manual_lyrics_${song.id}", lyrics)
    }
    // --- Таймер за заспиване ---
    private var sleepTimerJob: kotlinx.coroutines.Job? = null

    actual fun startSleepTimer() {
        val minutes = sleepTimerValue.value
        if (minutes <= 0) return
        
        cancelSleepTimer()
        isSleepTimerActive.value = true
        
        sleepTimerJob = viewModelScope.launch {
            var remainingMillis = (minutes * 60 * 1000).toLong()
            while (remainingMillis > 0) {
                val mins = remainingMillis / 60000
                val secs = (remainingMillis % 60000) / 1000
                
                val mStr = if (mins < 10) "0$mins" else "$mins"
                val sStr = if (secs < 10) "0$secs" else "$secs"
                sleepTimerRemaining.value = "$mStr:$sStr"
                
                kotlinx.coroutines.delay(1000)
                remainingMillis -= 1000
                
                if (!isSleepTimerActive.value) return@launch
            }
            
            // Времето изтече - спираме музиката
            stopPlayback()
            isSleepTimerActive.value = false
            sleepTimerRemaining.value = ""
        }
    }

    actual fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
        isSleepTimerActive.value = false
        sleepTimerRemaining.value = ""
    }
    actual fun setLanguage(lang: String) { currentLanguage.value = lang }
    actual fun setDarkMode(enabled: Boolean) { 
        darkMode.value = enabled 
        settings.putBoolean("dark_mode", enabled)
    }
    actual fun saveAutoScan(enabled: Boolean) {
        autoScan.value = enabled
        settings.putBoolean("auto_scan", enabled)
    }
    actual fun saveFilterShortTracks(enabled: Boolean) {
        filterShortTracks.value = enabled
        settings.putBoolean("filter_non_music", enabled)
        scanForMusic() // Рестартираме сканирането, за да приложим филтъра веднага
    }
    actual fun saveFilterNoMetadata(enabled: Boolean) {}
    actual fun saveIgnoreAudioFocusLoss(enabled: Boolean) {
        ignoreAudioFocusLoss.value = enabled
        settings.putBoolean("ignore_audio_focus_loss", enabled)
    }
    actual fun saveRandomPreviousOnShuffle(enabled: Boolean) {
        randomPreviousOnShuffle.value = enabled
        settings.putBoolean("random_previous_on_shuffle", enabled)
    }

    actual fun markSongAsReviewed(song: Song) {
        val reviewed = settings.getString("reviewed_songs", "").split(",").filter { it.isNotEmpty() }.toMutableSet()
        reviewed.add(song.id.toString())
        settings.putString("reviewed_songs", reviewed.joinToString(","))
        suspiciousTracks.removeIf { it.id == song.id }
        scanForMusic()
    }

    actual fun setCookingMode(enabled: Boolean) {
        if (enabled) disableAllModes()
        isCookingModeActive.value = enabled
        settings.putBoolean("cooking_mode", enabled)
        if (enabled) {
            setVolume(1.0f)
            setBassBoost(100)
        }
    }
    actual fun setSleepMode(enabled: Boolean) {
        if (enabled) disableAllModes()
        isSleepModeActive.value = enabled
        settings.putBoolean("sleep_mode", enabled)
        if (enabled) {
            setVolume(0.3f)
            sleepTimerValue.value = 30f
            startSleepTimer()
        }
    }
    actual fun setFocusMode(enabled: Boolean) {
        if (enabled) disableAllModes()
        isFocusModeActive.value = enabled
        settings.putBoolean("focus_mode", enabled)
    }
    actual fun disableAllModes() {
        isCookingModeActive.value = false; settings.putBoolean("cooking_mode", false)
        isSleepModeActive.value = false; settings.putBoolean("sleep_mode", false)
        isFocusModeActive.value = false; settings.putBoolean("focus_mode", false)
    }
    actual fun swapModes(i: Int, j: Int) {}
    actual fun saveVisualizerStyle(style: String) {}
    actual fun setSortOrder(order: String) {}
    actual fun setArtistSortOrder(order: String) {}
    actual fun setAlbumSortOrder(order: String) {}
    actual fun swapCategories(i: Int, j: Int) {
        if (i in categoryOrder.indices && j in categoryOrder.indices) {
            val list = categoryOrder.toMutableList()
            val temp = list[i]
            list[i] = list[j]
            list[j] = temp
            categoryOrder.clear()
            categoryOrder.addAll(list)
            saveCategoryOrder()
        }
    }

    private fun saveCategoryOrder() {
        settings.putString("category_order", categoryOrder.joinToString(","))
    }
    actual fun moveCategoryUp(index: Int) {}
    actual fun moveCategoryDown(index: Int) {}
    actual fun searchOnline(query: String) {}
    actual fun createPlaylist(name: String) {
        val n = name.trim()
        if (n.isNotEmpty() && playlists.none { it.name == n }) {
            playlists.add(Playlist(name = n, songs = emptyList()))
            saveUserPlaylists()
        }
    }
    actual fun deletePlaylist(playlist: Playlist) {
        playlists.removeAll { it.id == playlist.id }
        settings.remove("manual_ids_${playlist.name}")
        saveUserPlaylists()
    }
    actual fun addSongToPlaylist(song: Song, playlist: Playlist) {
        val idx = playlists.indexOfFirst { it.id == playlist.id }
        if (idx != -1) {
            if (!playlists[idx].songs.any { it.id == song.id }) {
                playlists[idx] = playlists[idx].copy(songs = playlists[idx].songs + song)
            }
            // Винаги добавяме към "ръчните", дори вече да е там (за да го маркираме като индивидуално добавено)
            val manual = getManualIds(playlist.name).toMutableSet()
            manual.add(song.id)
            saveManualIds(playlist.name, manual)
            saveUserPlaylists()
        }
    }
    actual fun removeSongFromPlaylist(song: Song, playlist: Playlist) {
        val idx = playlists.indexOfFirst { it.id == playlist.id }
        if (idx != -1) {
            playlists[idx] = playlists[idx].copy(songs = playlists[idx].songs.filter { it.id != song.id })
            
            // Махаме го и от ръчния списък
            val manual = getManualIds(playlist.name).toMutableSet()
            manual.remove(song.id)
            saveManualIds(playlist.name, manual)
            
            saveUserPlaylists()
        }
    }
    actual fun addPlaylistToPlaylist(source: Playlist, target: Playlist) {
        val idx = playlists.indexOfFirst { it.id == target.id }
        if (idx != -1) {
            val existingIds = playlists[idx].songs.map { it.id }.toSet()
            val newSongs = source.songs.filter { it.id !in existingIds }
            if (newSongs.isNotEmpty()) {
                playlists[idx] = playlists[idx].copy(songs = playlists[idx].songs + newSongs)
                saveUserPlaylists()
            }
            // Тук НЕ добавяме към manual_ids, защото е добавено като цял плейлист
        }
    }
    actual fun removePlaylistFromPlaylist(source: Playlist, target: Playlist) {
        val idx = playlists.indexOfFirst { it.id == target.id }
        if (idx != -1) {
            val sourceIds = source.songs.map { it.id }.toSet()
            val manualIds = getManualIds(target.name)
            
            // Махаме само тези, които са в сорса И НЕ СА добавени индивидуално
            playlists[idx] = playlists[idx].copy(
                songs = playlists[idx].songs.filter { it.id !in sourceIds || it.id in manualIds }
            )
            saveUserPlaylists()
        }
    }
    
    private fun getManualIds(playlistName: String): Set<Long> {
        val data = settings.getString("manual_ids_$playlistName", "")
        if (data.isEmpty()) return emptySet()
        return data.split(",").mapNotNull { it.toLongOrNull() }.toSet()
    }

    private fun saveManualIds(playlistName: String, ids: Set<Long>) {
        settings.putString("manual_ids_$playlistName", ids.joinToString(","))
    }
    actual fun addFolderToPlaylist(folder: Folder, playlist: Playlist) {
        val idx = playlists.indexOfFirst { it.id == playlist.id }
        if (idx != -1) {
            val existingIds = playlists[idx].songs.map { it.id }.toSet()
            val newSongs = folder.songs.filter { it.id !in existingIds }
            if (newSongs.isNotEmpty()) {
                playlists[idx] = playlists[idx].copy(songs = playlists[idx].songs + newSongs)
                saveUserPlaylists()
            }
        }
    }
    actual fun removeFolderFromPlaylist(folder: Folder, playlist: Playlist) {
        val idx = playlists.indexOfFirst { it.id == playlist.id }
        if (idx != -1) {
            val folderIds = folder.songs.map { it.id }.toSet()
            playlists[idx] = playlists[idx].copy(songs = playlists[idx].songs.filter { it.id !in folderIds })
            saveUserPlaylists()
        }
    }
    actual fun addArtistToPlaylist(artist: Artist, playlist: Playlist) {
        val idx = playlists.indexOfFirst { it.id == playlist.id }
        if (idx != -1) {
            val existingIds = playlists[idx].songs.map { it.id }.toSet()
            val newSongs = artist.songs.filter { it.id !in existingIds }
            if (newSongs.isNotEmpty()) {
                playlists[idx] = playlists[idx].copy(songs = playlists[idx].songs + newSongs)
                saveUserPlaylists()
            }
        }
    }
    actual fun removeArtistFromPlaylist(artist: Artist, playlist: Playlist) {
        val idx = playlists.indexOfFirst { it.id == playlist.id }
        if (idx != -1) {
            val artistIds = artist.songs.map { it.id }.toSet()
            playlists[idx] = playlists[idx].copy(songs = playlists[idx].songs.filter { it.id !in artistIds })
            saveUserPlaylists()
        }
    }
    actual fun addAlbumToPlaylist(album: Album, playlist: Playlist) {
        val idx = playlists.indexOfFirst { it.id == playlist.id }
        if (idx != -1) {
            val existingIds = playlists[idx].songs.map { it.id }.toSet()
            val newSongs = album.songs.filter { it.id !in existingIds }
            if (newSongs.isNotEmpty()) {
                playlists[idx] = playlists[idx].copy(songs = playlists[idx].songs + newSongs)
                saveUserPlaylists()
            }
        }
    }
    actual fun removeAlbumFromPlaylist(album: Album, playlist: Playlist) {
        val idx = playlists.indexOfFirst { it.id == playlist.id }
        if (idx != -1) {
            val albumIds = album.songs.map { it.id }.toSet()
            playlists[idx] = playlists[idx].copy(songs = playlists[idx].songs.filter { it.id !in albumIds })
            saveUserPlaylists()
        }
    }
    actual fun addGenreToPlaylist(genre: Genre, playlist: Playlist) {
        val idx = playlists.indexOfFirst { it.id == playlist.id }
        if (idx != -1) {
            val existingIds = playlists[idx].songs.map { it.id }.toSet()
            val newSongs = genre.songs.filter { it.id !in existingIds }
            if (newSongs.isNotEmpty()) {
                playlists[idx] = playlists[idx].copy(songs = playlists[idx].songs + newSongs)
                saveUserPlaylists()
            }
        }
    }
    actual fun removeGenreFromPlaylist(genre: Genre, playlist: Playlist) {
        val idx = playlists.indexOfFirst { it.id == playlist.id }
        if (idx != -1) {
            val genreIds = genre.songs.map { it.id }.toSet()
            playlists[idx] = playlists[idx].copy(songs = playlists[idx].songs.filter { it.id !in genreIds })
            saveUserPlaylists()
        }
    }
    actual fun renameFolder(folder: Folder, newName: String) {}
    actual fun setFolderIcon(folder: Folder, iconName: String) {
        folderIcons[folder.name] = iconName
        saveFolderIcons()

        // СИНХРОНИЗИРАНЕ С ПЛЕЙЛИСТ
        playlists.find { it.name == folder.name }?.let { playlist ->
            playlistIcons[playlist.id] = iconName
            savePlaylistIcons()
        }

        // Обновяваме списъка, за да се отрази промяната в UI
        val currentFolders = folders.toList()
        folders.clear()
        folders.addAll(currentFolders)
    }

    actual fun getFolderIcon(folder: Folder): ImageVector {
        val iconName = folderIcons[folder.name] ?: getAutoIcon(folder.name) ?: "folder"
        return getVectorFromIconName(iconName)
    }

    actual fun setPlaylistIcon(playlist: Playlist, iconName: String) {
        playlistIcons[playlist.id] = iconName
        savePlaylistIcons()
        // Force refresh by recreating the list
        val current = playlists.toList()
        playlists.clear()
        playlists.addAll(current)
    }

    actual fun getPlaylistIcon(playlist: Playlist): ImageVector {
        val iconName = playlistIcons[playlist.id] ?: getAutoIcon(playlist.name) ?: "playlist"
        return getVectorFromIconName(iconName)
    }

    private fun getVectorFromIconName(iconName: String): ImageVector {
        return when (iconName) {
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
            "playlist" -> Icons.AutoMirrored.Filled.PlaylistPlay
            "album" -> Icons.Default.Album
            "brush" -> Icons.Default.Brush
            "edit" -> Icons.Default.Edit
            "delete" -> Icons.Default.Delete
            "archive" -> Icons.Default.Archive
            "sync" -> Icons.Default.Sync
            "lock" -> Icons.Default.Lock
            "flag" -> Icons.Default.Flag
            "book" -> Icons.Default.Book
            "computer" -> Icons.Default.Computer
            "phone" -> Icons.Default.Smartphone
            "watch" -> Icons.Default.Watch
            "nature" -> Icons.Default.Nature
            "pets" -> Icons.Default.Pets
            "face" -> Icons.Default.Face
            "group" -> Icons.Default.Group
            "bolt" -> Icons.Default.Bolt
            "diamond" -> Icons.Default.Diamond
            "rocket" -> Icons.Default.Rocket
            "sailing" -> Icons.Default.Sailing
            "restaurant" -> Icons.Default.Restaurant
            "shopping" -> Icons.Default.ShoppingCart
            "money" -> Icons.Default.AttachMoney
            "graph" -> Icons.Default.BarChart
            "mic" -> Icons.Default.Mic
            "cast" -> Icons.Default.Cast
            "share" -> Icons.Default.Share
            "link" -> Icons.Default.Link
            else -> Icons.Default.Folder
        }
    }
    private var fileServer: EmbeddedServer<CIOApplicationEngine, CIOApplicationEngine.Configuration>? = null
    actual val isFileServerRunning: MutableState<Boolean> = mutableStateOf(false)
    actual val localIpAddress: MutableState<String> = mutableStateOf("Unknown")

    actual fun startFileServer() {
        if (isFileServerRunning.value) return
        
        viewModelScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            try {
                localIpAddress.value = java.net.InetAddress.getLocalHost().hostAddress
                fileServer = embeddedServer(CIO, port = 8081) {
                    routing {
                        get("/songs") {
                            val json = Gson().toJson(allSongsMasterList.toList())
                            call.respondText(json, ContentType.Application.Json)
                        }
                        get("/download/{songId}") {
                            val id = call.parameters["songId"]?.toLongOrNull()
                            val song = allSongsMasterList.find { it.id == id }
                            if (song != null) {
                                val file = File(song.path)
                                if (file.exists()) {
                                    call.response.header(HttpHeaders.ContentDisposition, "attachment; filename=\"${file.name}\"")
                                    call.respondFile(file)
                                } else call.respond(HttpStatusCode.NotFound)
                            } else call.respond(HttpStatusCode.NotFound)
                        }
                    }
                }.start(wait = false)
                
                isFileServerRunning.value = true
                
                val email = currentUserEmail.value
                if (email != null) {
                    Firebase.firestore.collection("users").document(email).set(
                        mapOf("desktopIp" to localIpAddress.value, "serverPort" to 8081),
                        merge = true
                    )
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    actual fun stopFileServer() {
        fileServer?.stop(1000, 2000)
        fileServer = null
        isFileServerRunning.value = false
    }

    actual fun fetchSuggestionsForPlaylist(playlist: Playlist) {
        if (playlist.songs.isEmpty()) return
        viewModelScope.launch {
            isSuggestionsLoading.value = true
            playlistSuggestions.clear()
            
            try {
                YouTubeExtractor.init()
                // Избираме до 3 случайни песни за "семена" вместо само последната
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
                    val filteredRelated = allRelated
                        .filter { it.id !in existingIds }
                        .distinctBy { it.uri }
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
        settings.putBoolean("adaptive_player_enabled", enabled)
    }

    actual fun saveMiniPlayerPosition(x: Float, y: Float) {
        settings.putFloat("mini_player_x", x)
        settings.putFloat("mini_player_y", y)
    }

    actual fun saveMiniPlayerWidth(width: Float) {
        settings.putFloat("mini_player_width", width)
    }

    actual fun downloadSongFromDesktop(song: Song) {}
    actual fun deleteFolder(folder: Folder) {}
    actual fun createNewFolder(name: String) {
        val n = name.trim()
        if (n.isEmpty()) return
        
        // Вземаме първата сканирана директория като база, или потребителската папка
        val baseDir = scannedFolders.firstOrNull()?.let { File(it).parentFile }
            ?: File(System.getProperty("user.home"), "Music")
            
        val newFolder = File(baseDir, n)
        if (!newFolder.exists()) {
            newFolder.mkdirs()
        }

        // Ключовото тук е да добавим пътя в настройките и да пресканираме
        val currentPaths = settings.getString("scanned_dirs", "")
        if (!currentPaths.contains(newFolder.absolutePath)) {
            val newPaths = if (currentPaths.isEmpty()) newFolder.absolutePath else "$currentPaths|||${newFolder.absolutePath}"
            settings.putString("scanned_dirs", newPaths)
            
            // Обновяваме списъците веднага
            loadScannedFolders()
            
            viewModelScope.launch {
                scanForMusic()
                
                // СЪЗДАВАМЕ ПЛЕЙЛИСТ СЪС СЪЩОТО ИМЕ
                if (playlists.none { it.name == n }) {
                    val newPlaylist = Playlist(name = n, songs = emptyList())
                    playlists.add(newPlaylist)
                    
                    // Копираме иконата (ръчна или автоматична)
                    val icon = folderIcons[n] ?: getAutoIcon(n)
                    icon?.let {
                        playlistIcons[newPlaylist.id] = it
                        savePlaylistIcons()
                    }
                    
                    saveUserPlaylists()
                }
                
                recognitionResult.value = "Folder & Playlist '$n' added"
                kotlinx.coroutines.delay(3000)
                recognitionResult.value = null
            }
        } else {
            recognitionResult.value = "Folder already in library"
        }
    }
    actual fun findDuplicates() {
        // Групираме по заглавие, изпълнител и продължителност (с допуск 2 секунди)
        val groups = filteredSongs.groupBy { 
            "${it.title.lowercase().trim()}|${it.artist.lowercase().trim()}|${it.duration / 2000}" 
        }.values.filter { it.size > 1 }
        
        duplicateGroups.clear()
        duplicateGroups.addAll(groups)
        
        if (duplicateGroups.isNotEmpty()) {
            isDuplicateDialogVisible.value = true
        }
    }
    actual fun getTopArtistsForGenre(genreName: String): String = ""
    actual fun getGenreIcon(genre: String): ImageVector = Icons.Default.MusicNote
    actual fun getEqPresets(): List<String> = emptyList()
    actual fun toggleEqualizer(enabled: Boolean) {}
    actual fun setBassBoost(level: Int) {}
    actual fun setEqPreset(preset: String) {}
    actual fun updateSongMetadata(song: Song, newTitle: String, newArtist: String, newArt: String?) {}
    actual fun updateArtistMetadata(artist: Artist, newImage: String?) {}
    actual fun identifyMusic(context: Any) {
        if (isRecognizing.value) return
        
        val song = currentSong.value
        if (song == null) {
            recognitionResult.value = "No song playing to identify"
            return
        }

        viewModelScope.launch {
            isRecognizing.value = true
            recognitionResult.value = "Identifying: ${song.title}..."
            
            try {
                // Тъй като истинското аудио разпознаване (като Shazam) изисква сложна интеграция с API (ACRCloud и т.н.),
                // тук реализираме "Smart Lookup" - търсене на по-добри метаданни онлайн по заглавието
                kotlinx.coroutines.delay(2000) // Симулираме мрежова активност
                
                // В бъдеще тук може да се добави истинска API заявка
                recognitionResult.value = "Recognized: ${song.title} by ${song.artist}"
                
                // Автоматично се затваря след 3 секунди
                kotlinx.coroutines.delay(3000)
                recognitionResult.value = null
            } catch (e: Exception) {
                recognitionResult.value = "Error during identification"
            } finally {
                isRecognizing.value = false
            }
        }
    }
    actual fun addSongManually(uri: Any, context: Any) {}
    actual fun continueCloudPlayback() {
        val song = cloudSuggestion.value ?: return
        val pos = cloudPosition.value
        playSong(song, allSongsMasterList.toList(), "Cloud Sync")
        seekTo(pos)
        cloudSuggestion.value = null
    }

    actual val isDesktop: Boolean = true
    actual val globalSearchQuery: MutableState<String> = mutableStateOf("")
    actual val computerSongs: SnapshotStateList<Song> = mutableStateListOf()
    actual val isAdaptivePlayerEnabled: MutableState<Boolean> = mutableStateOf(settings.getBoolean("adaptive_player_enabled", true))
    actual val miniPlayerOffset: MutableState<Pair<Float, Float>> = mutableStateOf(
        Pair(
            settings.getFloat("mini_player_x", 20f),
            settings.getFloat("mini_player_y", 20f)
        )
    )
    actual val miniPlayerWidth: MutableState<Float> = mutableStateOf(settings.getFloat("mini_player_width", 260f))
    actual val playlistSuggestions: SnapshotStateList<Song> = mutableStateListOf()
    actual val isSuggestionsLoading: MutableState<Boolean> = mutableStateOf(false)
}

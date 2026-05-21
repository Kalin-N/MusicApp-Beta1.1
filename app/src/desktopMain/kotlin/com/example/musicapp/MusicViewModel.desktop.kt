package com.example.musicapp

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch

actual class MusicViewModel : ViewModel() {
    actual val currentSong: MutableState<Song?> = mutableStateOf(null)
    actual val isPlaying: MutableState<Boolean> = mutableStateOf(false)
    actual val playerPosition: MutableState<Float> = mutableFloatStateOf(0f)
    actual val playerDuration: MutableState<Float> = mutableFloatStateOf(0f)
    actual val isShuffle: MutableState<Boolean> = mutableStateOf(false)
    actual val repeatMode: MutableState<String> = mutableStateOf("OFF")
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
    actual val categoryOrder: SnapshotStateList<String> = mutableStateListOf("All Songs", "Artists", "Albums", "Genres", "Favorites", "Playlists", "Smart Playlists", "Online Search")
    actual val currentLibraryView: MutableState<String> = mutableStateOf("CATEGORIES")
    actual val currentFolderView: MutableState<String> = mutableStateOf("LIST")
    actual val darkMode: MutableState<Boolean> = mutableStateOf(true)
    actual val isOnlineSearching: MutableState<Boolean> = mutableStateOf(false)
    actual val onlineSongs: SnapshotStateList<Song> = mutableStateListOf()
    actual val selectedGenreFilter: MutableState<String?> = mutableStateOf(null)
    actual val isSortDialogVisible: MutableState<Boolean> = mutableStateOf(false)
    actual val isArtistSortDialogVisible: MutableState<Boolean> = mutableStateOf(false)
    actual val isEqDialogVisible: MutableState<Boolean> = mutableStateOf(false)
    actual val isEqualizerEnabled: MutableState<Boolean> = mutableStateOf(false)
    actual val bassBoostLevel: MutableState<Int> = mutableStateOf(0)
    actual val selectedPreset: MutableState<String> = mutableStateOf("Normal")
    actual val isSleepTimerActive: MutableState<Boolean> = mutableStateOf(false)
    actual val isSleepTimerDialogVisible: MutableState<Boolean> = mutableStateOf(false)
    actual val sleepTimerRemaining: MutableState<String> = mutableStateOf("")
    actual val sleepTimerValue: MutableState<Float> = mutableFloatStateOf(0f)
    actual val isDuplicateDialogVisible: MutableState<Boolean> = mutableStateOf(false)
    actual val duplicateGroups: SnapshotStateList<List<Song>> = mutableStateListOf()
    actual val eqPresets: SnapshotStateList<String> = mutableStateListOf()
    actual val isFilterDialogVisible: MutableState<Boolean> = mutableStateOf(false)
    actual val isReviewDialogVisible: MutableState<Boolean> = mutableStateOf(false)
    actual val isShareDialogVisible: MutableState<Boolean> = mutableStateOf(false)
    actual val songToShare: MutableState<Song?> = mutableStateOf(null)
    actual val isRecognizing: MutableState<Boolean> = mutableStateOf(false)
    actual val recognitionResult: MutableState<String?> = mutableStateOf(null)
    actual val selectedFolder: MutableState<Folder?> = mutableStateOf(null)
    actual val selectedArtist: MutableState<Artist?> = mutableStateOf(null)
    actual val selectedAlbum: MutableState<Album?> = mutableStateOf(null)
    actual val selectedGenreObject: MutableState<Genre?> = mutableStateOf(null)
    actual val selectedPlaylist: MutableState<Playlist?> = mutableStateOf(null)
    actual val selectedSmartPlaylist: MutableState<Playlist?> = mutableStateOf(null)
    actual val smartPlaylists: SnapshotStateList<Playlist> = mutableStateListOf()
    actual val potentialMusic: SnapshotStateList<Song> = mutableStateListOf()
    actual val autoScan: MutableState<Boolean> = mutableStateOf(true)
    actual val filterShortTracks: MutableState<Boolean> = mutableStateOf(false)
    actual val filterNoMetadata: MutableState<Boolean> = mutableStateOf(false)
    actual val currentLanguage: MutableState<String> = mutableStateOf("English")
    actual val currentSortOrder: MutableState<String> = mutableStateOf("Title")
    actual val artistSortOrder: MutableState<String> = mutableStateOf("Name")
    actual val isLoginVisible: MutableState<Boolean> = mutableStateOf(false)
    actual val currentUserEmail: MutableState<String?> = mutableStateOf(null)
    actual val currentUserName: MutableState<String?> = mutableStateOf(null)
    actual val isLanguageDialogVisible: MutableState<Boolean> = mutableStateOf(false)

    actual fun scanForMusic() {}
    actual fun playSong(song: Song, source: List<Song>, sourceName: String?, folderName: String?) {
        currentSong.value = song
        isPlaying.value = true
    }
    actual fun togglePlayPause() { isPlaying.value = !isPlaying.value }
    actual fun nextSong() {}
    actual fun previousSong() {}
    actual fun seekTo(pos: Float) { playerPosition.value = pos }
    actual fun toggleShuffle() { isShuffle.value = !isShuffle.value }
    actual fun setShuffle(enabled: Boolean) { isShuffle.value = enabled }
    actual fun toggleRepeatMode() {}
    actual fun searchOnline(query: String) {
        if (query.isBlank()) return
        viewModelScope.launch {
            isOnlineSearching.value = true
            onlineSongs.clear()
            try {
                YouTubeExtractor.init(null as Any?)
                val songs = YouTubeExtractor.search(query)
                onlineSongs.addAll(songs)
            } catch (e: Exception) { e.printStackTrace() }
            finally { isOnlineSearching.value = false }
        }
    }
    actual fun deleteSong(song: Song, shouldScan: Boolean) {}
    actual fun toggleFavorite(song: Song) {}
    actual fun isSongFavorite(song: Song): Boolean = false
    actual fun fetchLyrics(song: Song) {}
    actual fun saveManualLyrics(song: Song, lyrics: String) {}
    actual fun startSleepTimer() {}
    actual fun cancelSleepTimer() {}
    actual fun setLanguage(lang: String) { currentLanguage.value = lang }
    actual fun setDarkMode(enabled: Boolean) { darkMode.value = enabled }
    actual fun saveAutoScan(enabled: Boolean) { autoScan.value = enabled }
    actual fun saveFilterShortTracks(enabled: Boolean) { filterShortTracks.value = enabled }
    actual fun saveFilterNoMetadata(enabled: Boolean) { filterNoMetadata.value = enabled }
    actual fun setSortOrder(order: String) { currentSortOrder.value = order }
    actual fun setArtistSortOrder(order: String) { artistSortOrder.value = order }
    actual fun swapCategories(i: Int, j: Int) {}
    actual fun moveCategoryUp(index: Int) {}
    actual fun moveCategoryDown(index: Int) {}
    actual fun login(email: String, pass: String) {}
    actual fun register(email: String, pass: String, name: String) {}
    actual fun logout() {}
    actual fun createPlaylist(name: String) {}
    actual fun deletePlaylist(playlist: Playlist) {}
    actual fun addSongToPlaylist(song: Song, playlist: Playlist) {}
    actual fun removeSongFromPlaylist(song: Song, playlist: Playlist) {}
    actual fun addFolderToPlaylist(folder: Folder, playlist: Playlist) {}
    actual fun removeFolderFromPlaylist(folder: Folder, playlist: Playlist) {}
    actual fun addArtistToPlaylist(artist: Artist, playlist: Playlist) {}
    actual fun removeArtistFromPlaylist(artist: Artist, playlist: Playlist) {}
    actual fun addAlbumToPlaylist(album: Album, playlist: Playlist) {}
    actual fun removeAlbumFromPlaylist(album: Album, playlist: Playlist) {}
    actual fun addGenreToPlaylist(genre: Genre, playlist: Playlist) {}
    actual fun removeGenreFromPlaylist(genre: Genre, playlist: Playlist) {}
    actual fun renameFolder(folder: Folder, newName: String) {}
    actual fun deleteFolder(folder: Folder) {}
    actual fun createNewFolder(name: String) {}
    actual fun findDuplicates() {}
    actual fun markAsReviewed(song: Song, isMusic: Boolean) {}
    actual fun markAllReviewed(isMusic: Boolean) {}
    actual fun getTopArtistsForGenre(genreName: String): String = ""
    actual fun getGenreIcon(genre: String): ImageVector = Icons.Default.MusicNote
    actual fun getEqPresets(): List<String> = listOf("Normal")
    actual fun toggleEqualizer(enabled: Boolean) {}
    actual fun setBassBoost(level: Int) {}
    actual fun setEqPreset(preset: String) {}
    actual fun updateSongMetadata(song: Song, newTitle: String, newArtist: String, newArt: String?) {}
    actual fun updateArtistMetadata(artist: Artist, newImage: String?) {}
    actual fun identifyMusic(context: Any) {}
    actual fun addSongManually(uri: Any, context: Any) {}
}

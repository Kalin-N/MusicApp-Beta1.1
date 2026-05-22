package com.example.musicapp

import androidx.compose.runtime.MutableState
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.ViewModel

expect class MusicViewModel : ViewModel {
    val currentSong: MutableState<Song?>
    val isPlaying: MutableState<Boolean>
    val playerPosition: MutableState<Float>
    val playerDuration: MutableState<Float>
    val isShuffle: MutableState<Boolean>
    val repeatMode: MutableState<String>
    val volume: MutableState<Float>
    val isNowPlayingFull: MutableState<Boolean>
    val isLyricsVisible: MutableState<Boolean>
    val isLyricsLoading: MutableState<Boolean>
    val currentLyrics: MutableState<String?>
    val syncedLyrics: SnapshotStateList<Pair<Long, String>>
    val currentQueue: SnapshotStateList<Song>
    val isQueueVisible: MutableState<Boolean>
    val playingSource: MutableState<String?>
    val playingFolderName: MutableState<String?>
    val filteredSongs: SnapshotStateList<Song>
    val folders: SnapshotStateList<Folder>
    val artists: SnapshotStateList<Artist>
    val albums: SnapshotStateList<Album>
    val genres: SnapshotStateList<Genre>
    val favoriteSongs: SnapshotStateList<Song>
    val playlists: SnapshotStateList<Playlist>
    val categoryOrder: SnapshotStateList<String>
    val currentLibraryView: MutableState<String>
    val currentFolderView: MutableState<String>
    val selectedTab: MutableState<Int>
    val scrollToSongId: MutableState<Long?>
    val darkMode: MutableState<Boolean>
    val isOnlineSearching: MutableState<Boolean>
    val onlineSongs: SnapshotStateList<Song>
    val selectedGenreFilter: MutableState<String?>
    val isSortDialogVisible: MutableState<Boolean>
    val isArtistSortDialogVisible: MutableState<Boolean>
    val isAlbumSortDialogVisible: MutableState<Boolean>
    val isEqDialogVisible: MutableState<Boolean>
    val isHistoryVisible: MutableState<Boolean>
    val isEqualizerEnabled: MutableState<Boolean>
    val bassBoostLevel: MutableState<Int>
    val selectedPreset: MutableState<String>
    val isSleepTimerActive: MutableState<Boolean>
    val isSleepTimerDialogVisible: MutableState<Boolean>
    val sleepTimerRemaining: MutableState<String>
    val sleepTimerValue: MutableState<Float>
    val isDuplicateDialogVisible: MutableState<Boolean>
    val isSkipDetectionDialogVisible: MutableState<Boolean>
    val songToReviewForDeletion: MutableState<Song?>
    val isFilterDialogVisible: MutableState<Boolean>
    val isReviewDialogVisible: MutableState<Boolean>
    val isShareDialogVisible: MutableState<Boolean>
    val songToShare: MutableState<Song?>
    val isFolderMenuVisible: MutableState<Boolean>
    val folderToManage: MutableState<Folder?>
    val songToAddToPlaylist: MutableState<Song?>
    val songToEdit: MutableState<Song?>
    val isRecognizing: MutableState<Boolean>
    val recognitionResult: MutableState<String?>
    val selectedFolder: MutableState<Folder?>
    val selectedArtist: MutableState<Artist?>
    val selectedAlbum: MutableState<Album?>
    val selectedGenreObject: MutableState<Genre?>
    val selectedPlaylist: MutableState<Playlist?>
    val selectedSmartPlaylist: MutableState<Playlist?>
    val smartPlaylists: SnapshotStateList<Playlist>
    val playbackHistory: SnapshotStateList<Song>
    val archivedSongIds: SnapshotStateList<Long>
    val playCounts: androidx.compose.runtime.snapshots.SnapshotStateMap<Long, Int>
    val skipCounts: androidx.compose.runtime.snapshots.SnapshotStateMap<Long, Int>
    val potentialMusic: SnapshotStateList<Song>
    val duplicateGroups: SnapshotStateList<List<Song>>
    val eqPresets: SnapshotStateList<String>
    val autoScan: MutableState<Boolean>
    val filterShortTracks: MutableState<Boolean>
    val filterNoMetadata: MutableState<Boolean>
    val ignoreAudioFocusLoss: MutableState<Boolean>
    val randomPreviousOnShuffle: MutableState<Boolean>
    val isCookingModeActive: MutableState<Boolean>
    val isGymModeActive: MutableState<Boolean>
    val isSleepModeActive: MutableState<Boolean>
    val isFocusModeActive: MutableState<Boolean>
    val modesOrder: SnapshotStateList<String>
    val currentLanguage: MutableState<String>
    val isLanguageDialogVisible: MutableState<Boolean>
    val visualizerData: SnapshotStateList<Float>
    val visualizerStyle: MutableState<String>
    val currentSortOrder: MutableState<String>
    val artistSortOrder: MutableState<String>
    val albumSortOrder: MutableState<String>
    val isLoginVisible: MutableState<Boolean>
    val currentUserEmail: MutableState<String?>
    val currentUserName: MutableState<String?>
    val currentUserJoinedDate: MutableState<String?>

    fun scanForMusic()
    fun playSong(song: Song, source: List<Song> = emptyList(), sourceName: String? = null, folderName: String? = null)
    fun togglePlayPause()
    fun nextSong()
    fun previousSong()
    fun seekTo(pos: Float)
    fun toggleShuffle()
    fun setShuffle(enabled: Boolean)
    fun toggleRepeatMode()
    fun searchOnline(query: String)
    fun deleteSong(song: Song, shouldScan: Boolean = true)
    fun archiveSong(song: Song)
    fun unarchiveSong(song: Song)
    fun toggleFavorite(song: Song)
    fun isSongFavorite(song: Song): Boolean
    fun fetchLyrics(song: Song)
    fun saveManualLyrics(song: Song, lyrics: String)
    fun startSleepTimer()
    fun cancelSleepTimer()
    fun setLanguage(lang: String)
    fun setDarkMode(enabled: Boolean)
    fun saveAutoScan(enabled: Boolean)
    fun saveFilterShortTracks(enabled: Boolean)
    fun saveFilterNoMetadata(enabled: Boolean)
    fun saveIgnoreAudioFocusLoss(enabled: Boolean)
    fun saveRandomPreviousOnShuffle(enabled: Boolean)
    fun setCookingMode(enabled: Boolean)
    fun setGymMode(enabled: Boolean)
    fun setSleepMode(enabled: Boolean)
    fun setFocusMode(enabled: Boolean)
    fun disableAllModes()
    fun swapModes(i: Int, j: Int)
    fun saveVisualizerStyle(style: String)
    fun setSortOrder(order: String)
    fun setArtistSortOrder(order: String)
    fun setAlbumSortOrder(order: String)
    fun swapCategories(i: Int, j: Int)
    fun moveCategoryUp(index: Int)
    fun moveCategoryDown(index: Int)
    fun login(email: String, pass: String)
    fun register(email: String, pass: String, name: String)
    fun logout()
    fun createPlaylist(name: String)
    fun deletePlaylist(playlist: Playlist)
    fun addSongToPlaylist(song: Song, playlist: Playlist)
    fun removeSongFromPlaylist(song: Song, playlist: Playlist)
    fun addFolderToPlaylist(folder: Folder, playlist: Playlist)
    fun removeFolderFromPlaylist(folder: Folder, playlist: Playlist)
    fun addArtistToPlaylist(artist: Artist, playlist: Playlist)
    fun removeArtistFromPlaylist(artist: Artist, playlist: Playlist)
    fun addAlbumToPlaylist(album: Album, playlist: Playlist)
    fun removeAlbumFromPlaylist(album: Album, playlist: Playlist)
    fun addGenreToPlaylist(genre: Genre, playlist: Playlist)
    fun removeGenreFromPlaylist(genre: Genre, playlist: Playlist)
    fun renameFolder(folder: Folder, newName: String)
    fun setFolderIcon(folder: Folder, iconName: String)
    fun getFolderIcon(folder: Folder): ImageVector
    fun deleteFolder(folder: Folder)
    fun createNewFolder(name: String)
    fun findDuplicates()
    fun markAsReviewed(song: Song, isMusic: Boolean)
    fun markAllReviewed(isMusic: Boolean)
    fun getTopArtistsForGenre(genreName: String): String
    fun getGenreIcon(genre: String): ImageVector
    fun getEqPresets(): List<String>
    fun toggleEqualizer(enabled: Boolean)
    fun setBassBoost(level: Int)
    fun setEqPreset(preset: String)
    fun updateSongMetadata(song: Song, newTitle: String, newArtist: String, newArt: String? = null)
    fun updateArtistMetadata(artist: Artist, newImage: String?)
    fun identifyMusic(context: Any)
    fun addSongManually(uri: Any, context: Any)
    fun navigateToPlayingSource()
    fun setVolume(vol: Float)
}

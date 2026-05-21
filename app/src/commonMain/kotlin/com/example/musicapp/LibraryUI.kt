package com.example.musicapp

import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun LibraryView(
    vm: MusicViewModel,
    picker: Any // Abstracted
) {
    val isDark = vm.darkMode.value
    val bgColor = AppDesign.getBackgroundColor(isDark)
    val textColor = AppDesign.getTextColor(isDark)
    var searchQuery by remember { mutableStateOf("") }
    var showEditDialog by remember { mutableStateOf<Song?>(null) }
    var reorderFromIndex by remember { mutableStateOf<Int?>(null) }

    Box(modifier = Modifier.fillMaxSize().background(bgColor)) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (vm.currentLibraryView.value == "CATEGORIES") {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(Res.search_placeholder, color = Color.Gray) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = if (isDark) AppDesign.secondaryColor else Color(0xFFE0E0E0),
                            unfocusedContainerColor = if (isDark) AppDesign.secondaryColor else Color(0xFFE0E0E0),
                            focusedTextColor = textColor,
                            unfocusedTextColor = textColor
                        ),
                        leadingIcon = { Icon(Icons.Default.Search, null, tint = JungleGreen) },
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            }

            when (vm.currentLibraryView.value) {
                "CATEGORIES" -> {
                    val filtered = vm.filteredSongs.filter { song ->
                        val matchesSearch = if (searchQuery.isEmpty()) true 
                                           else song.title.fuzzyMatches(searchQuery) || song.artist.fuzzyMatches(searchQuery)
                        val matchesGenre = if (vm.selectedGenreFilter.value == null) true
                                           else song.genre == vm.selectedGenreFilter.value
                        matchesSearch && matchesGenre
                    }
                    if (searchQuery.isNotEmpty() || vm.selectedGenreFilter.value != null) {
                        SongListView(
                            vm,
                            filtered,
                            if (searchQuery.isNotEmpty()) "Search Results" else "Filtered: ${vm.selectedGenreFilter.value}",
                            onEdit = { showEditDialog = it }) { searchQuery = ""; vm.selectedGenreFilter.value = null }
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            modifier = Modifier.fillMaxSize().background(bgColor),
                            contentPadding = PaddingValues(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            itemsIndexed(vm.categoryOrder) { index, cat ->
                                CategoryCard(
                                    title = when(cat) {
                                        "All Songs" -> Res.all_songs
                                        "Artists" -> Res.artists
                                        "Albums" -> Res.albums
                                        "Genres" -> Res.genres
                                        "Favorites" -> Res.favorites
                                        "Playlists" -> Res.playlists
                                        "Smart Playlists" -> Res.smart_playlists
                                        "Online Search" -> Res.online_music
                                        else -> cat
                                    },
                                    icon = when (cat) {
                                        "All Songs" -> Icons.Default.MusicNote
                                        "Artists" -> Icons.Default.Person
                                        "Albums" -> Icons.Default.Album
                                        "Genres" -> Icons.Default.Style
                                        "Favorites" -> Icons.Default.Favorite
                                        "Smart Playlists" -> Icons.Default.AutoFixHigh
                                        "Online Search" -> Icons.Default.Language
                                        else -> Icons.AutoMirrored.Filled.PlaylistPlay
                                    },
                                    vm = vm,
                                    isDragging = reorderFromIndex == index,
                                    onLongClick = { reorderFromIndex = index },
                                    onClick = {
                                        if (reorderFromIndex != null) {
                                            vm.swapCategories(reorderFromIndex!!, index)
                                            reorderFromIndex = null
                                        } else {
                                            vm.currentLibraryView.value = cat.uppercase()
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                "ALL SONGS" -> SongListView(
                    vm,
                    vm.filteredSongs,
                    "All Songs",
                    hasSort = true,
                    onEdit = { showEditDialog = it }) {
                    vm.currentLibraryView.value = "CATEGORIES"
                }

                "FAVORITES" -> SongListView(
                    vm,
                    vm.favoriteSongs,
                    "Favorites",
                    onEdit = { showEditDialog = it }) {
                    vm.currentLibraryView.value = "CATEGORIES"
                }

                "ARTISTS" -> ArtistListView(vm)
                "ALBUMS" -> AlbumListView(vm)
                "GENRES" -> GenreListView(vm)
                "PLAYLISTS" -> PlaylistListView(vm)
                "SMART PLAYLISTS" -> SmartPlaylistListView(vm)
                "ARTIST SONGS" -> SongListView(
                    vm,
                    vm.selectedArtist.value?.songs.orEmpty(),
                    vm.selectedArtist.value?.name ?: "Artist",
                    onEdit = { showEditDialog = it }) {
                    vm.currentLibraryView.value = "ARTISTS"
                }

                "ALBUM SONGS" -> SongListView(
                    vm,
                    vm.selectedAlbum.value?.songs.orEmpty(),
                    vm.selectedAlbum.value?.name ?: "Album",
                    onEdit = { showEditDialog = it }) { vm.currentLibraryView.value = "ALBUMS" }

                "GENRE SONGS" -> SongListView(
                    vm,
                    vm.selectedGenreObject.value?.songs.orEmpty(),
                    vm.selectedGenreObject.value?.name ?: "Genre",
                    onEdit = { showEditDialog = it }) { vm.currentLibraryView.value = "GENRES" }

                "PLAYLIST SONGS" -> SongListView(
                    vm,
                    vm.selectedPlaylist.value?.songs.orEmpty(),
                    vm.selectedPlaylist.value?.name ?: "Playlist",
                    isPlaylist = true,
                    onEdit = { showEditDialog = it }) {
                    vm.currentLibraryView.value = "PLAYLISTS"
                }

                "SMART PLAYLIST SONGS" -> SongListView(
                    vm,
                    vm.selectedSmartPlaylist.value?.songs.orEmpty(),
                    vm.selectedSmartPlaylist.value?.name ?: "Smart Playlist",
                    onEdit = { showEditDialog = it }) {
                    vm.currentLibraryView.value = "SMART PLAYLISTS"
                }

                "ONLINE SEARCH" -> OnlineSearchView(vm)
            }
        }
    }
}

@Composable
fun GenreListView(vm: MusicViewModel) {
    val isDark = vm.darkMode.value
    val bgColor = AppDesign.getBackgroundColor(isDark)
    val textColor = AppDesign.getTextColor(isDark)

    Column(modifier = Modifier.fillMaxSize().background(bgColor)) {
        Header("Genres", vm, hasFilter = true) { vm.currentLibraryView.value = "CATEGORIES" }
        LazyColumn {
            items(vm.genres) { g ->
                Row(
                    modifier = Modifier.fillMaxWidth().clickable {
                        vm.selectedGenreObject.value = g
                        vm.currentLibraryView.value = "GENRE SONGS"
                    }.padding(16.dp), verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(vm.getGenreIcon(g.name), null, tint = JungleGreen, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(g.name, color = textColor, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text("${g.songs.size} songs", color = Color.Gray, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun SmartPlaylistListView(vm: MusicViewModel) {
    val isDark = vm.darkMode.value
    val bgColor = AppDesign.getBackgroundColor(isDark)
    val textColor = AppDesign.getTextColor(isDark)

    Column(modifier = Modifier.fillMaxSize().background(bgColor)) {
        Header("Smart Playlists", vm, onBack = { vm.currentLibraryView.value = "CATEGORIES" })
        LazyColumn {
            items(vm.smartPlaylists) { p ->
                Row(
                    modifier = Modifier.fillMaxWidth().clickable {
                        vm.selectedSmartPlaylist.value = p
                        vm.currentLibraryView.value = "SMART PLAYLIST SONGS"
                    }.padding(16.dp), verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.AutoAwesome, null, tint = JungleGreen)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(p.name, color = textColor, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text("${p.songs.size} songs", color = Color.Gray, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun PlaylistListView(vm: MusicViewModel) {
    val isDark = vm.darkMode.value
    val bgColor = AppDesign.getBackgroundColor(isDark)
    val textColor = AppDesign.getTextColor(isDark)
    var showCreate by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().background(bgColor)) {
        Header("Playlists", vm, onBack = { vm.currentLibraryView.value = "CATEGORIES" })
        Button(
            onClick = { showCreate = true },
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = JungleGreen)
        ) {
            Icon(Icons.Default.Add, null); Text(" Create New Playlist")
        }
        LazyColumn {
            items(vm.playlists) { p ->
                Row(
                    modifier = Modifier.fillMaxWidth().clickable {
                        vm.selectedPlaylist.value = p; vm.currentLibraryView.value =
                        "PLAYLIST SONGS"
                    }.padding(16.dp), verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.AutoMirrored.Filled.PlaylistPlay, null, tint = JungleGreen)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(p.name, color = textColor, fontSize = 16.sp)
                        Text("${p.songs.size} songs", color = Color.Gray, fontSize = 12.sp)
                    }
                    IconButton(onClick = { vm.deletePlaylist(p) }) {
                        Icon(Icons.Default.Delete, null, tint = Color.Gray)
                    }
                }
            }
        }
    }

    if (showCreate) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreate = false },
            title = { Text("New Playlist", color = AppDesign.getTextColor(vm.darkMode.value)) },
            text = {
                TextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") },
                    singleLine = true,
                    colors = TextFieldDefaults.colors(
                        focusedTextColor = AppDesign.getTextColor(vm.darkMode.value),
                        unfocusedTextColor = AppDesign.getTextColor(vm.darkMode.value)
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.createPlaylist(name); showCreate = false
                }) { Text("Create", color = JungleGreen) }
            },
            containerColor = AppDesign.getSurfaceColor(vm.darkMode.value)
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CategoryCard(
    title: String,
    icon: ImageVector,
    vm: MusicViewModel,
    isDragging: Boolean = false,
    onLongClick: () -> Unit,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(120.dp)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            ),
        colors = CardDefaults.cardColors(
            containerColor = if (isDragging) AppDesign.accentColor.copy(alpha = 0.5f) else AppDesign.secondaryColor
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(icon, null, tint = if (isDragging) Color.White else JungleGreen, modifier = Modifier.size(36.dp))
                Spacer(Modifier.height(8.dp))
                Text(
                    title,
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun OptionItem(text: String, icon: ImageVector, isDark: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = JungleGreen)
        Spacer(Modifier.width(16.dp))
        Text(text, color = AppDesign.getTextColor(isDark))
    }
}

@Composable
fun ArtistListView(vm: MusicViewModel) {
    val isDark = vm.darkMode.value
    val bgColor = AppDesign.getBackgroundColor(isDark)
    val textColor = AppDesign.getTextColor(isDark)

    Column(modifier = Modifier.fillMaxSize().background(bgColor)) {
        Header("Artists", vm, hasSort = true) {
            vm.currentLibraryView.value = "CATEGORIES"
        }
        IconButton(onClick = { vm.isArtistSortDialogVisible.value = true }, modifier = Modifier.align(Alignment.End).padding(end = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Sort", color = JungleGreen, fontSize = 12.sp)
                Icon(Icons.Default.Sort, null, tint = JungleGreen, modifier = Modifier.size(16.dp))
            }
        }
        LazyColumn {
            items(vm.artists) { a ->
                Row(
                    modifier = Modifier.fillMaxWidth().clickable {
                        vm.selectedArtist.value = a; vm.currentLibraryView.value = "ARTIST SONGS"
                    }.padding(16.dp), 
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PlatformCircularImage(
                        uri = a.customArt,
                        fallbackIcon = Icons.Default.Person,
                        size = 48,
                        songUriForFallback = a.songs.firstOrNull()?.uri
                    )
                    Spacer(Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(a.name, color = textColor, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text("${a.songs.size} songs", color = Color.Gray, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun AlbumListView(vm: MusicViewModel) {
    val isDark = vm.darkMode.value
    val bgColor = AppDesign.getBackgroundColor(isDark)
    val textColor = AppDesign.getTextColor(isDark)

    Column(modifier = Modifier.fillMaxSize().background(bgColor)) {
        Header("Albums", vm, onBack = { vm.currentLibraryView.value = "CATEGORIES" })
        LazyColumn {
            items(vm.albums) { a ->
                Row(
                    modifier = Modifier.fillMaxWidth().clickable {
                        vm.selectedAlbum.value = a; vm.currentLibraryView.value = "ALBUM SONGS"
                    }.padding(16.dp), verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Album, null, tint = JungleGreen)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(a.name, color = textColor, fontSize = 16.sp)
                        Text("${a.artist} - ${a.songs.size} songs", color = Color.Gray, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun FolderView(
    vm: MusicViewModel,
    picker: Any // Abstracted
) {
    val isDark = vm.darkMode.value
    val bgColor = AppDesign.getBackgroundColor(isDark)
    val textColor = AppDesign.getTextColor(isDark)

    if (vm.currentFolderView.value == "LIST") {
        Column(modifier = Modifier.fillMaxSize().background(bgColor)) {
            Header("Folders", vm) { vm.currentLibraryView.value = "CATEGORIES" }
            LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 80.dp)) {
                items(vm.folders) { f ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable {
                            vm.selectedFolder.value = f; vm.currentFolderView.value = "DETAIL"
                        }.padding(16.dp), verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Folder, null, tint = AppDesign.folderIconColor, modifier = Modifier.size(48.dp))
                        Spacer(Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(f.name, color = textColor, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Text("${f.songs.size} songs", color = Color.Gray, fontSize = 14.sp)
                        }
                    }
                }
            }
        }
    } else {
        SongListView(
            vm,
            vm.selectedFolder.value?.songs.orEmpty(),
            vm.selectedFolder.value?.name ?: "Folder",
            isFolder = true
        ) { vm.currentFolderView.value = "LIST" }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SongListView(
    vm: MusicViewModel,
    songs: List<Song>,
    title: String,
    isPlaylist: Boolean = false,
    isFolder: Boolean = false,
    hasSort: Boolean = false,
    onEdit: ((Song) -> Unit)? = null,
    onBack: () -> Unit
) {
    val isDark = vm.darkMode.value
    val bgColor = AppDesign.getBackgroundColor(isDark)
    val textColor = AppDesign.getTextColor(isDark)
    var showSongOptions by remember { mutableStateOf<Song?>(null) }

    Column(modifier = Modifier.fillMaxSize().background(bgColor)) {
        Header(title, vm, hasSort = hasSort, hasFilter = !isFolder && !isPlaylist, onBack = onBack)
        LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 80.dp)) {
            items(songs) { s ->
                val isCur = s.id == vm.currentSong.value?.id
                Row(
                    modifier = Modifier.fillMaxWidth().combinedClickable(
                        onClick = {
                            if (vm.currentSong.value?.id == s.id) vm.isNowPlayingFull.value = true
                            else vm.playSong(s, songs, sourceName = if (isFolder) null else title, folderName = if (isFolder) title else null)
                        },
                        onLongClick = { showSongOptions = s }
                    ).padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PlatformCircularImage(
                        uri = s.customArt,
                        fallbackIcon = if (s.isVideo) Icons.Default.PlayCircle else Icons.Default.MusicNote,
                        size = 40,
                        songUriForFallback = s.uri
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(s.title, color = if (isCur) JungleGreen else textColor, fontSize = 16.sp, maxLines = 1)
                        Text(s.artist, color = Color.Gray, fontSize = 12.sp, maxLines = 1)
                    }
                    IconButton(onClick = { vm.toggleFavorite(s) }) {
                        Icon(if (vm.isSongFavorite(s)) Icons.Default.Favorite else Icons.Default.FavoriteBorder, null, tint = if (vm.isSongFavorite(s)) JungleGreen else Color.Gray)
                    }
                    IconButton(onClick = { showSongOptions = s }) {
                        Icon(Icons.Default.MoreVert, null, tint = Color.Gray)
                    }
                }
            }
        }
    }

    if (showSongOptions != null) {
        val song = showSongOptions!!
        AlertDialog(
            onDismissRequest = { showSongOptions = null },
            containerColor = AppDesign.getSurfaceColor(isDark),
            title = { Text(song.title, color = textColor, maxLines = 1) },
            text = {
                Column {
                    OptionItem("Add to Playlist", Icons.AutoMirrored.Filled.PlaylistAdd, isDark) {
                        showSongOptions = null
                    }
                    OptionItem("Edit Metadata", Icons.Default.Edit, isDark) {
                        onEdit?.invoke(song)
                        showSongOptions = null
                    }
                    OptionItem("Share", Icons.Default.Share, isDark) {
                        vm.songToShare.value = song
                        vm.isShareDialogVisible.value = true
                        showSongOptions = null
                    }
                    OptionItem("Delete", Icons.Default.Delete, isDark) {
                        vm.deleteSong(song)
                        showSongOptions = null
                    }
                }
            },
            confirmButton = {}
        )
    }
}

@Composable
fun Header(title: String, vm: MusicViewModel, hasSort: Boolean = false, hasFilter: Boolean = false, onBack: () -> Unit) {
    val textColor = AppDesign.getTextColor(vm.darkMode.value)
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(8.dp)) {
        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = textColor) }
        Text(title, color = JungleGreen, modifier = Modifier.weight(1f), fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        
        if (hasFilter) {
            IconButton(onClick = { vm.isFilterDialogVisible.value = true }) {
                Icon(Icons.Default.FilterList, null, tint = if (vm.selectedGenreFilter.value != null) JungleGreen else textColor)
            }
        }
        if (hasSort) {
            IconButton(onClick = { vm.isSortDialogVisible.value = true }) {
                Icon(Icons.Default.Sort, null, tint = textColor)
            }
        }
    }
}
